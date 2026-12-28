package pl.nes0x.taskerislandintegration.builder

import pl.nes0x.taskerislandintegration.design.HostActionTarget
import pl.nes0x.taskerislandintegration.design.HostTranslatableText
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.clickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import pl.nes0x.taskerislandintegration.design.hostStringResource as stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.NativePlacementChoices
import pl.nes0x.islandkit.cards.configuration.isDisabled
import pl.nes0x.islandkit.cards.configuration.validation.BuilderField
import pl.nes0x.islandkit.cards.configuration.validation.BuilderFieldType
import pl.nes0x.islandkit.cards.configuration.validation.BuilderGroup
import pl.nes0x.islandkit.cards.configuration.validation.BuilderRules
import pl.nes0x.islandkit.cards.core.R as CoreR
import pl.nes0x.islandkit.cards.ui.R
import pl.nes0x.islandkit.cards.ui.preview.IslandPreviewRenderer
import pl.nes0x.taskerislandintegration.design.DesignIcon
import pl.nes0x.taskerislandintegration.design.HostBuilderLabel
import pl.nes0x.taskerislandintegration.design.ExpandablePanel
import pl.nes0x.taskerislandintegration.design.SectionIcon
import pl.nes0x.taskerislandintegration.design.SwitchRow

private data class OptionsSection(
    val key: String,
    val title: Int,
    val icon: String?,
    val groups: List<OptionGroupContent>,
    val hasSubgroups: Boolean,
) {
    val opensPage: Boolean get() = groups.sumOf { it.fields.size } > 1
    val isHapticOnly: Boolean get() = groups.all { content ->
        content.fields.all { it.type == BuilderFieldType.HAPTIC }
    }
}

