package pl.nes0x.islandkit.cards.configuration

import org.junit.Assert.*
import org.junit.Test
import pl.nes0x.islandkit.cards.configuration.validation.CommandFields

class EntryRulesTest {
    private val rules = EntryRules(BriefTapPolicy.KEEP_WITHOUT_PAGE)
    private fun update(vararg fields: Pair<String, String>) = EntryUpdate(CardKinds.ITEM, "desk", mapOf(*fields))

    @Test fun orderedBatchKeepsEmptyValuesAndExpiryButNotCredentials() {
        val first = update("text" to "a", "token" to "private", "expire_s" to "4", "data" to "%input")
        val patch = update("text" to "", "merge" to "1", "_exp" to "123")
        var loads = 0
        val changes = rules.batch(sequenceOf(first, patch), 1_000) { loads++; emptyList() }
        val saved = changes.getValue(CardKinds.ITEM).single()
        assertEquals(1, loads)
        assertEquals(mapOf("key" to "desk", "text" to "", "_exp" to "5000", "data" to "%input"), saved)
        val clear = update("merge" to "true", "expire_s" to "0")
        assertFalse("_exp" in rules.upsert(listOf(saved), clear, 4_999).single())
        assertFalse("data" in rules.upsert(listOf(saved), patch, 5_000).single())
    }

    @Test fun briefTapPolicyIsExplicitForLegacyAndCurrentFields() {
        val previous = listOf(mapOf("key" to "desk", "brief_tap" to "callback", "draws_content" to "true", "exp_body" to "text"))
        val patch = EntryUpdate(CardKinds.BRIEF, "desk", mapOf("tap" to "ignore", "page" to "false", "merge" to "true"))
        val native = rules.upsert(previous, patch, 0).single()
        val provider = EntryRules(BriefTapPolicy.PAGE_ONLY).upsert(previous, patch, 0).single()
        assertEquals("ignore", native["brief_tap"])
        assertEquals(native - "brief_tap", provider)
        assertEquals("text", provider["exp_body"])
        assertFalse("tap" in provider)
    }

    @Test fun publicationKeepsUnchangedIdentitiesAndExpiresOnce() {
        val expired = mapOf("key" to "expired", "_exp" to "500")
        val live = mapOf("key" to "live", "_exp" to "501")
        val untouched = listOf(mapOf("key" to "other"))
        val state = EntryLifetime.publication(500) { if (it == CardKinds.ITEM) listOf(expired, live) else untouched }
        assertSame(untouched, state.live[CardKinds.BRIEF])
        assertSame(live, state.changes.getValue(CardKinds.ITEM).single())
        assertEquals(listOf(CardKinds.ITEM to expired), state.expired)
        assertEquals(501L, state.nextExpiry)
        assertTrue(EntryLifetime.publication(500, state.live::getValue).expired.isEmpty())
    }

    @Test fun dynamicAndUnknownCommandsCannotBecomeSet() {
        assertNull(CardCommand.fromWire("%command"))
        assertNull(CardCommand.fromWire("unknown"))
        assertEquals(CardCommand.SET, CardCommand.fromWire(""))
        assertTrue(CommandFields("%command").active("entries"))
        assertFalse(CommandFields("clear").active("key"))
        assertTrue(CommandFields("dismiss").active("kind"))
        assertEquals(CardCommand.choices.distinct(), CardCommand.choices)
        assertFalse("" in CardCommand.choices)
    }
}
