package pl.nes0x.taskerislandintegration.design

import org.junit.Assert.assertEquals
import org.junit.Test

class LanguageUtilsTest {
    @Test fun canonicalLanguagesRoundTripAndUnknownOnesUseEnglish() {
        val tags = LanguageUtils.languages.map { it.code }
        assertEquals(41, tags.distinct().size)
        for (tag in tags) assertEquals(tag, LanguageUtils.resolveSupportedLanguageTag(tag))
        for (unknown in listOf(null, "", "zz", "und")) {
            assertEquals("en", LanguageUtils.resolveSupportedLanguageTag(unknown))
        }
    }

    @Test fun explicitScriptWinsOverRegionAndLegacyTagsResolve() {
        for ((tag, expected) in mapOf(
            "zh-Hans-TW" to "zh-CN", "zh-Hant-CN" to "zh-TW", "zh_HK" to "zh-TW",
            "pt_BR" to "pt-BR", "pt-AO" to "pt-PT", "iw-IL" to "he", "nb" to "no", "tl" to "fil-PH",
        )) assertEquals(expected, LanguageUtils.resolveSupportedLanguageTag(tag))
    }
}
