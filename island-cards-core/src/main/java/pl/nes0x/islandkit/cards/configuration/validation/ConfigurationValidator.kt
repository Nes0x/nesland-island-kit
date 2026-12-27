package pl.nes0x.islandkit.cards.configuration.validation

import android.content.Context
import pl.nes0x.islandkit.cards.configuration.CardActionKind
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.ATTACHMENT_HEIGHT_DP
import pl.nes0x.islandkit.cards.configuration.BEAT_MS
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.CardHaptics
import pl.nes0x.islandkit.cards.configuration.ConfigurationJson
import pl.nes0x.islandkit.cards.configuration.Gestures
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.MAX_REQUEST_CHARS
import pl.nes0x.islandkit.cards.configuration.MAX_EXPANDED_TIMEOUT_SECONDS
import pl.nes0x.islandkit.cards.configuration.ITEM_KEY_LIMIT
import pl.nes0x.islandkit.cards.configuration.NativePlacementChoices
import pl.nes0x.islandkit.cards.configuration.PANEL_HEIGHT_DP
import pl.nes0x.islandkit.cards.configuration.booleanValue
import pl.nes0x.islandkit.cards.configuration.configurationMessage
import pl.nes0x.islandkit.cards.configuration.dynamic
import pl.nes0x.islandkit.cards.configuration.flagValue
import pl.nes0x.islandkit.cards.configuration.normalizedKind
import pl.nes0x.islandkit.cards.configuration.parseColorValue
import pl.nes0x.islandkit.cards.configuration.stringValue
import pl.nes0x.islandkit.cards.configuration.targetKey
import pl.nes0x.islandkit.cards.core.R

/** Keep the field identity separate from the translated message used in the editor and Tasker. */
data class ValidationIssue(val message: String, val field: String? = null)

