package pl.nes0x.islandkit.cards.configuration

import org.junit.Assert.*
import org.junit.Test
import pl.nes0x.islandkit.cards.configuration.validation.CommandFields

class EntryRulesTest {
    private val rules = EntryRules(BriefTapPolicy.KEEP_WITHOUT_PAGE)
    private fun update(vararg fields: Pair<String, String>) = EntryUpdate(CardKinds.ITEM, "desk", mapOf(*fields))

    @Test fun rollingLimitCountsLiveEntriesAndPublishesEveryExpiredRecordOnce() {
        val due = mapOf("key" to "due", EntryLifetime.EXPIRY to "100")
        val late = mapOf("key" to "late", EntryLifetime.EXPIRY to "99")
        val kept = (1..5).map { mapOf("key" to "item$it") }
        val saved = rules.upsert(listOf(due) + kept + late, update("expire_s" to "2"), 100)
        val result = EntryLifetime.publication(100) { if (it == CardKinds.ITEM) saved else emptyList() }
        assertEquals(listOf("desk") + kept.map { it["key"] }, result.live.getValue(CardKinds.ITEM).map { it["key"] })
        assertEquals(listOf(due, late), result.expired.map { it.second })
        assertEquals(2_100L, result.nextExpiry)
        assertTrue(EntryLifetime.publication(100, result.live::getValue).expired.isEmpty())
    }

    @Test fun clockChangesRescheduleFromWallTimeWithoutLongOverflow() {
        val timed = mapOf(EntryLifetime.EXPIRY to "501")
        assertEquals(501L, EntryLifetime.earliest { if (it == CardKinds.OPTION) listOf(timed) else emptyList() })
        assertNull(EntryLifetime.earliest { listOf(emptyMap()) })
        assertEquals(0L, EntryLifetime.delayUntil(501, 501))
        assertEquals(1L, EntryLifetime.delayUntil(501, 500))
        assertEquals(86_400_000L, EntryLifetime.delayUntil(Long.MAX_VALUE, 0))
        assertEquals(86_400_000L, EntryLifetime.delayUntil(Long.MAX_VALUE, -10))
        assertEquals(1L, EntryLifetime.delayUntil(Long.MAX_VALUE, Long.MAX_VALUE - 1))
        val now = 1_700_000_000_000L
        val saved = rules.upsert(emptyList(), update("expire_s" to Long.MAX_VALUE.toString()), now)
        assertTrue(EntryLifetime.expiry(saved.single()) > now)
    }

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

    @Test fun providerStillKeepsFourNewestBriefCardsButOptInHostRetainsThem() {
        val updates = (0..5).map { EntryUpdate(CardKinds.BRIEF, "b$it", mapOf("title" to "$it")) }
        val original = rules.batch(updates.asSequence(), 0) { emptyList() }.getValue(CardKinds.BRIEF)
        assertEquals(listOf("b5", "b4", "b3", "b2"), original.map { it["key"] })

        val retaining = EntryRules(BriefTapPolicy.KEEP_WITHOUT_PAGE, retainedLimits = mapOf(CardKinds.BRIEF to 6))
        val retained = retaining.batch(updates.asSequence(), 0) { emptyList() }.getValue(CardKinds.BRIEF)
        assertEquals(6, retained.size)
        val problem = assertThrows(EntryCapacityExceeded::class.java) {
            retaining.upsert(retained, EntryUpdate(CardKinds.BRIEF, "new", emptyMap()), 0)
        }
        assertEquals(CardKinds.BRIEF, problem.kind)
        assertEquals(6, problem.maximum)
        assertEquals("b0", retained.last()["key"])
    }

    @Test fun retainedCapacityUsesOnlyLiveEntriesAndLeavesExpiredEventsForPublication() {
        val retaining = EntryRules(BriefTapPolicy.KEEP_WITHOUT_PAGE, retainedLimits = mapOf(CardKinds.BRIEF to 2))
        val expired = mapOf("key" to "dead", "_exp" to "100")
        val kept = mapOf("key" to "live", "title" to "keep")
        val saved = retaining.upsert(listOf(kept, expired), EntryUpdate(CardKinds.BRIEF, "new", emptyMap()), 100)
        assertEquals(3, saved.size)
        val publication = EntryLifetime.publication(100) { if (it == CardKinds.BRIEF) saved else emptyList() }
        assertEquals(listOf("new", "live"), publication.live.getValue(CardKinds.BRIEF).map { it["key"] })
        assertEquals(listOf(CardKinds.BRIEF to expired), publication.expired)
    }

    @Test fun retainedCapacityAllowsExistingKeyUpdatesWithoutTruncatingImportedCollection() {
        val retaining = EntryRules(BriefTapPolicy.KEEP_WITHOUT_PAGE, retainedLimits = mapOf(CardKinds.BRIEF to 2))
        val imported = listOf("a", "b", "c").map { mapOf("key" to it) }
        val updated = retaining.upsert(imported, EntryUpdate(CardKinds.BRIEF, "c", mapOf("title" to "changed")), 0)
        assertEquals(listOf("c", "a", "b"), updated.map { it["key"] })
        assertEquals("changed", updated.first()["title"])
        assertThrows(EntryCapacityExceeded::class.java) {
            retaining.upsert(updated, EntryUpdate(CardKinds.BRIEF, "d", emptyMap()), 0)
        }
    }
}
