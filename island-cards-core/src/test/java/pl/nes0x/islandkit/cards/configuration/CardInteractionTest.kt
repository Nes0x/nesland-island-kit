package pl.nes0x.islandkit.cards.configuration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardInteractionTest {
    @Test
    fun eventsUseStableWireNamesAndKindScopes() {
        assertEquals("long", CardEvent.LONG_PRESS.wire)
        assertEquals("long_press", CardEvent.LONG_PRESS.field)
        assertEquals(setOf("item"), CardEvent.LONG_PRESS.kinds)
        assertEquals(setOf("brief"), CardEvent.CARD_TAP.kinds)
        assertEquals(setOf("option"), CardEvent.OPTION.kinds)
        assertTrue(CardEvent.BUTTON.supportsId)
        assertTrue(CardEvent.OPTION.supportsId)
        assertFalse(CardEvent.TAP.supportsId)
        assertTrue(CardEvent.fromWire("expanded_tap") == CardEvent.BACKGROUND_TAP)
        assertNull(CardEvent.fromWire("dismissed"))
        CardEvent.entries.forEach { event ->
            assertTrue(event.kinds.isNotEmpty())
            event.kinds.forEach { kind -> assertTrue(kind in CardKinds.all) }
        }
    }

    @Test
    fun filterMatchesOnlyFilledFieldsAndClearsInapplicableOnes() {
        val filter = CardEventFilter(event = "long", kind = "item", key = "timer")
        assertTrue(filter.matches("item", "timer", "long", ""))
        assertFalse(CardEventFilter(identifier = "x").matches("item", "timer", "long", ""))
        assertTrue(CardEventFilter(identifier = "x").matches("item", "timer", "long", "x"))
        assertFalse(filter.matches("brief", "timer", "long", ""))
        assertFalse(filter.matches("item", "other", "long", ""))
        assertFalse(filter.matches("item", "timer", "tap", ""))

        val normalized = CardEventFilter(event = "tap", kind = "option", identifier = "x").normalized()
        assertEquals("", normalized.kind)
        assertEquals("", normalized.identifier)

        val button = CardEventFilter(event = "button", kind = "item", identifier = "ok").normalized()
        assertEquals("item", button.kind)
        assertEquals("ok", button.identifier)
    }

    @Test
    fun sendEventAndCollapseRunBothStepsAndDoNotOpenTheBriefPage() {
        val plan = CardGesture.plan(
            kind = CardKinds.BRIEF,
            gesture = "tap",
            actions = "callback+collapse",
            allowOpen = false,
        )
        assertEquals(listOf(CardActionKind.CALLBACK, CardActionKind.COLLAPSE), plan.steps.map { it.kind })
        assertTrue(plan.consume)
        assertFalse(plan.hostDefault)
        assertFalse(plan.openPageAfterTap)
        assertFalse(plan.swallow)
    }

    @Test
    fun sendEventAloneCanStillOpenTheBriefPage() {
        val plan = CardGesture.plan(CardKinds.BRIEF, "tap", "callback", allowOpen = false)
        assertTrue(plan.openPageAfterTap)
        assertTrue(plan.consume)
        assertEquals(listOf(CardActionKind.CALLBACK), plan.steps.map { it.kind })
    }

    @Test
    fun cardTapSuppressesTheBriefPage() {
        val plan = CardGesture.plan(CardKinds.BRIEF, "tap", "callback", allowOpen = false, cardTapConfigured = true)
        assertFalse(plan.openPageAfterTap)
    }

    @Test
    fun dismissIsAnAliasOfCollapseAndIsNotOfferedTwice() {
        assertFalse("dismiss" in CardGesture.selectableTokens)
        val plan = CardGesture.plan(CardKinds.ITEM, "tap", "dismiss", allowOpen = false)
        assertEquals(listOf(CardActionKind.COLLAPSE), plan.steps.map { it.kind })
        assertEquals("collapse", plan.steps.single().token)
    }

    @Test
    fun openAppBecomesCallbackWhenOpeningIsNotAllowed() {
        val blocked = CardGesture.plan(CardKinds.ITEM, "tap", "open_app", allowOpen = false)
        assertEquals(listOf(CardActionKind.CALLBACK), blocked.steps.map { it.kind })
        val allowed = CardGesture.plan(CardKinds.ITEM, "tap", "open_app", allowOpen = true)
        assertEquals(listOf(CardActionKind.OPEN_APP), allowed.steps.map { it.kind })
    }

    @Test
    fun ignoreAndEmptyListsSwallowTheGesture() {
        assertTrue(CardGesture.plan(CardKinds.ITEM, "tap", "", allowOpen = false).swallow)
        assertTrue(CardGesture.plan(CardKinds.ITEM, "tap", "ignore", allowOpen = false).swallow)
        assertTrue(CardGesture.plan(CardKinds.ITEM, "tap", "none", allowOpen = false).swallow)
        assertTrue(CardGesture.plan(CardKinds.ITEM, "tap", "unknown_token", allowOpen = false).swallow)
    }

    @Test
    fun defaultKeepsTheHostReactionExceptOnExpandedBackgroundTap() {
        val itemTap = CardGesture.plan(CardKinds.ITEM, "tap", "default", allowOpen = false, expandable = true)
        assertFalse(itemTap.consume)
        assertTrue(itemTap.hostDefault)

        val background = CardGesture.plan(CardKinds.ITEM, "expanded_tap", "default", allowOpen = false)
        assertTrue(background.consume)
        assertFalse(background.hostDefault)
        assertTrue(background.swallow)

        val briefDefault = CardGesture.plan(CardKinds.BRIEF, "tap", "default", allowOpen = false)
        assertTrue(briefDefault.hostDefault)
        assertTrue(briefDefault.openPageAfterTap)
    }

    @Test
    fun absentFieldKeepsTheHostDefault() {
        val plan = CardGesture.plan(CardKinds.ITEM, "tap", null, allowOpen = false)
        assertFalse(plan.consume)
        assertTrue(plan.hostDefault)
        assertTrue(plan.steps.isEmpty())
    }

    @Test
    fun targetExpansionAndDuplicatesAreCanonical() {
        val steps = CardGesture.steps("tasker+expand:brief+callback+collapse+expand:brief", allowOpen = false)
        assertEquals(
            listOf(
                CardActionStep(CardActionKind.CALLBACK),
                CardActionStep(CardActionKind.EXPAND_TARGET, "brief"),
                CardActionStep(CardActionKind.COLLAPSE),
            ),
            steps,
        )
        assertEquals("callback+expand:brief+collapse", CardGesture.format(steps))
    }

    @Test
    fun lifecycleEventsKeepTheirConfigurationFields() {
        assertEquals("on_dismiss", CardEvent.DISMISS.field)
        assertEquals("on_timeout", CardEvent.TIMEOUT.field)
        assertEquals("on_expire", CardEvent.EXPIRE.field)
        assertEquals("on_shown", CardEvent.SHOWN.field)
        assertEquals("on_hidden", CardEvent.HIDDEN.field)
        assertEquals("on_open", CardEvent.OPEN.field)
        assertNull(CardEvent.BUTTON.field)
    }
}
