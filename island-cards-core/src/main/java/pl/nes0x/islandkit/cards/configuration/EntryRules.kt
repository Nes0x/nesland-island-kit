package pl.nes0x.islandkit.cards.configuration

/** Validated fields and their resolved target. The key can come from a host default. */
data class EntryUpdate(val kind: String, val key: String, val fields: IslandConfiguration)

enum class BriefTapPolicy { PAGE_ONLY, KEEP_WITHOUT_PAGE }

/** Pure entry transitions. A host writes the returned lists only after the whole request succeeds. */
class EntryRules(private val briefTap: BriefTapPolicy) {
    fun upsert(entries: List<IslandConfiguration>, update: EntryUpdate, now: Long): List<IslandConfiguration> {
        val (kind, key, fields) = update
        val limit = entryLimits.getValue(kind)
        val previous = if (fields.booleanValue("merge")) {
            entries.firstOrNull { it["key"] == key && EntryLifetime.isLive(it, now) }.orEmpty()
        } else emptyMap()
        val updated = merge(update, previous)
        updated.keys.removeAll(commandFields)
        updated["key"] = key
        expiryAfterUpdate(fields, previous, now)?.let { updated[EntryLifetime.EXPIRY] = it }
        return buildList(limit) {
            add(updated)
            for (entry in entries) {
                if (size == limit) break
                if (entry["key"] != key) add(entry)
            }
        }
    }

    private fun merge(update: EntryUpdate, previous: IslandConfiguration): MutableMap<String, String> {
        val (kind, _, input) = update
        val updated = LinkedHashMap(previous)
        if (kind == CardKinds.BRIEF) {
            // Migrate each side before overlaying the patch so a legacy tap can replace brief_tap.
            if (briefTap == BriefTapPolicy.KEEP_WITHOUT_PAGE) updated.normalizeBriefTap()
            updated.putAll(if ("tap" in input) input.toMutableMap().apply { normalizeBriefTap() } else input)
            if (input.isDisabled("page")) removePage(updated, input, previous)
        } else {
            updated.putAll(input)
            if (kind == CardKinds.ITEM && input.isDisabled("expanded")) updated.keys.removeAll(::surfaceField)
        }
        return updated
    }

    private fun removePage(
        updated: MutableMap<String, String>,
        input: IslandConfiguration,
        previous: IslandConfiguration,
    ) {
        val card = if ("draws_content" in input) updated else previous
        val content = if (card.booleanValue("draws_content")) card.filterKeys { it in cardContentFields } else emptyMap()
        updated.keys.removeAll { surfaceField(it) && (it != "brief_tap" || briefTap == BriefTapPolicy.PAGE_ONLY) }
        updated.putAll(content)
        updated.remove("tap")
    }

    private fun expiryAfterUpdate(input: IslandConfiguration, previous: IslandConfiguration, now: Long): String? {
        val seconds = input.stringValue("expire_s").trim().toLongOrNull() ?: return previous[EntryLifetime.EXPIRY]
        if (seconds <= 0) return null
        val maximum = (Long.MAX_VALUE - now) / MILLIS_PER_SECOND
        return (now + seconds.coerceAtMost(maximum) * MILLIS_PER_SECOND).toString()
    }

    /** Repeated keys merge against earlier operations in the same batch. No partial result escapes. */
    fun batch(
        updates: Sequence<EntryUpdate>,
        now: Long,
        load: (String) -> List<IslandConfiguration>,
    ): Map<String, List<IslandConfiguration>> {
        val changes = linkedMapOf<String, List<IslandConfiguration>>()
        for (update in updates) {
            val kind = update.kind
            changes[kind] = upsert(changes[kind] ?: load(kind), update, now)
        }
        return changes
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
        val commandFields = setOf(
            CardCommand.FIELD, "token", "json", "peek", "peek_ms", "expand", "merge", "expire_s", EntryLifetime.EXPIRY, "entries",
        )
    }
}
