package pl.nes0x.islandkit.cards.configuration.validation

import org.junit.Assert.*
import org.junit.Test
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.NativeImageSize

class NativeImageSizeTest {
    @Test fun optionsAreNativeOnlyAndScopedToTheCorrectSurface() {
        val expanded = NativeImageSize.EXPANDED_FIELD
        val brief = NativeImageSize.BRIEF_FIELD
        val item = mapOf("expanded" to "true", expanded to "large", "key" to "sample")
        assertEquals("large", BuilderRules(CardKind.ITEM.wire, item, true).payload()[expanded])
        assertFalse(expanded in BuilderRules(CardKind.ITEM.wire, item).fields)
        assertFalse(brief in BuilderRules(CardKind.ITEM.wire, item, true).fields)
        val card = mapOf("page" to "true", brief to "extra_large", expanded to "large")
        val native = BuilderRules(CardKind.BRIEF.wire, card, true)
        assertEquals("large", native.payload()[expanded])
        assertEquals("extra_large", native.payload()[brief])
        assertTrue(NativeImageSize.keys.intersect(BuilderRules(CardKind.BRIEF.wire, card).fields.keys).isEmpty())
        assertFalse(expanded in BuilderRules(CardKind.BRIEF.wire, card + ("page" to "false"), true).payload())
        assertTrue(brief in BuilderRules(CardKind.BRIEF.wire, card + ("page" to "false"), true).payload())
        assertFalse(expanded in BuilderRules(CardKind.ITEM.wire, item + ("expanded" to "false"), true).payload())
        assertTrue(NativeImageSize.keys.intersect(BuilderRules(CardKind.ATTACH.wire, emptyMap(), true).fields.keys).isEmpty())
        assertTrue(NativeImageSize.keys.intersect(BuilderRules(CardKind.OPTION.wire, emptyMap(), true).fields.keys).isEmpty())
    }

    @Test fun defaultAndUnresolvedValuesDoNotChangeLegacySizing() {
        listOf(null, "", "standard", "%size", "invalid", "100000").forEach {
            assertSame(NativeImageSize.STANDARD, NativeImageSize.fromWire(it))
        }
        assertEquals(40, NativeImageSize.STANDARD.scaled(40))
        assertEquals(180, NativeImageSize.STANDARD.scaled(180))
        assertEquals(240, NativeImageSize.LARGE.scaled(180))
        assertEquals(320, NativeImageSize.EXTRA_LARGE.scaled(180))
        assertEquals(64, NativeImageSize.STANDARD.customBriefHeightDp)
    }

    @Test fun partialUpdateCanExplicitlyResetSizesWithoutImplicitChanges() {
        val key = NativeImageSize.EXPANDED_FIELD
        assertEquals("standard", BuilderRules("item", mapOf("merge" to "true", key to "standard"), true).payload()[key])
        assertFalse(key in BuilderRules("item", mapOf("merge" to "true"), true).payload())
        assertEquals("%size", BuilderRules("item", mapOf("merge" to "true", key to "%size"), true).payload()[key])
    }
}
