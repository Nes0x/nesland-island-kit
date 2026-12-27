package pl.nes0x.islandkit.cards.configuration

/** Stable command names. SET is the absence of a command, never a picker option. */
enum class CardCommand(val wire: String, val acceptsKind: Boolean = false, val acceptsKey: Boolean = true) {
    SET("", acceptsKey = false),
    REMOVE("remove", acceptsKind = true),
    CLEAR("clear", acceptsKind = true, acceptsKey = false),
    EXPAND("expand"),
    COLLAPSE("collapse", acceptsKind = true),
    DISMISS("dismiss", acceptsKind = true),
    PEEK("peek"),
    KEEP_ALIVE("keep_alive", acceptsKind = true),
    REPUBLISH("republish", acceptsKey = false),
    OPEN_APP("open_app", acceptsKind = true),
    BATCH("batch", acceptsKey = false);

    companion object {
        const val FIELD = "action"
        const val MODE = "action"
        val peekRangeMs = 1_000L..8_000L
        val choices = entries.filterNot { it == SET }.map { it.wire }
        private val byWire = entries.associateBy { it.wire }

        /** Call after normalization. Unknown and dynamic values must never become SET. */
        fun fromWire(value: String): CardCommand? = byWire[value]
    }
}
