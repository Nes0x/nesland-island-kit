package pl.nes0x.taskerislandintegration.builder

import android.content.Context
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.ui.R
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.Gestures
import pl.nes0x.islandkit.cards.configuration.booleanValue
import pl.nes0x.islandkit.cards.configuration.briefTap
import pl.nes0x.islandkit.cards.configuration.hasBriefPage
import pl.nes0x.islandkit.cards.configuration.hasExpanded
import pl.nes0x.islandkit.cards.configuration.integerOrNull
import pl.nes0x.islandkit.cards.configuration.isDisabled
import pl.nes0x.islandkit.cards.configuration.stringValue
import pl.nes0x.islandkit.cards.configuration.validation.BuilderRules

fun BuilderState.events(context: Context, allowOpen: Boolean, rules: BuilderRules = rules()): List<String> {
    if (mode == CardCommand.MODE) return emptyList()
    val variablePrefix = if (nativePresentationEnabled) "%nesland_" else "%"
    if (mode == CardKind.OPTION.wire) return buildList {
        add(context.getString(R.string.inline_option_id_option_key_value_t_2d0d3de5))
        if ("callback" in Gestures.tokens(rules.payload().stringValue("on_expire"), allowOpen)) add("expire")
    }
    val payload = rules.payload()
    val expandable = payload.hasExpanded()
    fun callback(actions: String) = "callback" in Gestures.tokens(actions, allowOpen)
    fun fires(field: String, default: String = "") = callback(payload[field] ?: default)
    val callbackEvents = mutableListOf<String>()
    if (mode == CardKind.ITEM.wire) {
        if (!payload.isDisabled("compact_visible") && fires("tap", if (expandable) "default" else "callback")) callbackEvents += "tap"
        if (fires("long_press", "callback")) callbackEvents += context.getString(R.string.inline_long_unavailable_if_essentia_003c8b1c)
        if (fires("on_open", "callback")) callbackEvents += "open"
    }
    if (mode == CardKind.BRIEF.wire && payload.hasBriefPage() && callback(payload.briefTap())) callbackEvents += context.getString(R.string.inline_tap_when_the_card_page_opens_cb44317a)
    if (mode == CardKind.BRIEF.wire && callback(payload.stringValue("card_tap"))) callbackEvents += "card_tap"
    val hasSurface = when (mode) {
        CardKind.BRIEF.wire -> payload.hasBriefPage()
        CardKind.ITEM.wire -> expandable
        else -> true
    }
    if (hasSurface) {
        if (fires("expanded_tap", "callback")) callbackEvents += "expanded_tap"
        if (payload.containsKey("exp_input") && fires("input_action", "callback")) callbackEvents += context.getString(R.string.inline_input_value_entered_text_653cec3f)
        buttons.filter { it.label.isNotBlank() && callback(it.actions) }.forEach {
            callbackEvents += "button · ${it.label} · ${variablePrefix}id = ${it.identifier.ifBlank { context.getString(R.string.inline_empty_cbd61297) }}" +
                if (it.value.isNotBlank()) " · ${variablePrefix}value = ${it.value}" else ""
        }
        if (rules.pages.orEmpty().size > 1 && fires("on_page")) callbackEvents += context.getString(R.string.inline_page_value_page_number_5ecf6eb0)
        if (fires("on_shown")) callbackEvents += "shown"
        if (fires("on_hidden")) callbackEvents += "hidden"
    }
    val expandedTimeout = payload.integerOrNull("expanded_timeout_s")
    if (expandable && (expandedTimeout == null || expandedTimeout > 0) && fires("on_timeout")) callbackEvents += "timeout"
    if (mode == CardKind.ITEM.wire && payload.booleanValue("dismissible") && fires("on_dismiss")) callbackEvents += "dismiss"
    if (fires("on_expire")) callbackEvents += "expire"
    return callbackEvents
}
