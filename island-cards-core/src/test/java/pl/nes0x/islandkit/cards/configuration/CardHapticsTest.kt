package pl.nes0x.islandkit.cards.configuration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardHapticsTest {
    @Test
    fun `valid haptic values cover default, off and custom type with intensity`() {
        assertTrue(CardHaptics.isValid(""))
        assertTrue(CardHaptics.isValid("default"))
        assertTrue(CardHaptics.isValid("off"))
        assertTrue(CardHaptics.isValid("click:50"))
        assertTrue(CardHaptics.isValid("default:100"))
        assertFalse(CardHaptics.isValid("click:5"))
        assertFalse(CardHaptics.isValid("click:101"))
        assertFalse(CardHaptics.isValid("click"))
        assertFalse(CardHaptics.isValid("loud:50"))
        assertFalse(CardHaptics.isValid("off:50"))
    }

    @Test
    fun `round trip keeps mode type and intensity`() {
        assertEquals(CardHaptics.Config("default", "default", 100), CardHaptics.parse("default"))
        assertEquals(CardHaptics.Config("off", "default", 100), CardHaptics.parse("off"))
        assertEquals(CardHaptics.Config("custom", "strong", 75), CardHaptics.parse("strong:75"))
        assertEquals("strong:75", CardHaptics.parse("strong:75").wire)
        assertEquals("default", CardHaptics.parse("").wire)
    }

    @Test
    fun `surface button keeps legacy four fields and optional haptic field`() {
        val legacy = SurfaceButton.parse("""[{"label":"OK","id":"ok","actions":"callback","value":"1"}]""").single()
        assertEquals("", legacy.haptic)
        assertEquals(legacy, SurfaceButton(legacy.label, legacy.identifier, legacy.actions, legacy.value))

        val withHaptic = SurfaceButton.parse("""[{"label":"OK","id":"ok","actions":"callback","haptic":"strong:70"}]""").single()
        assertEquals("strong:70", withHaptic.haptic)
        val encoded = SurfaceButton.encode(listOf(withHaptic))
        assertEquals(withHaptic, SurfaceButton.parse(encoded).single())

        val plain = SurfaceButton(label = "Close", actions = "collapse")
        assertFalse("haptic" in SurfaceButton.encode(listOf(plain)))
    }
}
