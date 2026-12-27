package pl.nes0x.islandkit.cards.configuration

/** Resolved event data. Hosts retain their own broadcast actions, filters and variable prefixes. */
data class CardEventData(
    val kind: String,
    val key: String,
    val gesture: String,
    val identifier: String = "",
    val value: String = "",
    val data: String = "",
) {
    fun fields(): IslandConfiguration = mapOf(
        KIND to kind, KEY to key, GESTURE to gesture, ID to identifier, VALUE to value, DATA to data,
    )

    companion object {
        const val KIND = "kind"
        const val KEY = "key"
        const val GESTURE = "gesture"
        const val ID = "id"
        const val VALUE = "value"
        const val DATA = "data"
        val names = listOf(KIND, KEY, GESTURE, ID, VALUE, DATA)
    }
}
