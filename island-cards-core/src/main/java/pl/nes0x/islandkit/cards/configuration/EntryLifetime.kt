package pl.nes0x.islandkit.cards.configuration

/** Untouched entries retain reference identity for delayed host requests. Deadlines are wall-clock times. */
object EntryLifetime {
    const val EXPIRY = "_exp"
    private const val MAX_RECHECK_MS = 24L * 60 * 60 * 1_000

    fun delayUntil(deadline: Long, now: Long): Long = when {
        deadline <= now -> 0L
        now <= Long.MAX_VALUE - MAX_RECHECK_MS && deadline > now + MAX_RECHECK_MS -> MAX_RECHECK_MS
        else -> deadline - now
    }

    fun durationMs(seconds: Long): Long = seconds.coerceIn(0L, Long.MAX_VALUE / 1_000L) * 1_000L

    fun earliest(load: (String) -> List<IslandConfiguration>): Long? =
        entryLimits.keys.minOf { kind -> load(kind).minOfOrNull(::expiry) ?: Long.MAX_VALUE }
            .takeUnless { it == Long.MAX_VALUE }

    fun expiry(configuration: IslandConfiguration): Long = configuration[EXPIRY]?.toLongOrNull() ?: Long.MAX_VALUE

    fun isLive(configuration: IslandConfiguration, now: Long): Boolean = expiry(configuration) > now

    class Publication(
        val live: Map<String, List<IslandConfiguration>>,
        val changes: Map<String, List<IslandConfiguration>>,
        val expired: List<Pair<String, IslandConfiguration>>,
        val nextExpiry: Long?,
    )

    /** Drop entries past their expiry and find the next deadline without touching live order. */
    fun publication(now: Long, load: (String) -> List<IslandConfiguration>): Publication {
        val changes = mutableMapOf<String, List<IslandConfiguration>>()
        val expired = mutableListOf<Pair<String, IslandConfiguration>>()
        var next = Long.MAX_VALUE
        val live = entryLimits.keys.associateWith { kind ->
            val entries = load(kind)
            var retained: MutableList<IslandConfiguration>? = null
            entries.forEachIndexed { index, entry ->
                val deadline = expiry(entry)
                if (deadline <= now) {
                    if (retained == null) retained = entries.subList(0, index).toMutableList()
                    expired.add(kind to entry)
                } else {
                    retained?.add(entry)
                    next = minOf(next, deadline)
                }
            }
            retained?.also { changes[kind] = it } ?: entries
        }
        return Publication(live, changes, expired, next.takeUnless { it == Long.MAX_VALUE })
    }
}
