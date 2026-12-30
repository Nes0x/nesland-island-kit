package pl.nes0x.islandkit.cards.configuration.validation

import android.content.Context
import pl.nes0x.islandkit.cards.core.R
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.BriefTapPolicy
import pl.nes0x.islandkit.cards.configuration.CardActionKind
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.ConfigurationJson
import pl.nes0x.islandkit.cards.configuration.Gesture
import pl.nes0x.islandkit.cards.configuration.ITEM_KEY_LIMIT
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.LONG_TEXT_LIMIT
import pl.nes0x.islandkit.cards.configuration.NativePlacementChoices
import pl.nes0x.islandkit.cards.configuration.OPTION_TITLE_LIMIT
import pl.nes0x.islandkit.cards.configuration.SHORT_TEXT_LIMIT
import pl.nes0x.islandkit.cards.configuration.SurfaceButton
import pl.nes0x.islandkit.cards.configuration.TRAILING_TEXT_LIMIT
import pl.nes0x.islandkit.cards.configuration.canBeEnabled
import pl.nes0x.islandkit.cards.configuration.compactCellConfigurations
import pl.nes0x.islandkit.cards.configuration.dynamic
import pl.nes0x.islandkit.cards.configuration.expandedPages
import pl.nes0x.islandkit.cards.configuration.hasBriefPage
import pl.nes0x.islandkit.cards.configuration.hasExpanded
import pl.nes0x.islandkit.cards.configuration.hasValue
import pl.nes0x.islandkit.cards.configuration.isDisabled
import pl.nes0x.islandkit.cards.configuration.normalizedChoice
import pl.nes0x.islandkit.cards.configuration.stringValue

private val nativePresentationFields = NativePlacementChoices.keys.associateWith { key ->
    val label = if (key == "nesland_capsule") R.string.native_element_capsule else R.string.native_element_bubble
    BuilderField(key, label, BuilderFieldType.CHOICE, R.string.native_element_presentation_help, NativePlacementChoices.options)
}