@Composable
fun BuilderOptions(
    builderState: BuilderState,
    rules: BuilderRules,
    focused: String?,
    focusedSubgroup: Int?,
    supportsExtended: Boolean,
    extendedFields: Set<String>,
    previewRenderer: IslandPreviewRenderer,
    onFocus: (String?, Int?) -> Unit,
) {
    val switches = builderSwitches(builderState, rules)
    val sections = optionSections(builderState, rules, switches, supportsExtended, extendedFields)
    val selected = sections.firstOrNull { it.key == focused }
    val hapticBlock = LocalBuilderHapticBlock.current
    val lineBlock = LocalBuilderPresentationBlocks.current.line
    if (selected != null) {
        val subgroup = selected.groups.firstOrNull { selected.hasSubgroups && it.group.title == focusedSubgroup }
        if (subgroup == null) {
            // A host capability change may hide the nested page.
            LaunchedEffect(focusedSubgroup) { if (focusedSubgroup != null) onFocus(selected.key, null) }
        }
        TextButton(
            onClick = { onFocus(if (subgroup != null) selected.key else null, null) },
            modifier = Modifier.testTag("builder_options_back"),
        ) {
            HostTranslatableText(if (subgroup == null) R.string.builder_back_to_all_options else R.string.builder_back_to_category)
        }
        val blockedLine = lineBlock.takeIf { selected.groups.all { group -> group.fields.all { it.key.isLinePresentationField() } } }
        if (blockedLine != null) {
            BlockedBuilderDependencyRow(stringResource(selected.title), blockedLine, selected.icon,
                labelRes = selected.title, fieldKey = selected.linkDestination()?.key)
            return
        }
        val block = hapticBlock.takeIf { selected.isHapticOnly }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            HostBuilderLabel(
                labelRes = subgroup?.let { optionGroupTitle(it.group) } ?: selected.title,
                key = subgroup?.let { BuilderLinkDestination.forGroup(it.group.title) }?.key ?: selected.linkDestination()?.key,
                modifier = Modifier.weight(1f).semantics { heading() }.alpha(if (block != null) 0.38f else 1f),
                style = MaterialTheme.typography.titleLarge,
            )
            block?.warning?.invoke()
        }
        BuilderGroupSurface {
            CompositionLocalProvider(LocalBuilderHapticWarningShown provides (block != null)) {
                when {
                    subgroup != null -> OptionFields(subgroup, builderState, rules, previewRenderer)
                    selected.hasSubgroups -> OptionSubgroups(selected, builderState, rules, previewRenderer, animateExpansion = true) {
                        onFocus(selected.key, it)
                    }
                    else -> OptionFields(selected.groups.single(), builderState, rules, previewRenderer)
                }
            }
        }
        return
    }

    // A settings or host change may remove the section while the editor is open.
    LaunchedEffect(focused) { if (focused != null) onFocus(null, null) }

    if (switches.isNotEmpty()) BuilderGroupSurface {
        HostBuilderLabel(R.string.builder_visibility_section, BuilderLinkDestination.OPTIONS.key, style = MaterialTheme.typography.titleSmall)
        switches.forEach { field ->
            if (lineBlock != null && field.isLinePresentationField()) {
                // One warning owns the whole unavailable line feature.
                if (field == "line_visible") BlockedBuilderDependencyRow(
                    stringResource(rules.fields.getValue(field).label),
                    lineBlock,
                    "line",
                    Modifier.testTag("builder_line_blocked"), labelRes = rules.fields.getValue(field).label, fieldKey = field,
                )
                return@forEach
            }
            // Expansion suppresses peek in the payload, not the choice in the editor.
            if (visibleSwitch(builderState, rules, field)) {
                key(field) { FieldEditor(rules.fields.getValue(field), builderState, rules, previewRenderer, showFieldIcon = false) }
            }
        }
    }

    sections.forEach { section ->
        if (lineBlock != null && section.groups.all { group -> group.fields.all { it.key.isLinePresentationField() } }) return@forEach
        key(section.key) {
            when {
                section.isHapticOnly && hapticBlock != null -> BlockedBuilderDependencyRow(
                    stringResource(section.title), hapticBlock, section.icon,
                    Modifier.testTag("builder_haptics_blocked"), labelRes = section.title, fieldKey = section.linkDestination()?.key,
                )
                section.opensPage -> OptionsDestination(section.title, section.icon, linkKey = section.linkDestination()?.key) { onFocus(section.key, null) }
                section.hasSubgroups -> ExpandablePanel(stringResource(section.title), icon = section.icon, card = true, labelRes = section.title, linkKey = section.linkDestination()?.key) {
                    OptionSubgroups(section, builderState, rules, previewRenderer) { onFocus(section.key, it) }
                }
                else -> BuilderOptionGroup(section.groups.single(), builderState, rules, previewRenderer, nested = false)
            }
        }
    }
    if (builderState.mode == CardKind.ITEM.wire && !supportsExtended && builderState.legacyHostExtensionsEnabled) {
        ExpandablePanel(stringResource(R.string.compatibility), initiallyExpanded = builderState.portable, card = true) {
            SwitchRow(stringResource(R.string.inline_target_nes0x_fork_0b0ef689), builderState.portable) { builderState.portable = it }
            HostTranslatableText(R.string.portable_explanation)
        }
    }
}

internal fun builderSwitches(builderState: BuilderState, rules: BuilderRules): List<String> = when (builderState.mode) {
        CardKind.ITEM.wire -> listOf("expanded", "compact_visible", "line_visible", "peek", "expand")
        CardKind.BRIEF.wire -> listOf("page")
        else -> emptyList()
    } + if (builderState.nativePresentationEnabled) NativePlacementChoices.keys.filter { it in rules.fields } else emptyList()

private fun OptionsSection.linkDestination(): BuilderLinkDestination? = groups.firstOrNull()?.group?.title?.let { title ->
    builderOptionCategory(title)?.let { BuilderLinkDestination.forCategory(it) } ?: BuilderLinkDestination.forGroup(title)
}

/** Resolve against the very same visible section graph used by BuilderOptions. */
fun resolveBuilderOptionLink(builderState: BuilderState, rules: BuilderRules, destination: BuilderLinkDestination): BuilderOptionLinkFocus? {
    val sections = optionSections(builderState, rules, builderSwitches(builderState, rules), true, emptySet())
    if (destination.category != null) {
        return sections.firstOrNull { it.linkDestination() == destination }?.let { BuilderOptionLinkFocus(it.key, null) }
    }
    val section = sections.firstOrNull { section -> section.groups.any { it.group.title in destination.groups } } ?: return null
    val subgroup = section.groups.first { it.group.title in destination.groups }.group.title.takeIf { section.hasSubgroups }
    return BuilderOptionLinkFocus(section.key, subgroup)
}

