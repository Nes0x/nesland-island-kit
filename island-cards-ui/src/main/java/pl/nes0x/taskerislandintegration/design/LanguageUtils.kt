/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 */
package pl.nes0x.taskerislandintegration.design

import java.util.Locale

object LanguageUtils {
    const val DEFAULT_LANGUAGE = "en"

    /** Canonical choices from the original locale selector, not every regional alias. */
    val languages = listOf(
        "en", "pl", "si", "ach", "af", "ar", "bn-BD", "ca", "cs", "da", "de", "el",
        "es", "fi", "fil-PH", "fr", "he", "hi-IN", "hu", "id", "it", "ja", "kk", "ko",
        "ml-IN", "ne-NP", "nl", "no", "pt-BR", "pt-PT", "ro", "ru", "sk-SK", "sr", "sv",
        "ta-IN", "tr", "uk", "vi", "zh-CN", "zh-TW",
    ).map(::Language)

    data class Language(val code: String) {
        val isCommunityTranslation: Boolean = code != "en" && code != "pl"
        /**
         * A flag identifies the explicitly selected region or a usual regional
         * association. Languages spanning several countries use a neutral globe.
         */
        val flagCountryCode: String? = Locale.forLanguageTag(code).country.ifEmpty {
            when (code) {
                "pl" -> "PL"
                "si" -> "LK"
                "cs" -> "CZ"
                "da" -> "DK"
                "el" -> "GR"
                "fi" -> "FI"
                "he" -> "IL"
                "hu" -> "HU"
                "id" -> "ID"
                "it" -> "IT"
                "ja" -> "JP"
                "kk" -> "KZ"
                "no" -> "NO"
                "ro" -> "RO"
                "sv" -> "SE"
                "tr" -> "TR"
                "uk" -> "UA"
                "vi" -> "VN"
                else -> ""
            }
        }.takeIf { it.length == 2 }

        val flagEmoji: String? = flagCountryCode?.let { country ->
            country.map { letter ->
                String(Character.toChars(0x1F1E6 + (letter - 'A')))
            }.joinToString("")
        }

        /** Locale-readable names help users search in both their own and the current language. */
        fun localizedName(displayLocale: Locale): String {
            val language = Locale.forLanguageTag(code)
            val namedLocale = when (code) {
                "zh-CN" -> Locale.forLanguageTag("zh-Hans-CN")
                "zh-TW" -> Locale.forLanguageTag("zh-Hant-TW")
                else -> language
            }
            val name = if (code in setOf("pt-BR", "pt-PT", "zh-CN", "zh-TW")) {
                namedLocale.getDisplayName(displayLocale)
            } else {
                namedLocale.getDisplayLanguage(displayLocale)
            }
            return name.takeUnless { it.isBlank() || it.equals(language.language, true) }
                ?.replaceFirstChar { it.titlecase(displayLocale) }
                ?: if (code == "ach") "Acholi" else nativeName
        }

        fun searchKeywords(displayLocale: Locale): String = listOf(
            nativeName, localizedName(displayLocale), localizedName(Locale.ENGLISH), code,
        ).distinct().joinToString(" ")

        val nativeName: String = when (code) {
            "ach" -> "Luo"
            "pt-BR" -> "Português (Brasil)"
            "pt-PT" -> "Português (Portugal)"
            "zh-CN" -> "简体中文"
            "zh-TW" -> "繁體中文"
            else -> Locale.forLanguageTag(code).let { language ->
                language.getDisplayLanguage(language).ifBlank { code }
                    .replaceFirstChar { it.titlecase(language) }
            }
        }
    }

    /** Normalize legacy aliases and keep meaningful regional variants distinct. */
    fun resolveSupportedLanguageTag(languageTag: String?): String {
        val normalized = languageTag?.trim()?.replace('_', '-').orEmpty()
        if (normalized.isEmpty()) return DEFAULT_LANGUAGE
        languages.firstOrNull { it.code.equals(normalized, ignoreCase = true) }?.let { return it.code }

        val locale = Locale.forLanguageTag(normalized)
        val language = when (locale.language) {
            "iw" -> "he"
            "in" -> "id"
            "tl" -> "fil"
            "nb" -> "no"
            else -> locale.language
        }
        return when (language) {
            "zh" -> if (locale.script == "Hant" || (locale.script != "Hans" && locale.country in setOf("TW", "HK", "MO"))) {
                "zh-TW"
            } else {
                "zh-CN"
            }
            "pt" -> if (locale.country.isEmpty() || locale.country == "BR") "pt-BR" else "pt-PT"
            else -> languages.firstOrNull { it.code.substringBefore('-') == language }?.code
                ?: DEFAULT_LANGUAGE
        }
    }

    fun getLanguage(code: String): Language =
        languages.first { it.code == resolveSupportedLanguageTag(code) }
}