class BuilderRules(
    val mode: String,
    private val raw: IslandConfiguration,
    internal val nativePresentationEnabled: Boolean = false,
) {
    val kind = CardKind.fromWire(mode)
    val schema = modeSchema(mode, nativePresentationEnabled)
    // Native host extensions are opt-in; placement switches and image size groups share the same host gate.
    internal val briefTapPolicy = if (nativePresentationEnabled) BriefTapPolicy.KEEP_WITHOUT_PAGE else BriefTapPolicy.PAGE_ONLY
    val fields = if (nativePresentationEnabled && (kind == CardKind.ITEM || kind == CardKind.OPTION)) {
        schema.fields + nativePresentationFields
    } else schema.fields
    val partialUpdate = raw.canBeEnabled("merge")
    val line = !raw.isDisabled("line_visible")
    val icon = raw.hasValue("emoji") || raw.hasValue("icon_b64")
    val standard = !raw.isDisabled("compact_visible") &&
        (!raw.hasValue("compact_cells") || ConfigurationJson.isVariable(raw.stringValue("compact_cells")))
    val buttons by lazy(LazyThreadSafetyMode.NONE) { SurfaceButton.parse(raw.stringValue("exp_buttons")) }
    val hasButtons get() = ConfigurationJson.isVariable(raw.stringValue("exp_buttons")) || buttons.isNotEmpty()
    val cells by lazy(LazyThreadSafetyMode.NONE) { raw.compactCellConfigurations() }
    val pages by lazy(LazyThreadSafetyMode.NONE) { raw.expandedPages() }
    val surface = when (kind) {
        CardKind.BRIEF -> raw.hasBriefPage()
        CardKind.ATTACH -> true
        CardKind.ITEM -> !raw.isDisabled("expanded") && (raw.canBeEnabled("expanded") || raw.hasExpanded() || partialUpdate)
        else -> false
    }
    val cardSurface = kind == CardKind.BRIEF && raw.canBeEnabled("draws_content")

    private val action = raw.stringValue(CardCommand.FIELD).normalizedChoice()

    private val policy = if (mode == CardCommand.MODE) CommandFields(action) else EntryFields(this, raw)

    fun active(key: String) = key in fields && (
        policy.active(key) ||
            // A previously saved native clear may be restricted to a key. Dropping it would clear every match.
            (nativePresentationEnabled && mode == CardCommand.MODE && action == CardCommand.CLEAR.wire &&
                key == "key" && raw.hasValue(key))
        )

    fun actions(field: String) = ACTION_HELP.keys.filter { token ->
        when (CardActionKind.fromToken(token)) {
            CardActionKind.EXPAND -> kind == CardKind.ITEM && surface
            CardActionKind.PEEK -> kind == CardKind.ITEM && line
            // Collapsing or dismissing a card works even when its page is disabled.
            CardActionKind.COLLAPSE -> kind == CardKind.ITEM || kind == CardKind.BRIEF
            CardActionKind.KEEP_ALIVE -> surface && kind != CardKind.ATTACH
            CardActionKind.DEFAULT -> field == "brief_tap" || (kind == CardKind.ITEM && Gesture.entries.any { it.field == field })
            else -> true
        }
    }

    fun characterLimit(fieldName: String): Int? = when (fieldName) {
        "key" -> ITEM_KEY_LIMIT
        "text" -> SHORT_TEXT_LIMIT.takeIf { kind == CardKind.ITEM || kind == CardKind.BRIEF }
        "text2" -> SHORT_TEXT_LIMIT.takeIf { kind == CardKind.ITEM }
        "line_start", "line_end" -> LONG_TEXT_LIMIT.takeIf { kind == CardKind.ITEM }
        "title" -> when (kind) {
            CardKind.BRIEF -> SHORT_TEXT_LIMIT
            CardKind.OPTION -> OPTION_TITLE_LIMIT
            else -> null
        }
        "subtitle" -> LONG_TEXT_LIMIT.takeIf { kind == CardKind.BRIEF }
        "trailing_text" -> TRAILING_TEXT_LIMIT.takeIf { kind == CardKind.BRIEF }
        else -> null
    }

    fun overlongFields(runtime: Boolean = false): Set<String> = payload().filter { (fieldName, fieldValue) ->
        characterLimit(fieldName)?.let { fieldValue.length > it && (!fieldValue.dynamic() || runtime) } == true
    }.keys

    val inputKeys get() = raw.keys

    fun excluding(fields: Set<String>): BuilderRules =
        if (raw.keys.any(fields::contains)) BuilderRules(mode, raw - fields, nativePresentationEnabled) else this

    // A rules instance belongs to one draft. Validation, preview and export share its JSON.
    private val normalized by lazy(LazyThreadSafetyMode.NONE) { buildPayload() }
    fun payload(): IslandConfiguration = normalized

    private fun buildPayload(): IslandConfiguration {
        val result = raw.filterKeys(::active).toMutableMap()
        if (mode == CardCommand.MODE) {
            if (CardCommand.FIELD in result) result[CardCommand.FIELD] = action
            result["kind"]?.let { result["kind"] = it.normalizedChoice() }
            if (action == CardCommand.BATCH.wire && "entries" in result) batch.normalized?.let { result["entries"] = it.toString() }
            return result
        }
        if (kind != CardKind.ITEM) result["kind"] = mode
        // The line inherits legacy compact content even when the pill is custom.
        if (kind == CardKind.ITEM && !standard && line) {
            if (!raw.hasValue("line_start") && raw.hasValue("text")) result["line_start"] = raw.stringValue("text")
            if (!raw.hasValue("line_icon_b64") && !raw.hasValue("line_emoji") && icon) {
                val source = if (raw.hasValue("icon_b64")) "icon_b64" else "emoji"
                result["line_$source"] = raw.stringValue(source)
            }
        }
        if ("compact_cells" in result) {
            cells?.let { cells ->
                val array = ConfigurationJson.array(result.stringValue("compact_cells"))
                cells.forEachIndexed { index, cell ->
                    if (cell.stringValue("icon_b64").isNotBlank() && !cell.stringValue("icon_b64").dynamic()) {
                        array.getJSONObject(index).remove("emoji")
                    }
                }
                result["compact_cells"] = array.toString()
            }
        }
        return result
    }

    val batch by lazy(LazyThreadSafetyMode.NONE) { BatchValidator(raw.stringValue("entries"), nativePresentationEnabled) }

    fun errors(context: Context, runtime: Boolean = false): List<String> =
        ConfigurationValidator(this, context, runtime).errors()

}