private fun visibleSwitch(state: BuilderState, rules: BuilderRules, key: String): Boolean =
    rules.visibleInForm(key) || (key == "peek" && !state.values.isDisabled("line_visible"))

internal fun optionFieldDestination(state: BuilderState, rules: BuilderRules, key: String): BuilderLinkDestination? {
    val switches = builderSwitches(state, rules)
    if (key in switches) return BuilderLinkDestination.OPTIONS.takeIf { visibleSwitch(state, rules, key) }
    val group = optionSections(state, rules, switches, true, emptySet())
        .flatMap { it.groups }.firstOrNull { content -> content.fields.any { it.key == key } } ?: return null
    return BuilderLinkDestination.forGroup(group.group.title)
}

private fun optionSections(
    builderState: BuilderState,
    rules: BuilderRules,
    switches: List<String>,
    supportsExtended: Boolean,
    extendedFields: Set<String>,
): List<OptionsSection> {
    val draft = builderState.values
    val groups = rules.schema.groups.sortedBy { group ->
        group.title in setOf(CoreR.string.inline_general_4847f71b, CoreR.string.inline_updates_and_expiry_4c74f8c2, CoreR.string.builder_update_item)
    }.mapNotNull { group ->
        val category = builderOptionCategory(group.title)
        if (category == BuilderOptionCategory.PANEL && !hasPanelOptions(rules)) return@mapNotNull null
        val fields = group.fields.filter {
            it.key != "token" && it.key !in switches && it.key in rules.schema.advanced && rules.visibleInForm(it.key) &&
                (it.key != "tap" || !draft.isDisabled("compact_visible")) &&
                (it.type != BuilderFieldType.HAPTIC || builderState.hapticsEnabled) &&
                (it.key !in extendedFields || (builderState.legacyHostExtensionsEnabled && (builderState.portable || supportsExtended)))
        }
        if (fields.isEmpty()) null else OptionGroupContent(group, fields)
    }

    // Group categories in their existing list order, retaining the nested groups inside the page.
    return groups.groupBy { content ->
        builderOptionCategory(content.group.title)?.name ?: "group/${content.group.title}"
    }.map { (key, members) ->
        val group = members.first().group
        val category = builderOptionCategory(group.title)
        val (title, icon) = when (category) {
            BuilderOptionCategory.PILL -> R.string.builder_pill_options to CardKind.ITEM.wire
            BuilderOptionCategory.BRIEF -> R.string.builder_brief_options to CardKind.BRIEF.wire
            BuilderOptionCategory.PANEL -> when (builderState.mode) {
                CardKind.BRIEF.wire -> if (rules.surface) R.string.builder_brief_panel_options to CardKind.BRIEF.wire
                    else R.string.builder_brief_custom_content to CardKind.BRIEF.wire
                CardKind.ATTACH.wire -> CoreR.string.inline_attachment_below_player_aa9133c0 to CardKind.ATTACH.wire
                else -> R.string.builder_expanded_options to "peek"
            }
            null -> optionGroupTitle(group) to optionGroupIcon(group)
        }
        OptionsSection(key, title, icon, members, hasSubgroups = category != null)
    }
}

/** A dependency-blocked option gives the same explanation on row tap and on its accessible icon. */
@Composable
internal fun BlockedBuilderDependencyRow(
    title: String,
    block: BuilderDependencyBlock,
    icon: String? = null,
    modifier: Modifier = Modifier,
    labelRes: Int? = null,
    fieldKey: String? = null,
) {
    HostActionTarget(labelRes, fieldKey, modifier) { target ->
        Surface(
            modifier = Modifier.fillMaxWidth().then(target),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    Modifier.weight(1f).heightIn(min = 48.dp)
                        .clickable(role = Role.Button, onClick = block.explain)
                        .alpha(0.38f),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    icon?.let { SectionIcon(it, Modifier.size(22.dp)) }
                    Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                }
                block.warning()
            }
        }
    }
}

