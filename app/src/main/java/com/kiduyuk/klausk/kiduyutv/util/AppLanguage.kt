package com.kiduyuk.klausk.kiduyutv.util

import androidx.annotation.StringRes
import com.kiduyuk.klausk.kiduyutv.R

/**
 * Languages the UI ships translations for. [tag] is the BCP-47 tag handed to
 * [java.util.Locale]; the empty tag follows the device language.
 *
 * [nativeName] is deliberately not a string resource: people look for their own
 * language written in that language, whatever the app is currently showing.
 */
enum class AppLanguage(
    val tag: String,
    val nativeName: String,
    @StringRes val subtitleRes: Int
) {
    SYSTEM("", "", R.string.language_follow_device),
    ENGLISH("en", "English", R.string.language_english),
    SWAHILI("sw", "Kiswahili", R.string.language_swahili),
    SPANISH("es", "Español", R.string.language_spanish),
    FRENCH("fr", "Français", R.string.language_french),
    HINDI("hi", "हिन्दी", R.string.language_hindi),
    PORTUGUESE("pt", "Português", R.string.language_portuguese),
    DUTCH("nl", "Nederlands", R.string.language_dutch),
    GERMAN("de", "Deutsch", R.string.language_german),
    FILIPINO("fil", "Filipino", R.string.language_filipino),
    POLISH("pl", "Polski", R.string.language_polish),
    ARABIC("ar", "العربية", R.string.language_arabic),
    ZULU("zu", "isiZulu", R.string.language_zulu),
    INDONESIAN("id", "Bahasa Indonesia", R.string.language_indonesian);

    companion object {
        /** Unknown or removed tags fall back to following the device. */
        fun fromTag(tag: String?): AppLanguage =
            entries.firstOrNull { it.tag == tag.orEmpty() } ?: SYSTEM
    }
}
