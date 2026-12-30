package pl.nes0x.taskerislandintegration.builder

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import pl.nes0x.islandkit.cards.configuration.CardKind

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BuilderLinkTest {
    @Test fun resolvesVisibleFieldsWithoutChangingIncompleteDraftOrMode() {
        val state = BuilderState().apply {
            nativePresentationEnabled = true
            setField("text", "%draft")
            setField("token", "private")
            setField("compact_visible", "true")
            setField("line_visible", "false")
        }
        val original = state.draft()
        val rules = state.rules()
        fun resolve(key: String) = BuilderLink.forControl(key)?.resolve(state, rules)
        assertEquals(BuilderLinkDestination.CONTENT, resolve("text"))
        assertEquals(BuilderLinkDestination.OPTIONS, resolve("line_visible"))
        val page = requireNotNull(resolve("text2"))
        val focus = requireNotNull(resolveBuilderOptionLink(state, rules, page))
        assertEquals(BuilderOptionCategory.PILL.name, focus.section)
        assertNotNull(focus.subgroup)
        assertNull(resolve("match_title"))
        assertNull(BuilderLink.forControl("token"))
        assertNull(BuilderLink.forControl("icon_b64"))
        assertFalse(BuilderLink.entries.any { it.key.contains("private") || it.key.contains("%draft") })
        assertEquals(CardKind.ITEM.wire, state.mode)
        assertEquals(original, state.draft())
    }

    @Test fun expandedSizeLinkRequiresAnActiveNativeSurface() {
        val state = BuilderState()
        val link = requireNotNull(BuilderLink.forControl("nesland_expanded_image_size"))
        state.setField("expanded", "true")
        assertNull(link.resolve(state, state.rules()))
        state.nativePresentationEnabled = true
        assertNotNull(link.resolve(state, state.rules()))
        state.setField("expanded", "false")
        assertNull(link.resolve(state, state.rules()))
    }

    @Test fun everySectionUsesStableUniqueKeysAndTabs() {
        val sections = BuilderLinkDestination.entries
        assertEquals(sections.size, sections.map { it.key }.distinct().size)
        sections.forEach { assertSame(it, BuilderLink.parse(it.key)?.section) }
        builderSteps(true).forEach { assertEquals(it, BuilderLinkDestination.forStep(it).step) }
    }
}
