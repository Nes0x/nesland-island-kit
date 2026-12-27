package pl.nes0x.islandkit.cards.configuration.validation

import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.CardKinds
import pl.nes0x.islandkit.cards.configuration.BriefTapPolicy

import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.ConfigurationJson
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.booleanValue
import pl.nes0x.islandkit.cards.configuration.canBeEnabled
import pl.nes0x.islandkit.cards.configuration.cardContentFields
import pl.nes0x.islandkit.cards.configuration.dynamic
import pl.nes0x.islandkit.cards.configuration.hasValue
import pl.nes0x.islandkit.cards.configuration.integerOrNull
import pl.nes0x.islandkit.cards.configuration.isDisabled
import pl.nes0x.islandkit.cards.configuration.stringValue
import pl.nes0x.islandkit.cards.configuration.surfaceField

/** A command carries arguments. A content edit carries settings and conditional surface fields. */
fun interface FieldPolicy {
    fun active(key: String): Boolean
}

class CommandFields(action: String) : FieldPolicy {
    private val pending = action.dynamic()
    private val command = CardCommand.fromWire(action)

    override fun active(key: String): Boolean {
        // Keep the supplied arguments until Tasker resolves a variable command.
        if (pending) return true
        return when (key) {
            CardCommand.FIELD, "token" -> true
            "kind" -> command?.acceptsKind == true
            "key" -> command?.acceptsKey != false
            "entries" -> command == CardCommand.BATCH
            "peek_ms" -> command == CardCommand.PEEK
            else -> false
        }
    }
}

class EntryFields(private val rules: BuilderRules, private val raw: IslandConfiguration) : FieldPolicy {
    private val mode = rules.mode
    private val patch = rules.partialUpdate
    private val surface = rules.surface
    private val cardSurface = rules.cardSurface
    private val keepBriefTap = rules.briefTapPolicy == BriefTapPolicy.KEEP_WITHOUT_PAGE
    private val line = rules.line
    private val icon = rules.icon
    private val standard = rules.standard
    private val hasButtons get() = rules.hasButtons
    private val pages get() = rules.pages
    private val trailing = raw.hasValue("trailing_text") || raw.hasValue("trailing_icon_b64") || raw.hasValue("trailing_emoji")
    private fun inherited(key: String) = patch && key !in raw
    private val unknownPages = inherited("exp_pages") || ConfigurationJson.isVariable(raw.stringValue("exp_pages"))
    private val hasPageProgress get() = unknownPages || pages.orEmpty().any { "exp_progress" in it }
    private val second = !icon || !raw.hasValue("text") ||
        listOf("emoji", "icon_b64", "text").any { raw.stringValue(it).dynamic() }

    override fun active(key: String): Boolean {
        if (key == "brief_tap" && keepBriefTap) return true
        if (surfaceField(key) && !surface && !(cardSurface && key in cardContentFields)) return false
        if (key.startsWith("line_") && key != "line_visible" && !line) return false
        return when (key) {
            "text" -> if (rules.kind == CardKind.ITEM) standard else !raw.hasValue("title") || patch || raw.stringValue("title").dynamic()
            "exp_height" -> rules.kind != CardKind.BRIEF || !raw.hasValue("page_height")
            "priority" -> !raw.hasValue("priority_override") || patch
            "tone" -> rules.kind == CardKind.ITEM || icon || trailing || patch
            "icon_b64" -> rules.kind != CardKind.ITEM || standard
            "emoji" -> (rules.kind != CardKind.ITEM || standard) && (!raw.hasValue("icon_b64") || raw.stringValue("icon_b64").dynamic())
            "text2" -> standard && second
            "text_tone" -> standard && (raw.hasValue("text") || raw.hasValue("text2") || patch)
            "solo_only" -> standard && (raw.hasValue("text") || patch)
            "text2_tone", "text2_solo_only" -> standard && second && (raw.hasValue("text2") || patch)
            "icon_tone", "icon_solo_only" -> standard && (icon || patch)
            "compact_cells" -> !raw.isDisabled("compact_visible")
            "line_emoji" -> !raw.hasValue("line_icon_b64") || raw.stringValue("line_icon_b64").dynamic()
            "trailing_emoji" -> !raw.hasValue("trailing_icon_b64") || raw.stringValue("trailing_icon_b64").dynamic()
            "trailing_tone" -> trailing || patch
            "peek" -> line && !(surface && raw.booleanValue("expand"))
            "peek_ms" -> active("peek") && raw.canBeEnabled("peek")
            "on_dismiss" -> raw.canBeEnabled("dismissible") || inherited("dismissible")
            "on_timeout" -> raw.integerOrNull("expanded_timeout_s") != 0
            "on_expire" -> raw.stringValue("expire_s").dynamic() || (raw.stringValue("expire_s").trim().toLongOrNull() ?: 0) > 0 || inherited("expire_s")
            "on_page" -> unknownPages || pages.orEmpty().size > 1
            "input_action", "input_clear", "exp_input_button" -> "exp_input" in raw || patch
            "exp_button_columns" -> inherited("exp_buttons") || hasButtons
            "haptic_line" -> line || patch
            "haptic_long" -> mode in CardKinds.views
            "haptic_card" -> rules.kind == CardKind.BRIEF
            "haptic_background" -> surface || cardSurface || patch
            "haptic_button" -> inherited("exp_buttons") || hasButtons
            "haptic_switch" -> rules.kind == CardKind.OPTION
            "exp_progress_label" -> raw.hasValue("exp_progress") || inherited("exp_progress") || (surface && hasPageProgress)
            "beat_offset_ms" -> raw.hasValue("beat_ms") || inherited("beat_ms")
            "accent" -> rules.kind == CardKind.ITEM || surface || cardSurface
            else -> true
        }
    }
}
