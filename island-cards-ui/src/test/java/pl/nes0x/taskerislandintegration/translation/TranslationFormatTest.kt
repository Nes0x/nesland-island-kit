package pl.nes0x.taskerislandintegration.translation

import org.junit.Assert.*
import org.junit.Test

class TranslationFormatTest {
    @Test fun positionalReorderingIsAllowed() {
        assertTrue(TranslationFormat.isValid("%1\$s has %2\$d", "%2\$d items for %1\$s"))
    }

    @Test fun missingOrWrongTypeIsRejected() {
        assertFalse(TranslationFormat.isValid("%1\$s: %2\$d", "%1\$s"))
        assertFalse(TranslationFormat.isValid("%1\$s: %2\$d", "%1\$s %2\$s"))
        assertFalse(TranslationFormat.isValid("%1\$s", "%1\$s %2\$s"))
        assertFalse(TranslationFormat.isValid("%1\$s", "%1\$s 100%"))
    }

    @Test fun apostrophesAndLiteralPercentAreHandled() {
        assertTrue(TranslationFormat.isValid("100%", "100% gotowe"))
        assertTrue(TranslationFormat.isValid("%1\$s 100%%", "It's %1\$s 100%%"))
    }

    @Test fun emptyOrControlTextIsRejected() {
        assertFalse(TranslationFormat.isValid("Hello", ""))
        assertFalse(TranslationFormat.isValid("Hello", "Hi\u0000"))
    }

    @Test fun exportEscapesXmlAndAndroidSyntax() {
        val xml = TranslationFormat.toXml(mapOf("title" to "A & B <C>\n\"quote\" \\"))
        assertTrue(xml.contains("&amp;"))
        assertTrue(xml.contains("&lt;C&gt;"))
        assertTrue(xml.contains("\\n"))
        assertTrue(xml.contains("\\&quot;quote\\&quot;"))
        assertTrue(xml.contains("\\\\"))
    }

    @Test fun stableKeyUsesCanonicalLocale() {
        assertEquals("pt-BR:label", TranslationStore.storageKey("pt_BR", "label"))
        assertEquals("pt-BR:label", TranslationStore.storageKey("pt-br", "label"))
    }
}
