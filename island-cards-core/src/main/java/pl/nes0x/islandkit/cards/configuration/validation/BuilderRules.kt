package pl.nes0x.islandkit.cards.configuration.validation

import android.content.Context
import pl.nes0x.islandkit.cards.core.R
import pl.nes0x.islandkit.cards.configuration.CardCommand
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
    private val nativePresentationEnabled: Boolean = false,
) {
    val schema = modeSchema(mode)
    // Native host extensions are opt-in and deliberately not exposed by shared UI groups.
    val fields = if (nativePresentationEnabled && mode in setOf("item", "option")) {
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
    val surface = when (mode) {
        "brief" -> raw.hasBriefPage()
        "attach" -> true
        "item" -> !raw.isDisabled("expanded") && (raw.canBeEnabled("expanded") || raw.hasExpanded() || partialUpdate)
        else -> false
    }
    val cardSurface = mode == "brief" && raw.canBeEnabled("draws_content")

    private val action = raw.stringValue(CardCommand.FIELD).normalizedChoice()

    private val policy = if (mode == CardCommand.MODE) CommandFields(action) else EntryFields(this, raw)

    fun active(key: String) = key in fields && policy.active(key)

    fun actions(field: String) = ACTION_HELP.keys.filter { token ->
        when (token) {
            "expand" -> mode == "item" && surface
            "peek" -> mode == "item" && line
            // Collapsing or dismissing a card works even when its page is disabled.
            "collapse" -> mode == "item" || mode == "brief"
            "keep_alive" -> surface && mode != "attach"
            "default" -> field == "brief_tap" || (mode == "item" && Gesture.entries.any { it.field == field })
            else -> true
        }
    }

    fun characterLimit(fieldName: String): Int? = when (fieldName) {
        "key" -> ITEM_KEY_LIMIT
        "text" -> SHORT_TEXT_LIMIT.takeIf { mode in setOf("item", "brief") }
        "text2" -> SHORT_TEXT_LIMIT.takeIf { mode == "item" }
        "line_start", "line_end" -> LONG_TEXT_LIMIT.takeIf { mode == "item" }
        "title" -> when (mode) {
            "brief" -> SHORT_TEXT_LIMIT
            "option" -> OPTION_TITLE_LIMIT
            else -> null
        }
        "subtitle" -> LONG_TEXT_LIMIT.takeIf { mode == "brief" }
        "trailing_text" -> TRAILING_TEXT_LIMIT.takeIf { mode == "brief" }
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
        if (mode != "item") result["kind"] = mode
        // The line inherits legacy compact content even when the pill is custom.
        if (mode == "item" && !standard && line) {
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
