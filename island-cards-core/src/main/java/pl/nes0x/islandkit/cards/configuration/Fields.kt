package pl.nes0x.islandkit.cards.configuration

const val ITEM_KEY_LIMIT = 40
const val CELL_KEY_LIMIT = 18
const val DEFAULT_ENTRY_KEY = "default"
const val TOKEN_LIMIT = 256
const val MAX_EXPANDED_TIMEOUT_SECONDS = 86_400
const val SHORT_TEXT_LIMIT = 32
const val LONG_TEXT_LIMIT = 120
const val TRAILING_TEXT_LIMIT = 16
const val OPTION_TITLE_LIMIT = 48
val PANEL_HEIGHT_DP = 80..640
val ATTACHMENT_HEIGHT_DP = 40..240
val BEAT_MS = 250f..2000f
const val MAX_REQUEST_CHARS = 400_000
const val MAX_REQUEST_FIELDS = 64
val entryLimits = CardKind.entries.associate { it.wire to it.liveLimit }
val LEGACY_HOST_FIELDS = setOf("expanded_timeout_s", "on_timeout", "on_dismiss")

fun targetKey(raw: IslandConfiguration): String = raw.stringValue("key").ifBlank { DEFAULT_ENTRY_KEY }.take(ITEM_KEY_LIMIT)

/** Display limits are UTF-16 budgets. Never leave half of an emoji in a rendered field. */
internal fun String.displayPrefix(limit: Int): String {
    if (length <= limit) return this
    val splitPair = limit > 0 && this[limit - 1].isHighSurrogate() && this[limit].isLowSurrogate()
    return substring(0, if (splitPair) limit - 1 else limit)
}

// Keep the two directions of editor and wire aliases in sync.
private val titleAliases = mapOf("title" to "text")
private val briefAliases = titleAliases + ("page_height" to "exp_height")
private fun aliases(mode: String) = when (CardKind.fromWire(mode)) {
    CardKind.BRIEF -> briefAliases
    CardKind.OPTION -> titleAliases
    else -> emptyMap()
}

fun builderAliasTarget(mode: String, key: String) = aliases(mode).entries.firstOrNull { it.value == key }?.key
fun builderLegacyAlias(mode: String, key: String) = aliases(mode)[key]

fun IslandConfiguration.fieldValueOrAlias(mode: String, key: String): String =
    stringValue(key).ifBlank { builderLegacyAlias(mode, key)?.let { stringValue(it) }.orEmpty() }

val taskerVariable = Regex("%[A-Za-z][A-Za-z0-9_]*")
fun String.dynamic() = taskerVariable.containsMatchIn(this)

fun briefCardShape(value: String): String =
    if (value.trim().equals("square", ignoreCase = true)) "square" else "wide"

fun IslandConfiguration.hasValue(key: String) = stringValue(key).isNotBlank()
fun IslandConfiguration.canBeEnabled(key: String) = booleanValue(key) || stringValue(key).dynamic()
