package eu.kanade.translation.data
import eu.kanade.tachiyomi.R
import tachiyomi.core.common.preference.Preference

enum class TranslationFont(
    var label: String,
    var res: Int,
    val supportsArabicScript: Boolean = false,
) {
    ANIME_ACE("Anime Ace", R.font.animeace),
    MANGA_MASTER_BB("Manga Master BB", R.font.manga_master_bb),
    COMIC_FONT("Comic Font", R.font.comic_book),
    ALMARAI("Almarai (Arabic)", R.font.almarai_bold, supportsArabicScript = true),
    CAIRO("Cairo (Arabic)", R.font.cairo_arabic, supportsArabicScript = true),
    ;

    companion object {
        /**
         * Languages written in the Arabic script, plus the other RTL languages the reader can
         * translate to. The bundled comic fonts have no glyphs for any of them.
         */
        private val RTL_LANGUAGES = setOf("ar", "fa", "ur", "ps", "sd", "ug", "ckb", "he", "yi")

        /** The Arabic-script font used when the selected comic font cannot draw the text. */
        val ARABIC_FALLBACK = ALMARAI

        fun usesRtlScript(languageCode: String?): Boolean {
            val code = languageCode?.lowercase() ?: return false
            return code in RTL_LANGUAGES
        }

        fun fromPref(pref: Preference<Int>): TranslationFont {
            var font = TranslationFont.entries.getOrNull(pref.get())
            if (font == null) {
                pref.set(0)
                return ANIME_ACE
            }
            return font
        }

        /**
         * Font actually used to draw a translation.
         *
         * Anime Ace, Manga Master BB and Comic Book have no Arabic glyphs, so an Arabic
         * translation used to fall back to the system font. When [autoArabicFont] is enabled and
         * the target language uses the Arabic script, a bundled Arabic font is used instead.
         */
        fun resolveFor(
            pref: Preference<Int>,
            targetLanguageCode: String?,
            autoArabicFont: Boolean = true,
        ): TranslationFont {
            val chosen = fromPref(pref)
            if (!autoArabicFont || !usesRtlScript(targetLanguageCode)) return chosen
            return if (chosen.supportsArabicScript) chosen else ARABIC_FALLBACK
        }
    }
}