/** Validation runs again after Tasker substitutes variables, including nested array fields. */
class ConfigurationValidator(
    private val rules: BuilderRules,
    private val context: Context,
    private val runtime: Boolean,
) {
    private val configuration = rules.payload()
    private val mode = rules.mode

    private fun validActions(value: String, cardTap: Boolean = false): Boolean =
        Gestures.tokens(value, allowOpen = true).all { token ->
            when {
                token.dynamic() -> !runtime
                token == "default" -> !cardTap
                token.startsWith(CardActionKind.EXPAND_TARGET.token) -> token.substringAfter(':').let { it.isNotBlank() && it.length <= ITEM_KEY_LIMIT }
                // Legacy alias kept valid for saved profiles; the picker offers "collapse" once.
                token == "dismiss" -> true
                else -> token in ACTION_HELP
            }
        }

    private fun validInteger(key: String, value: String): Boolean {
        if (key == "expire_s") return value.trim().toLongOrNull()?.let { it >= 0 } == true
        val number = value.trim().toIntOrNull() ?: return false
        return when (key) {
            "expanded_timeout_s" -> number in 0..MAX_EXPANDED_TIMEOUT_SECONDS
            "exp_progress" -> number in 0..100
            "peek_ms" -> number == 0 || number.toLong() in CardCommand.peekRangeMs
            "page_height", "exp_height" -> if (mode == CardKind.ATTACH.wire) number in ATTACHMENT_HEIGHT_DP else number in PANEL_HEIGHT_DP
            else -> true
        }
    }

    fun errors(): List<String> = issues().map { it.message }

    fun issues(): List<ValidationIssue> = buildList {
        fun report(message: String) { add(ValidationIssue(message)) }
        val action = CardCommand.fromWire(configuration.stringValue(CardCommand.FIELD))
        fun invalid(fieldName: String) {
            val label = rules.fields[fieldName]?.let { context.getString(it.label) } ?: fieldName
            add(ValidationIssue(context.getString(R.string.inline_check_field_1_s_7c59a4e9, label), fieldName))
        }
        if (mode == CardCommand.MODE && action == CardCommand.SET) invalid(CardCommand.FIELD)
        if (action == CardCommand.BATCH && configuration.stringValue("entries").isBlank()) invalid("entries")
        if ((action == CardCommand.COLLAPSE || action == CardCommand.DISMISS || action == CardCommand.KEEP_ALIVE) && configuration.normalizedKind() in setOf(CardKind.OPTION.wire, CardKind.ATTACH.wire)) {
            invalid("kind")
        }
        rules.overlongFields(runtime).forEach(::invalid)
        if (mode != CardCommand.MODE && (runtime || !configuration.stringValue("key").dynamic())) {
            runCatching { validateKey(context, mode, targetKey(configuration)) }.onFailure { report(it.message.orEmpty()) }
        }
        for ((name, value) in configuration) {
            val field = rules.fields[name] ?: continue
            if (skip(field, value)) continue
            if (field.type == BuilderFieldType.BUTTONS && !ConfigurationJson.isVariable(value)) {
                rules.buttons.forEachIndexed { index, button ->
                    if (!validActions(button.actions)) report(context.getString(R.string.invalid_button_action, index + 1))
                    if (button.haptic.isNotBlank() && (runtime || !button.haptic.dynamic()) && !CardHaptics.isValid(button.haptic)) {
                        invalid("exp_buttons")
                    }
                }
            } else if (!valid(field, value)) invalid(name)
        }
        if (configuration.keys.any { it in ConfigurationJson.lists }) {
            val unknown = mutableListOf<String>()
            runCatching { ListValidator.cleanLists(configuration.toMutableMap(), unknown, "", runtime, rules.nativePresentationEnabled) }
                .onFailure { report(it.configurationMessage(context, R.string.inline_check_lists_1d93df50)) }
            if (unknown.isNotEmpty()) report(context.getString(R.string.inline_unsupported_fields_8f387403) + " · " + unknown.joinToString())
        }
        if (ConfigurationJson.raw(configuration).length > MAX_REQUEST_CHARS) report(context.getString(R.string.inline_payload_too_large_for_ipc_561879e4))
    }

    private fun skip(field: BuilderField, value: String): Boolean {
        if (field.key == "kind" && configuration[CardCommand.FIELD] == CardCommand.CLEAR.wire && value.isBlank()) return true
        return value.isEmpty() && (configuration.booleanValue("merge") || field.type != BuilderFieldType.CHOICE)
    }

    private fun valid(field: BuilderField, value: String): Boolean {
        val key = field.key
        if (key == "key" && runtime && value.dynamic()) return false
        if (key in ConfigurationJson.lists) {
            if (ConfigurationJson.isVariable(value)) return !runtime
            return when (key) {
                "compact_cells" -> rules.cells?.all(::validCell) == true
                "exp_pages" -> rules.pages?.all(::validPage) == true
                "entries" -> rules.batch.isValid(context, runtime)
                else -> true // ListValidator checks row labels and list sizes.
            }
        }
        if (field.type == BuilderFieldType.GESTURE) return validActions(value, cardTap = key == "card_tap")
        if (value.dynamic()) return !runtime || field.type == BuilderFieldType.TEXT || field.type == BuilderFieldType.MULTI
        return when (field.type) {
            BuilderFieldType.INT -> validInteger(key, value)
            BuilderFieldType.DECIMAL -> value.toFloatOrNull()?.let { it.isFinite() && (key != "beat_ms" || it in BEAT_MS) } == true
            BuilderFieldType.BOOL -> value.flagValue() != null
            BuilderFieldType.CHOICE -> if (key in NativePlacementChoices.keys) NativePlacementChoices.normalize(value) != null else value.lowercase() in field.options
            BuilderFieldType.COLOR -> (key == "exp_bg" && value.equals("host", true)) || parseColorValue(value) != null
            BuilderFieldType.HAPTIC -> CardHaptics.isValid(value)
            else -> true
        }
    }

    private fun validCell(cell: IslandConfiguration): Boolean {
        val tone = cell.stringValue("tone")
        val solo = cell.stringValue("solo_only")
        return (!runtime || !cell.stringValue("key").dynamic()) &&
            (tone.isBlank() || tone.lowercase() in TONES || (!runtime && tone.dynamic())) &&
            (solo.isBlank() || solo.flagValue() != null || (!runtime && solo.dynamic()))
    }

    private fun validPage(page: IslandConfiguration): Boolean {
        val progress = page["exp_progress"] ?: return true
        return progress.isEmpty() || (!runtime && progress.dynamic()) || validInteger("exp_progress", progress)
    }
}
