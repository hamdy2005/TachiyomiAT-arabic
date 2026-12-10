package eu.kanade.translation.translator

import eu.kanade.translation.model.PageTranslation
import eu.kanade.translation.recognizer.TextRecognizerLanguage
import tachiyomi.core.common.preference.Preference
import tachiyomi.domain.translation.TranslationPreferences
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.Closeable

interface TextTranslator : Closeable {
    val fromLang: TextRecognizerLanguage
    val toLang: TextTranslatorLanguage
    suspend fun translate(pages: MutableMap<String, PageTranslation>)
}

enum class TextTranslators(val label: String) {
    MLKIT("MlKit (On Device)"),
    GOOGLE("Google Translate"),
    GEMINI("Gemini AI [API KEY]"),
    OPENROUTER("OpenRouter [API KEY]");

    fun build(
        pref: TranslationPreferences = Injekt.get(),
        fromLang: TextRecognizerLanguage = TextRecognizerLanguage.fromPref(pref.translateFromLanguage()),
        toLang: TextTranslatorLanguage = TextTranslatorLanguage.fromPref(pref.translateToLanguage()),
    ): TextTranslator {
        val maxOutputTokens = pref.translationEngineMaxOutputTokens().get().toIntOrNull() ?: 8914
        val temperature = pref.translationEngineTemperature().get().toFloatOrNull() ?: 1.0f
        val apiKey = pref.translationEngineApiKey().get()
        return when (this) {
            MLKIT -> MLKitTranslator(fromLang, toLang)
            GOOGLE -> GoogleTranslator(fromLang, toLang)
            GEMINI -> GeminiTranslator(
                fromLang,
                toLang,
                apiKey,
                resolveGeminiModel(pref),
                maxOutputTokens,
                temperature,
            )
            OPENROUTER -> OpenRouterTranslator(
                fromLang,
                toLang,
                apiKey,
                pref.translationEngineModel().get(),
                maxOutputTokens,
                temperature,
            )
        }
    }

    /**
     * Returns a Gemini model id that still answers requests. A stored value pointing at a retired
     * model (the old default was gemini-1.5-pro, shut down in 2025) is migrated once to the current
     * default so the engine stops failing with a 404 on every chapter.
     */
    private fun resolveGeminiModel(pref: TranslationPreferences): String {
        val stored = pref.translationEngineModel().get().trim()
        if (stored.isEmpty() || stored in TranslationPreferences.RETIRED_GEMINI_MODELS) {
            pref.translationEngineModel().set(TranslationPreferences.DEFAULT_GEMINI_MODEL)
            return TranslationPreferences.DEFAULT_GEMINI_MODEL
        }
        return stored
    }

    companion object {
        fun fromPref(pref: Preference<Int>): TextTranslators {
            var translator = entries.getOrNull(pref.get())
            if (translator == null) {
                pref.set(0)
                return MLKIT
            }
            return translator
        }
    }
}
