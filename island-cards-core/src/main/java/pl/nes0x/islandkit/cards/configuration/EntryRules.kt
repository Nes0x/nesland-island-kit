package pl.nes0x.islandkit.cards.configuration

/** Validated fields and their resolved target. The key can come from a host default. */
data class EntryUpdate(val kind: String, val key: String, val fields: IslandConfiguration)

enum class BriefTapPolicy { PAGE_ONLY, KEEP_WITHOUT_PAGE }

/** A non-evicting host capacity was reached. The caller must not persist a partial batch. */
class EntryCapacityExceeded(val kind: String, val maximum: Int) : IllegalArgumentException()

/** Pure entry transitions. A host writes the returned lists only after the whole request succeeds. */
class EntryRules @JvmOverloads constructor(
    private val briefTap: BriefTapPolicy,
    // By default legacy providers keep rolling latest-entry limits. A native host may
    // retain entries until explicit removal, expiry or replacement instead.
    private val retainedLimits: Map<String, Int> = emptyMap(),
) {
    init {
        require(retainedLimits.all { (kind, maximum) -> kind in entryLimits && maximum > 0 })
    }
    fun upsert(entries: List<IslandConfiguration>, update: EntryUpdate, now: Long): List<IslandConfiguration> {
        val (kind, key, fields) = update
        val retainedLimit = retainedLimits[kind]
        val limit = retainedLimit ?: entryLimits.getValue(kind)
        if (retainedLimit != null) {
            val replacingLive = entries.any { it["key"] == key && EntryLifetime.isLive(it, now) }
            if (!replacingLive && entries.count { EntryLifetime.isLive(it, now) } >= retainedLimit) {
                throw EntryCapacityExceeded(kind, retainedLimit)
            }
        }
        val previous = if (fields.booleanValue("merge")) {
            entries.firstOrNull { it["key"] == key && EntryLifetime.isLive(it, now) }.orEmpty()
        } else emptyMap()
        val updated = merge(update, previous)
        updated.keys.removeAll(commandFields)
        updated["key"] = key
        expiryAfterUpdate(fields, previous, now)?.let { updated[EntryLifetime.EXPIRY] = it }
        return buildList(entries.size + 1) {
            add(updated)
            var liveCount = 1
            for (entry in entries) {
                if (entry["key"] == key) continue
                // Deadlines can pass before a delayed publication. Keep the expiry event
                // even at the tail, without evicting a live entry to make room for it.
                if (EntryLifetime.isLive(entry, now)) {
                    if (retainedLimit == null && liveCount >= limit) continue
                    liveCount++
                }
                add(entry)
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
        val duration = EntryLifetime.durationMs(seconds)
        return if (now > Long.MAX_VALUE - duration) Long.MAX_VALUE.toString() else (now + duration).toString()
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
        val commandFields = setOf(
            CardCommand.FIELD, "token", "json", "peek", "peek_ms", "expand", "merge", "expire_s", EntryLifetime.EXPIRY, "entries",
        )
    }
}
