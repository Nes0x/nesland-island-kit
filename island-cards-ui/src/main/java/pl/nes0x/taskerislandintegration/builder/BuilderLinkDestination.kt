package pl.nes0x.taskerislandintegration.builder

import pl.nes0x.islandkit.cards.configuration.validation.BuilderRules
import pl.nes0x.islandkit.cards.configuration.validation.MODES
import pl.nes0x.islandkit.cards.configuration.validation.modeSchema
import pl.nes0x.islandkit.cards.core.R as CoreR
import pl.nes0x.islandkit.cards.ui.R

/** Public routes contain only stable section identifiers, never a draft, resource number or action. */
enum class BuilderLinkDestination(val key: String, val label: Int, val step: Int = 1, val category: BuilderOptionCategory? = null, val groups: Set<Int> = emptySet()) {
    CONTENT("creator-content", R.string.builder_step_content, 0),
    OPTIONS("creator-options", R.string.builder_step_options),
    EXPORT("creator-export", R.string.builder_step_export, 2),
    PILL("creator-pill", R.string.builder_pill_options, category = BuilderOptionCategory.PILL),
    BRIEF("creator-brief", R.string.builder_brief_options, category = BuilderOptionCategory.BRIEF),
    PANEL("creator-panel", R.string.builder_expanded_options, category = BuilderOptionCategory.PANEL),
    DATA("creator-data", R.string.tasker_data, groups = setOf(CoreR.string.inline_general_4847f71b)),
    UPDATE("creator-update", CoreR.string.builder_update_item, groups = setOf(CoreR.string.builder_update_item)),
    EXPIRY("creator-expiry", CoreR.string.inline_updates_and_expiry_4c74f8c2, groups = setOf(CoreR.string.inline_updates_and_expiry_4c74f8c2)),
    PILL_APPEARANCE("creator-pill-appearance", R.string.builder_pill_appearance, groups = setOf(CoreR.string.inline_pill_4b10a36b)),
    PILL_POSITION("creator-pill-position", CoreR.string.builder_pill_position_priority, groups = setOf(CoreR.string.builder_pill_position_priority)),
    PILL_LAYOUT("creator-pill-layout", CoreR.string.inline_custom_pill_layout_417b4a21, groups = setOf(CoreR.string.inline_custom_pill_layout_417b4a21)),
    LINE("creator-line", CoreR.string.inline_line_and_actions_after_sendi_9e9c5b1f, groups = setOf(CoreR.string.inline_line_and_actions_after_sendi_9e9c5b1f)),
    COLORS("creator-colors", CoreR.string.builder_shared_colors, groups = setOf(CoreR.string.builder_shared_colors)),
    BRIEF_CARD("creator-brief-card", CoreR.string.inline_brief_card_ad60bbee, groups = setOf(CoreR.string.inline_brief_card_ad60bbee)),
    BRIEF_APPEARANCE("creator-brief-appearance", CoreR.string.inline_brief_row_appearance_97c7870d, groups = setOf(CoreR.string.inline_brief_row_appearance_97c7870d)),
    BRIEF_TAP("creator-brief-tap", CoreR.string.inline_brief_tap_and_page_e1639034, groups = setOf(CoreR.string.inline_brief_tap_and_page_e1639034)),
    BRIEF_PAGE("creator-brief-page", CoreR.string.builder_brief_page, groups = setOf(CoreR.string.builder_brief_page)),
    ATTACHMENT("creator-attachment", R.string.builder_player_lighting, groups = setOf(CoreR.string.inline_attachment_below_player_aa9133c0)),
    SWITCH("creator-switch", CoreR.string.inline_option_16dc3084, groups = setOf(CoreR.string.inline_option_16dc3084)),
    ITEM_VIEW("creator-item-view", CoreR.string.inline_item_view_b3582fa1, groups = setOf(CoreR.string.inline_item_view_b3582fa1)),
    EXPANSION("creator-expansion", CoreR.string.inline_expansion_timer_23431f0c, groups = setOf(CoreR.string.inline_expansion_timer_23431f0c)),
    VIEW_CONTENT("creator-view-content", CoreR.string.inline_view_content_13abc8d5, groups = setOf(CoreR.string.inline_view_content_13abc8d5)),
    VIEW_PAGES("creator-view-pages", CoreR.string.builder_view_pages, groups = setOf(CoreR.string.builder_view_pages)),
    VIEW_INPUT("creator-view-input", CoreR.string.builder_view_input, groups = setOf(CoreR.string.builder_view_input)),
    BUTTONS("creator-buttons", CoreR.string.inline_buttons_b1d42693, groups = setOf(CoreR.string.inline_buttons_b1d42693)),
    APPEARANCE("creator-appearance", CoreR.string.inline_appearance_and_size_aecf0745, groups = setOf(CoreR.string.inline_appearance_and_size_aecf0745)),
    GESTURES("creator-gestures", CoreR.string.inline_gestures_fb680a14, groups = setOf(CoreR.string.inline_gestures_fb680a14)),
    PANEL_GESTURES("creator-panel-gestures", CoreR.string.builder_panel_gestures, groups = setOf(CoreR.string.builder_panel_gestures)),
    VIEW_EVENTS("creator-view-events", CoreR.string.builder_view_events, groups = setOf(CoreR.string.builder_view_events)),
    HAPTICS("creator-haptics", CoreR.string.builder_haptics_item, groups = setOf(CoreR.string.builder_haptics_item, CoreR.string.builder_haptics_brief, CoreR.string.builder_haptics_attach, CoreR.string.builder_haptics_option));

    companion object {
        fun parse(key: String?): BuilderLinkDestination? = entries.firstOrNull { it.key == key }
        fun forStep(step: Int): BuilderLinkDestination = when (step) { 0 -> CONTENT; 2 -> EXPORT; else -> OPTIONS }
        fun forGroup(title: Int): BuilderLinkDestination? = entries.firstOrNull { title in it.groups }
        fun forCategory(category: BuilderOptionCategory): BuilderLinkDestination = entries.first { it.category == category }
        fun forField(builderState: BuilderState, rules: BuilderRules, key: String): BuilderLinkDestination? {
            if (key == "token" || key !in rules.fields) return null
            if (rules.schema.basic.any { it.key == key }) return CONTENT.takeIf { rules.visibleInForm(key) }
            return optionFieldDestination(builderState, rules, key)
        }
    }
}

/** Only public form keys are addressable. The current draft determines their actual page. */
class BuilderLink private constructor(
    val key: String,
    val label: Int,
    val section: BuilderLinkDestination? = null,
    val field: String? = null,
) {
    fun resolve(state: BuilderState, rules: BuilderRules): BuilderLinkDestination? =
        section ?: field?.let { BuilderLinkDestination.forField(state, rules, it) }

    companion object {
        val entries = buildList {
            BuilderLinkDestination.entries.forEach { add(BuilderLink(it.key, it.label, section = it)) }
            MODES.forEach { (mode, _) ->
                modeSchema(mode, nativePresentationEnabled = true).fields.values.forEach { field ->
                    if (field.key != "token" && isFormField(mode, field.key)) {
                        add(BuilderLink("creator-field-" + field.key, field.label, field = field.key))
                    }
                }
            }
        }.distinctBy { it.key to it.label }
        private val byKey = entries.associateBy { it.key }
        fun parse(key: String?): BuilderLink? = byKey[key]
        fun forControl(key: String?): BuilderLink? = key?.let { parse(it) ?: parse("creator-field-" + it) }
    }
}

data class BuilderOptionLinkFocus(val section: String, val subgroup: Int?)