@Composable
private fun OptionsDestination(title: Int, icon: String?, nested: Boolean = false, linkKey: String? = null, onClick: () -> Unit) {
    HostActionTarget(title, linkKey) { target ->
        Surface(
            modifier = Modifier.fillMaxWidth().semantics { role = Role.Button },
            onClick = onClick,
            shape = MaterialTheme.shapes.large,
            color = if (nested) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).then(target).padding(horizontal = if (nested) 8.dp else 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                icon?.let { SectionIcon(it, Modifier.size(if (nested) 18.dp else 22.dp)) }
                Text(stringResource(title), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Text(
                    if (LocalLayoutDirection.current == LayoutDirection.Rtl) "‹" else "›",
                    Modifier.clearAndSetSemantics {},
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
        }
    }
}

@Composable
private fun OptionSubgroups(
    section: OptionsSection,
    builderState: BuilderState,
    rules: BuilderRules,
    previewRenderer: IslandPreviewRenderer,
    animateExpansion: Boolean = false,
    onOpen: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
        section.groups.forEach { subgroup ->
            key(subgroup.group.title) {
                if (subgroup.fields.size > 1) {
                    OptionsDestination(optionGroupTitle(subgroup.group), optionGroupIcon(subgroup.group), nested = true, linkKey = BuilderLinkDestination.forGroup(subgroup.group.title)?.key) {
                        onOpen(subgroup.group.title)
                    }
                } else {
                    BuilderOptionGroup(subgroup, builderState, rules, previewRenderer, nested = true, animateNestedExpansion = animateExpansion)
                }
            }
        }
    }
}

private data class OptionGroupContent(
    val group: BuilderGroup,
    val fields: List<BuilderField>,
)

private fun optionGroupTitle(group: BuilderGroup): Int = when (group.title) {
    CoreR.string.inline_general_4847f71b -> R.string.tasker_data
    CoreR.string.inline_pill_4b10a36b -> R.string.builder_pill_appearance
    CoreR.string.inline_attachment_below_player_aa9133c0 -> R.string.builder_player_lighting
    else -> group.title
}

private fun optionGroupIcon(group: BuilderGroup): String? = when (group.title) {
    CoreR.string.builder_update_item -> "refresh"
    CoreR.string.inline_pill_4b10a36b, CoreR.string.builder_shared_colors -> "appearance"
    CoreR.string.builder_pill_position_priority -> "shape"
    CoreR.string.inline_brief_tap_and_page_e1639034, CoreR.string.builder_panel_gestures -> "tap"
    CoreR.string.builder_brief_page, CoreR.string.builder_view_pages -> "page"
    CoreR.string.builder_view_input -> "input"
    CoreR.string.inline_buttons_b1d42693 -> "button"
    CoreR.string.builder_view_events -> "event"
    CoreR.string.inline_attachment_below_player_aa9133c0 -> "appearance"
    else -> groupIcon(group)
}

@Composable
private fun BuilderOptionGroup(
    content: OptionGroupContent,
    builderState: BuilderState,
    rules: BuilderRules,
    previewRenderer: IslandPreviewRenderer,
    nested: Boolean,
    animateNestedExpansion: Boolean = false,
) {
    val group = content.group
    key(builderState.mode, group.title) {
        ExpandablePanel(
            stringResource(optionGroupTitle(group)),
            icon = optionGroupIcon(group),
            card = !nested,
            showDivider = false,
            nested = nested,
            animateNestedExpansion = animateNestedExpansion,
            labelRes = optionGroupTitle(group),
            linkKey = BuilderLinkDestination.forGroup(group.title)?.key,
        ) {
            OptionFields(content, builderState, rules, previewRenderer)
        }
    }
}

@Composable
private fun OptionFields(
    content: OptionGroupContent,
    builderState: BuilderState,
    rules: BuilderRules,
    previewRenderer: IslandPreviewRenderer,
) {
    content.fields.forEach { field -> key(field.key) { FieldEditor(field, builderState, rules, previewRenderer, showFieldIcon = false) } }
}

