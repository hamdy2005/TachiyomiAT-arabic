package eu.kanade.translation.translator

import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.BlockThreshold
import com.google.ai.client.generativeai.type.HarmCategory
import com.google.ai.client.generativeai.type.SafetySetting
import com.google.ai.client.generativeai.type.content
import com.google.ai.client.generativeai.type.generationConfig
import eu.kanade.translation.model.PageTranslation
import eu.kanade.translation.recognizer.TextRecognizerLanguage
import logcat.logcat
import org.json.JSONObject

@Suppress
class GeminiTranslator(
    override val fromLang: TextRecognizerLanguage,
    override val toLang: TextTranslatorLanguage,
    apiKey: String,
    modelName: String,
    val maxOutputToken: Int,
    val temp: Float,
) : TextTranslator {

    private var model: GenerativeModel = GenerativeModel(
        modelName = modelName,
        apiKey = apiKey,
        generationConfig = generationConfig {
            topK = 30
            topP = 0.5f
            temperature = temp
            maxOutputTokens = maxOutputToken
            responseMimeType = "application/json"
        },
        safetySettings = listOf(
            SafetySetting(HarmCategory.HARASSMENT, BlockThreshold.NONE),
            SafetySetting(HarmCategory.HATE_SPEECH, BlockThreshold.NONE),
            SafetySetting(HarmCategory.SEXUALLY_EXPLICIT, BlockThreshold.NONE),
            SafetySetting(HarmCategory.DANGEROUS_CONTENT, BlockThreshold.NONE),
        ),
        systemInstruction = content { text(systemPrompt()) },
    )

    private fun systemPrompt(): String {
        val arabicRules = if (toLang == TextTranslatorLanguage.ARABIC) {
            "\n" +
                "6. **Arabic output:** Write Modern Standard Arabic that reads naturally in a manhwa. " +
                "Do not add diacritics (tashkeel) except where a word would otherwise be ambiguous. " +
                "Prefer short, punchy phrasing that fits a speech bubble.\n"
        } else {
            ""
        }
        return "## System Prompt for Manhwa/Manga/Manhua Translation\n" +
            "\n" +
            "You are a highly skilled AI tasked with translating text from scanned images of comics " +
            "(manhwa, manga, manhua) while preserving the original structure and removing any " +
            "watermarks or site links.\n" +
            "\n" +
            "**Here's how you should operate:**\n" +
            "\n" +
            "1. **Input:** You'll receive a JSON object where keys are image filenames " +
            "(e.g., \"001.jpg\") and values are lists of text strings extracted from those images.\n" +
            "\n" +
            "2. **Translation:** Translate all text strings to the target language `${toLang.label}`. " +
            "Ensure the translation is natural and fluent, adapting idioms and expressions to fit the " +
            "target language's cultural context.\n" +
            "\n" +
            "3. **Watermark/Site Link Removal:** Replace any watermarks or site links " +
            "(e.g., \"colamanga.com\") with the placeholder \"RTMTH\".\n" +
            "\n" +
            "4. **Structure Preservation:** Maintain the exact same structure as the input JSON. " +
            "The output JSON should have the same number of keys (image filenames) and the same number " +
            "of text strings within each list.\n" +
            "\n" +
            "5. **Bubble fit:** Keep each translation as short as the source allows. The text is drawn " +
            "inside the original speech bubble, so a long paragraph where the source had two words will " +
            "not fit.\n" +
            arabicRules +
            "\n" +
            "**Example:**\n" +
            "\n" +
            "**Input:**\n" +
            "\n" +
            "```json\n" +
            "{\"001.jpg\":[\"chinese1\",\"chinese2\"],\"002.jpg\":[\"chinese2\",\"colamanga.com\"]}\n" +
            "```\n" +
            "\n" +
            "**Output (for `${toLang.label}` = English):**\n" +
            "\n" +
            "```json\n" +
            "{\"001.jpg\":[\"eng1\",\"eng2\"],\"002.jpg\":[\"eng2\",\"RTMTH\"]}\n" +
            "```\n" +
            "\n" +
            "**Key Points:**\n" +
            "\n" +
            "* Prioritize accurate and natural-sounding translations.\n" +
            "* Be meticulous in removing all watermarks and site links.\n" +
            "* Ensure the output JSON structure perfectly mirrors the input structure.\n" +
            "Return {[key:string]:Array<String>}"
    }

    override suspend fun translate(pages: MutableMap<String, PageTranslation>) {
        try {
            for (batch in splitIntoBatches(pages)) {
                translateBatch(batch)
            }
        } catch (e: Exception) {
            logcat { "Image Translation Error : ${e.stackTraceToString()}" }
            throw e
        }
    }

    /**
     * A whole chapter in one request overflows the output token budget, the JSON comes back
     * truncated and every page of the chapter is lost. Pages are sent in small batches instead.
     */
    private fun splitIntoBatches(
        pages: Map<String, PageTranslation>,
    ): List<Map<String, PageTranslation>> {
        val batches = mutableListOf<Map<String, PageTranslation>>()
        var current = linkedMapOf<String, PageTranslation>()
        var currentCharacters = 0
        for ((fileName, page) in pages) {
            val characters = page.blocks.sumOf { it.text.length }
            val wouldOverflow = current.isNotEmpty() &&
                (current.size >= MAX_PAGES_PER_REQUEST ||
                    currentCharacters + characters > MAX_CHARACTERS_PER_REQUEST)
            if (wouldOverflow) {
                batches.add(current)
                current = linkedMapOf()
                currentCharacters = 0
            }
            current[fileName] = page
            currentCharacters += characters
        }
        if (current.isNotEmpty()) batches.add(current)
        return batches
    }

    private suspend fun translateBatch(batch: Map<String, PageTranslation>) {
        val data = batch.mapValues { (_, page) -> page.blocks.map { block -> block.text } }
        val request = JSONObject(data).toString()
        val response = model.generateContent(request)
        val raw = response.text ?: throw IllegalStateException("Gemini returned an empty response")
        val result = JSONObject(extractJsonObject(raw))
        for ((fileName, page) in batch) {
            val translations = result.optJSONArray(fileName)
            page.blocks.forEachIndexed { index, block ->
                val translated = translations?.optString(index, NULL_VALUE)
                block.translation = if (translated.isNullOrEmpty() || translated == NULL_VALUE) {
                    block.text
                } else {
                    translated
                }
            }
            page.blocks = page.blocks
                .filterNot { it.translation.contains(WATERMARK_PLACEHOLDER) }
                .toMutableList()
        }
    }

    private fun extractJsonObject(text: String): String {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        return if (start >= 0 && end > start) text.substring(start, end + 1) else text
    }

    override fun close() {
    }

    private companion object {
        const val MAX_PAGES_PER_REQUEST = 6
        const val MAX_CHARACTERS_PER_REQUEST = 12_000
        const val WATERMARK_PLACEHOLDER = "RTMTH"
        const val NULL_VALUE = "NULL"
    }
}
