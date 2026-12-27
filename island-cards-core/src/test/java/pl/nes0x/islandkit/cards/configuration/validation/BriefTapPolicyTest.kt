package pl.nes0x.islandkit.cards.configuration.validation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BriefTapPolicyTest {
    @Test fun nativePageLessTapAndKeyScopedClearSurviveFilteringOnlyInTheNativeHost() {
        val card = mapOf("page" to "false", "brief_tap" to "callback", "on_shown" to "remove")
        val native = BuilderRules("brief", card, nativePresentationEnabled = true)
        assertTrue(native.payload()["brief_tap"] == "callback")
        assertFalse("on_shown" in native.payload())
        val clear = mapOf("action" to "clear", "key" to "desk")
        assertTrue(BuilderRules("action", clear, true).payload() == clear)
        assertFalse("key" in BuilderRules("action", clear).payload())
    }

    @Test
    fun briefTapIsInactiveWithoutAPage() {
        // Shared policy with TaskerIslandIntegration: page off hides page-bound interactions.
        val rules = BuilderRules(
            "brief",
            mapOf(
                "kind" to "brief",
                "key" to "desk",
                "title" to "Desk",
                "page" to "false",
                "brief_tap" to "callback+collapse",
            ),
        )
        assertFalse(rules.active("brief_tap"))
        assertFalse("brief_tap" in rules.payload())
    }

    @Test
    fun collapseIsOfferedOnceWithoutAPage() {
        val rules = BuilderRules(
            "brief",
            mapOf("kind" to "brief", "key" to "desk", "title" to "Desk", "page" to "false"),
        )
        assertTrue("collapse" in rules.actions("brief_tap"))
        assertFalse("dismiss" in rules.actions("brief_tap"))
        assertTrue("collapse" in rules.actions("card_tap"))
        assertFalse("dismiss" in rules.actions("card_tap"))
    }
}
