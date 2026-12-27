package pl.nes0x.islandkit.cards.configuration

/** Untouched entries retain reference identity for delayed host requests. Deadlines are wall-clock times. */
object EntryLifetime {
    const val EXPIRY = "_exp"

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
