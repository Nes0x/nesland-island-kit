package pl.nes0x.islandkit.cards.configuration.validation

import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.FieldLabel
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.ConfigurationProblem
import pl.nes0x.islandkit.cards.core.R
import pl.nes0x.islandkit.cards.configuration.ConfigurationJson
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.dynamic
import pl.nes0x.islandkit.cards.configuration.normalizedKind
import pl.nes0x.islandkit.cards.configuration.pageFields
import pl.nes0x.islandkit.cards.configuration.parseConfiguration
import pl.nes0x.islandkit.cards.configuration.shorthandEntries
import pl.nes0x.islandkit.cards.configuration.stringValue

/** Validate nested shapes independently of serialization and field visibility. */
object ListValidator {
    private val members = mapOf(
        "exp_buttons" to setOf("label", "id", "value", "actions", "haptic"),
        "exp_rows" to setOf("label", "value"),
        "compact_cells" to setOf("key", "emoji", "icon_b64", "text", "tone", "solo_only"),
        "exp_pages" to pageFields,
    )

    fun checkLists(configuration: IslandConfiguration) {
        cleanLists(configuration.toMutableMap(), mutableListOf(), "")
    }

    /** Work on a private copy so even a failed nested import leaves the draft untouched. */
    fun cleanLists(
        configuration: MutableMap<String, String>, unknown: MutableList<String>, path: String, runtime: Boolean = false,
    ) = cleanLists(configuration, unknown, path, runtime, nativePresentationEnabled = false)

    fun cleanLists(
        configuration: MutableMap<String, String>, unknown: MutableList<String>, path: String,
        runtime: Boolean, nativePresentationEnabled: Boolean,
    ) {
        for (key in ConfigurationJson.lists) {
            val value = configuration.stringValue(key).trim()
            if (value.isBlank()) continue
            fun label(): FieldLabel {
                val mode = if (key == "entries") CardCommand.MODE else CardKind.ITEM.wire
                return FieldLabel(modeSchema(mode).fields.getValue(key).label)
            }
            val limit = ConfigurationJson.listLimit(key)
            if (ConfigurationJson.isVariable(value)) {
                if (runtime) throw ConfigurationProblem(R.string.inline_check_lists_1d93df50)
                continue
            }
            val labelled = key == "exp_buttons" || key == "exp_rows"
            if (labelled && !value.startsWith("[")) {
                // Older profiles accepted extra shorthand rows. The renderer still caps them at 64.
                for ((index, item) in shorthandEntries(value).withIndex()) {
                    if (index >= limit) {
                        if (runtime && key == "exp_rows") break
                        throw ConfigurationProblem(R.string.list_limit, label(), limit)
                    }
                    if (item.substringBefore('=').isBlank()) {
                        throw ConfigurationProblem(R.string.list_missing_label, label(), index + 1)
                    }
                }
                continue
            }
            val array = ConfigurationJson.array(value)
            if (array.length() > limit) throw ConfigurationProblem(R.string.list_limit, label(), limit)
            for (index in 0 until array.length()) {
                val entry = array.optJSONObject(index) ?: throw ConfigurationProblem(R.string.list_invalid_entry, label(), index + 1)
                val location = "$path$key[$index]."
                if (entry.has("token")) throw ConfigurationProblem(R.string.list_token, label(), index + 1)
                if (labelled && (entry.isNull("label") || entry.optString("label").isBlank())) {
                    throw ConfigurationProblem(R.string.list_missing_label, label(), index + 1)
                }
                val allowed = if (key == "entries") {
                    ConfigurationJson.checkTargets(entry)
                    if (path.isNotEmpty() || entry.has("entries") || entry.has(CardCommand.FIELD)) {
                        throw ConfigurationProblem(R.string.list_nested_command, index + 1)
                    }
                    val fields = parseConfiguration(entry)
                    val kind = fields.normalizedKind()
                    if (kind.dynamic()) continue
                    BuilderRules(kind, fields, nativePresentationEnabled).fields.keys + "kind" +
                        (if (kind == CardKind.BRIEF.wire) setOf("tap") else emptySet())
                } else members.getValue(key)
                (entry.keys().asSequence().toList() - allowed).forEach {
                    unknown += location + it
                    entry.remove(it)
                }
                if (key == "entries" || key == "exp_pages") {
                    val child = parseConfiguration(entry).toMutableMap()
                    cleanLists(child, unknown, location, runtime, nativePresentationEnabled)
                    array.put(index, ConfigurationJson.encode(child, entry))
                }
            }
            configuration[key] = array.toString()
        }
    }
}
