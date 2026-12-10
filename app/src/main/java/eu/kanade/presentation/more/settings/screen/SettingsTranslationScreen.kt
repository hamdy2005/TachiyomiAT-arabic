package eu.kanade.presentation.more.settings.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.translation.data.TranslationFont
import eu.kanade.translation.recognizer.TextRecognizerLanguage
import eu.kanade.translation.translator.TextTranslatorLanguage
import eu.kanade.translation.translator.TextTranslators
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableMap
import tachiyomi.domain.translation.MergeSensitivity
import tachiyomi.domain.translation.TranslationPreferences
import tachiyomi.i18n.at.ATMR
import tachiyomi.presentation.core.i18n.stringResource
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

object SettingsTranslationScreen : SearchableSettings {
    /** Gemini text models that are available today, offered as a pick list. */
    private val GEMINI_MODEL_PRESETS: ImmutableMap<String, String> = persistentMapOf(
        "gemini-3.8-flash" to "Gemini 3.8 Flash (recommended)",
        "gemini-3.5-flash-lite" to "Gemini 3.5 Flash-Lite (cheapest)",
        "gemini-3.1-pro-preview" to "Gemini 3.1 Pro (preview)",
        "gemini-3-flash-preview" to "Gemini 3 Flash (preview)",
    )

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = ATMR.strings.pref_category_translations

    @Composable
    override fun getPreferences(): List<Preference> {
        val entries = TranslationFont.entries
        val translationPreferences = remember { Injekt.get<TranslationPreferences>() }
        return listOf(
            Preference.PreferenceItem.SwitchPreference(
                pref = translationPreferences.autoTranslateAfterDownload(),
                title = stringResource(ATMR.strings.pref_translate_after_downloading),
            ),
            Preference.PreferenceItem.ListPreference(
                pref = translationPreferences.translationFont(),
                title = stringResource(ATMR.strings.pref_reader_font),
                entries = entries.withIndex().associate { it.index to it.value.label }.toImmutableMap(),
            ),
            getTranslationLangGroup(translationPreferences),
            getTranslatioEngineGroup(translationPreferences),
            getTranslationBubblesGroup(translationPreferences),
            getTranslatioAdvancedGroup(translationPreferences),
        )
    }

    @Composable
    private fun getTranslationLangGroup(
        translationPreferences: TranslationPreferences,
    ): Preference.PreferenceGroup {
        val fromLangs = TextRecognizerLanguage.entries
        val toLangs = TextTranslatorLanguage.entries
        return Preference.PreferenceGroup(
            title = stringResource(ATMR.strings.pref_group_setup),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.ListPreference(
                    pref = translationPreferences.translateFromLanguage(),
                    title = stringResource(ATMR.strings.pref_translate_from),
                    entries = fromLangs.associate { it.name to it.label }.toImmutableMap(),
                ),
                Preference.PreferenceItem.ListPreference(
                    pref = translationPreferences.translateToLanguage(),
                    title = stringResource(ATMR.strings.pref_translate_to),
                    entries = toLangs.associate { it.name to it.label }.toImmutableMap(),
                ),
            ),
        )
    }

    @Composable
    private fun getTranslatioEngineGroup(
        translationPreferences: TranslationPreferences,
    ): Preference.PreferenceGroup {
        val engines = TextTranslators.entries
        return Preference.PreferenceGroup(
            title = stringResource(ATMR.strings.pref_group_engine),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.ListPreference(
                    pref = translationPreferences.translationEngine(),
                    title = stringResource(ATMR.strings.pref_translator_engine),
                    entries = engines.withIndex().associate { it.index to it.value.label }.toImmutableMap(),
                ),
                Preference.PreferenceItem.EditTextPreference(
                    pref = translationPreferences.translationEngineApiKey(),
                    subtitle = stringResource(ATMR.strings.pref_sub_engine_api_key),
                    title = stringResource(ATMR.strings.pref_engine_api_key),
                ),
                Preference.PreferenceItem.ListPreference(
                    pref = translationPreferences.translationEngineModel(),
                    title = stringResource(ATMR.strings.pref_engine_model_preset),
                    subtitleProvider = { value, entries -> entries[value] ?: value },
                    entries = GEMINI_MODEL_PRESETS,
                ),
            ),
        )
    }

    @Composable
    private fun getTranslationBubblesGroup(
        translationPreferences: TranslationPreferences,
    ): Preference.PreferenceGroup {
        val sensitivities = MergeSensitivity.entries
        return Preference.PreferenceGroup(
            title = stringResource(ATMR.strings.pref_group_bubbles),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    pref = translationPreferences.translationFontAutoArabic(),
                    title = stringResource(ATMR.strings.pref_translate_arabic_font),
                    subtitle = stringResource(ATMR.strings.pref_translate_arabic_font_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    pref = translationPreferences.mergeBlocks(),
                    title = stringResource(ATMR.strings.pref_translate_merge_blocks),
                ),
                Preference.PreferenceItem.ListPreference(
                    pref = translationPreferences.mergeSensitivity(),
                    title = stringResource(ATMR.strings.pref_translate_merge_sensitivity),
                    entries = sensitivities.associate { it.name to it.label }.toImmutableMap(),
                ),
                Preference.PreferenceItem.EditTextPreference(
                    pref = translationPreferences.minFontSize(),
                    title = stringResource(ATMR.strings.pref_translate_min_font_size),
                    subtitle = stringResource(ATMR.strings.pref_translate_min_font_size_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    pref = translationPreferences.allowTextOverflow(),
                    title = stringResource(ATMR.strings.pref_translate_allow_overflow),
                    subtitle = stringResource(ATMR.strings.pref_translate_allow_overflow_summary),
                ),
            ),
        )
    }

    @Composable
    private fun getTranslatioAdvancedGroup(
        translationPreferences: TranslationPreferences,
    ): Preference.PreferenceGroup {
        return Preference.PreferenceGroup(
            title = stringResource(ATMR.strings.pref_group_advanced),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.EditTextPreference(
                    pref = translationPreferences.translationEngineModel(),
                    title = stringResource(ATMR.strings.pref_engine_model),
                    subtitle = stringResource(ATMR.strings.pref_engine_model_summary),
                ),
                Preference.PreferenceItem.EditTextPreference(
                    pref = translationPreferences.translationEngineTemperature(),
                    title = stringResource(ATMR.strings.pref_engine_temperature),
                ),
                Preference.PreferenceItem.EditTextPreference(
                    pref = translationPreferences.translationEngineMaxOutputTokens(),
                    title = stringResource(ATMR.strings.pref_engine_max_output),
                ),
            ),
        )
    }
}
