package tachiyomi.domain.translation

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import tachiyomi.core.common.preference.PreferenceStore

@Inject
@SingleIn(AppScope::class)
class TranslationPreferences(
    private val preferenceStore: PreferenceStore,
) {

    fun autoTranslateAfterDownload() = preferenceStore.getBoolean("auto_translate_after_download", false)
    fun translateFromLanguage() = preferenceStore.getString("translate_language_from", "CHINESE")
    fun translateToLanguage() = preferenceStore.getString("translate_language_to", "ENGLISH")
    fun translationFont() = preferenceStore.getInt("translation_font", 0)
    fun translationFontAutoArabic() = preferenceStore.getBoolean("translation_font_auto_arabic", true)

    // Speech bubble layout
    fun mergeBlocks() = preferenceStore.getBoolean("translation_merge_blocks", true)
    fun mergeSensitivity() = preferenceStore.getString(
        "translation_merge_sensitivity",
        MergeSensitivity.NORMAL.name,
    )
    fun minFontSize() = preferenceStore.getString("translation_min_font_sp", "8")
    fun allowTextOverflow() = preferenceStore.getBoolean("translation_allow_overflow", true)

    fun translationEngine() = preferenceStore.getInt("translation_engine", 0)
    fun translationEngineModel() = preferenceStore.getString(
        "translation_engine_model",
        DEFAULT_GEMINI_MODEL,
    )
    fun translationEngineApiKey() = preferenceStore.getString("translation_engine_api_key", "")
    fun translationEngineTemperature() = preferenceStore.getString("translation_engine_temperature", "1")
    fun translationEngineMaxOutputTokens() = preferenceStore.getString("translation_engine_output_tokens", "8192")

    companion object {
        /** Current Gemini text model. gemini-1.5-pro, the old default, was shut down in 2025. */
        const val DEFAULT_GEMINI_MODEL = "gemini-3.8-flash"

        /** Model ids that no longer answer requests; a stored value is migrated to the default. */
        val RETIRED_GEMINI_MODELS = setOf(
            "gemini-1.0-pro",
            "gemini-1.5-pro",
            "gemini-1.5-pro-001",
            "gemini-1.5-pro-002",
            "gemini-1.5-pro-latest",
            "gemini-1.5-flash",
            "gemini-1.5-flash-001",
            "gemini-1.5-flash-002",
            "gemini-1.5-flash-latest",
            "gemini-1.5-flash-8b",
            "gemini-2.0-flash",
            "gemini-2.0-flash-lite",
            "gemini-2.5-flash",
            "gemini-2.5-pro",
        )
    }
}
