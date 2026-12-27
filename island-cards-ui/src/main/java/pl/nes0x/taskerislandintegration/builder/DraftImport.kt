package pl.nes0x.taskerislandintegration.builder

import android.content.Context
import org.json.JSONObject
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.ConfigurationJson
import pl.nes0x.islandkit.cards.configuration.ConfigurationProblem
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.SurfaceButton
import pl.nes0x.islandkit.cards.configuration.SurfaceRow
import pl.nes0x.islandkit.cards.configuration.normalizeBriefTap
import pl.nes0x.islandkit.cards.configuration.normalizedChoice
import pl.nes0x.islandkit.cards.configuration.parseConfiguration
import pl.nes0x.islandkit.cards.configuration.stringValue
import pl.nes0x.islandkit.cards.configuration.validation.BuilderRules
import pl.nes0x.islandkit.cards.configuration.validation.ListValidator
import pl.nes0x.islandkit.cards.configuration.validation.configurationMode
import pl.nes0x.islandkit.cards.configuration.validation.modeSchema
import pl.nes0x.islandkit.cards.core.R as CoreR

class UnknownDraftFields(names: List<String>) :
    ConfigurationProblem(CoreR.string.inline_unsupported_fields_1_s_83004d87, names.joinToString())

/** Parse into private data first. Only apply a complete, accepted document to the editor. */
class DraftImport(
    val mode: String,
    val original: JSONObject,
    val values: IslandConfiguration,
    val buttons: List<SurfaceButton>,
    val rows: List<SurfaceRow>,
    val unknown: List<String>,
) {
    companion object {
        fun parse(
            context: Context, text: String, acceptUnknown: Boolean = false,
            nativePresentationEnabled: Boolean = false,
        ): DraftImport {
            val jsonObject = ConfigurationJson.parse(text)
            val importedValues = parseConfiguration(jsonObject).toMutableMap()
            val newMode = configurationMode(context, importedValues)
            if (newMode == CardCommand.MODE) {
                importedValues[CardCommand.FIELD] = importedValues.stringValue(CardCommand.FIELD).normalizedChoice()
                importedValues["kind"]?.let { importedValues["kind"] = it.normalizedChoice() }
            } else importedValues.remove("kind")
            if (newMode == CardKind.BRIEF.wire) importedValues.normalizeBriefTap()
            val fields = BuilderRules(newMode, importedValues, nativePresentationEnabled).fields
            val unknown = (importedValues.keys - fields.keys).toMutableList()
            ListValidator.cleanLists(importedValues, unknown, "", runtime = false, nativePresentationEnabled)
            if (!acceptUnknown && unknown.isNotEmpty()) {
                throw UnknownDraftFields(unknown)
            }
            val values = importedValues.filterKeys { it in fields }.toMutableMap()
            val buttons = values.takeList("exp_buttons", SurfaceButton::parse)
            val rows = values.takeList("exp_rows", SurfaceRow::parse)
            jsonObject.remove("token")
            return DraftImport(newMode, jsonObject, values, buttons, rows, unknown)
        }

        // A whole-list variable and an explicit clear must stay in the raw fields.
        private fun <T> MutableMap<String, String>.takeList(key: String, parse: (String) -> List<T>): List<T> {
            val value = get(key) ?: return emptyList()
            if (ConfigurationJson.isVariable(value)) return emptyList()
            return parse(value).also { if (it.isNotEmpty()) remove(key) }
        }
    }

    fun validate(context: Context) = validate(context, nativePresentationEnabled = false)

    fun validate(context: Context, nativePresentationEnabled: Boolean) {
        val errors = BuilderRules(mode, draftFields(values, buttons, rows), nativePresentationEnabled).errors(context)
        require(errors.isEmpty()) { errors.joinToString() }
    }
}

internal fun draftFields(
    values: IslandConfiguration, buttons: List<SurfaceButton>, rows: List<SurfaceRow>,
): IslandConfiguration = buildMap {
    putAll(values)
    if (buttons.isNotEmpty()) put("exp_buttons", SurfaceButton.encode(buttons))
    if (rows.isNotEmpty()) put("exp_rows", ConfigurationJson.rows(rows))
}
