package pl.nes0x.taskerislandintegration.builder

import pl.nes0x.taskerislandintegration.design.HostFilterChip
import pl.nes0x.taskerislandintegration.design.HostActionTarget
import pl.nes0x.taskerislandintegration.design.HostTranslatableText
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import pl.nes0x.taskerislandintegration.design.hostStringResource as stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import pl.nes0x.taskerislandintegration.design.PluginGlyph
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.ui.R
import pl.nes0x.islandkit.cards.ui.preview.IslandPreviewRenderer
import pl.nes0x.taskerislandintegration.design.FieldTitle
import pl.nes0x.taskerislandintegration.design.ExpandablePanel
import pl.nes0x.taskerislandintegration.design.HelpButton
import pl.nes0x.taskerislandintegration.design.IslandInputShape
import pl.nes0x.taskerislandintegration.design.appExpansionMotion
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.dynamic
import pl.nes0x.islandkit.cards.configuration.fieldValueOrAlias
import pl.nes0x.islandkit.cards.configuration.normalizedChoice
import pl.nes0x.islandkit.cards.configuration.validation.ACTION_HELP
import pl.nes0x.islandkit.cards.configuration.validation.BuilderField
import pl.nes0x.islandkit.cards.configuration.validation.BuilderFieldType
import pl.nes0x.islandkit.cards.configuration.validation.BuilderRules
/** Hosts can highlight a single top-level control without putting presentation state in the draft. */
val LocalBuilderFieldModifier = compositionLocalOf<(String) -> Modifier> { { Modifier } }

@Composable
internal fun FieldEditor(
    field: BuilderField,
    builderState: BuilderState,
    rules: BuilderRules,
    previewRenderer: IslandPreviewRenderer,
    quick: Boolean = false,
    showFieldIcon: Boolean = true,
) {
    if (field.key == "token") return
    val modifier = LocalBuilderFieldModifier.current(field.key)
    CompositionLocalProvider(pl.nes0x.taskerislandintegration.design.LocalHostFieldKey provides field.key) {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FieldContent(field, builderState, rules, previewRenderer, quick, showFieldIcon)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FieldContent(
    field: BuilderField,
    builderState: BuilderState,
    rules: BuilderRules,
    previewRenderer: IslandPreviewRenderer,
    quick: Boolean = false,
    showFieldIcon: Boolean = true,
) {
    val context = LocalContext.current
    val fieldValue = builderState.values.fieldValueOrAlias(builderState.mode, field.key)
    val label = stringResource(field.label)
    val leading: (@Composable () -> Unit)? = if (showFieldIcon) ({ FormFieldIcon(field) }) else null
    val helpRes = field.help.takeIf { it != 0 }
    val help = if (helpRes != null) stringResource(helpRes) else ""
    val characterLimitError = rules.characterLimit(field.key)
        ?.takeIf { fieldValue.length > it && !fieldValue.dynamic() }
        ?.let { context.getString(R.string.inline_field_too_long, it) }
    val presentationBlocks = LocalBuilderPresentationBlocks.current
    val block = when {
        field.key.isLinePresentationField() -> presentationBlocks.line
        field.key == "long_press" -> presentationBlocks.longPress
        field.key == pl.nes0x.islandkit.cards.configuration.CardHaptics.LINE && LocalBuilderHapticBlock.current == null -> presentationBlocks.line
        else -> null
    }
    if (block != null) {
        BlockedBuilderDependencyRow(label, block, modifier = Modifier.testTag("builder_dependency_${field.key}"), labelRes = field.label, fieldKey = field.key)
        return
    }
    if (field.key in pl.nes0x.islandkit.cards.configuration.NativeImageSize.keys) {
        NativeImageSizeField(field, fieldValue, rules, showFieldIcon) { builderState.setField(field.key, it) }
        return
    }
    if (field.key in pl.nes0x.islandkit.cards.configuration.NativePlacementChoices.keys) {
        NativePlacementField(field, fieldValue, rules, showFieldIcon) { builderState.setField(field.key, it) }
        return
    }
    if (field.key in symbolFields) {
        val imageKey = symbolFields[field.key]
        SymbolField(label, help, fieldValue, imageKey?.let { builderState.values[it].orEmpty() }, labelRes = field.label, helpRes = helpRes, fieldKey = field.key) { emoji, image ->
            builderState.setField(field.key, emoji)
            imageKey?.let { builderState.setField(it, image) }
        }
        return
    }
    if (field.key == "exp_image_b64") {
        SymbolField(label, help, "", fieldValue, imageOnly = true, labelRes = field.label, helpRes = helpRes, fieldKey = field.key) { _, image ->
            builderState.setVisibleField(field.key, image)
        }
        return
    }
    if (field.key in setOf("entries", "compact_cells", "exp_pages")) {
        FieldTitle(label, help, labelRes = field.label, helpRes = helpRes, fieldKey = field.key, leadingIcon = leading)
        ObjectListEditor(field.key, fieldValue, hapticsEnabled = builderState.hapticsEnabled, inheritedButtonVibration = builderState.values["haptic_button"].orEmpty(), nativePresentationEnabled = builderState.nativePresentationEnabled, legacyHostExtensionsEnabled = builderState.legacyHostExtensionsEnabled) { builderState.setField(field.key, it) }
        ListTextEditor(field.key, fieldValue) { builderState.setField(field.key, it) }
        return
    }
    if ((field.type == BuilderFieldType.BUTTONS && builderState.buttons.isEmpty()) ||
        (field.type == BuilderFieldType.ROWS && builderState.rows.isEmpty())) {
        ListTextEditor(field.key, fieldValue, stringResource(R.string.list_variable, label)) {
            builderState.setField(field.key, it)
        }
    }
    when (field.type) {
        BuilderFieldType.TEXT, BuilderFieldType.MULTI, BuilderFieldType.INT, BuilderFieldType.DECIMAL, BuilderFieldType.COLOR -> {
            // Keep selection and the clipboard menu on non-empty user text. Empty fields can
            // use the entire control as the translation and navigation target.
            val empty = fieldValue.isEmpty()
            HostActionTarget(field.label, field.key, descriptionRes = helpRes) { target ->
                OutlinedTextField(
                    value = fieldValue,
                    onValueChange = { builderState.setVisibleField(field.key, it) },
                    label = { Text(label, if (empty) Modifier else target) },
                    leadingIcon = if (empty || leading == null) leading else ({
                        Box(target) { leading() }
                    }),
                    isError = characterLimitError != null,
                    supportingText = variableSupport(field.key, fieldValue),
                    singleLine = field.type != BuilderFieldType.MULTI,
                    minLines = if (field.type == BuilderFieldType.MULTI) 2 else 1,
                    trailingIcon = if (help.isNotEmpty() || field.type == BuilderFieldType.COLOR) {
                        {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (field.type == BuilderFieldType.COLOR) {
                                    FormColorButton(field.label, fieldValue, backgroundField = field.key == "exp_bg") {
                                        builderState.setField(field.key, it)
                                    }
                                }
                                HelpButton(label, help, titleRes = field.label, detailRes = helpRes, fieldKey = field.key)
                            }
                        }
                    } else null,
                    modifier = Modifier.fillMaxWidth().then(if (empty) target else Modifier),
                    shape = IslandInputShape,
                )
            }
        }
        BuilderFieldType.BOOL -> BooleanField(field, fieldValue, rules, showFieldIcon) { builderState.setField(field.key, it) }
        BuilderFieldType.CHOICE -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val action = builderState.values[CardCommand.FIELD]?.normalizedChoice()
            val options = when {
                field.key == CardCommand.FIELD -> field.options
                field.key == "kind" && CardCommand.fromWire(action.orEmpty()) in
                    setOf(CardCommand.COLLAPSE, CardCommand.DISMISS, CardCommand.KEEP_ALIVE) ->
                    listOf("", CardKind.ITEM.wire, CardKind.BRIEF.wire)
                else -> listOf("") + field.options
            }
            ChipsField(field, fieldValue, options, {
                if (field.key == "kind" && it.isEmpty()) {
                    if (action == "clear") R.string.plugin_all else R.string.default_pill
                } else choiceLabelResource(field, it)
            }, showFieldIcon = showFieldIcon) { selection ->
                builderState.setField(field.key, selection)
            }
            if (field.key == "shape") {
                val configuration = rules.payload()
                if (fieldValue.isNotBlank() && !fieldValue.dynamic() && fieldValue != "%") {
                    HostTranslatableText(R.string.brief_shape_preview, style = MaterialTheme.typography.labelSmall)
                    Box(Modifier.testTag("builder_shape_preview")) { previewRenderer.BriefCard(configuration) }
                }
            }
            if (field.key == CardCommand.FIELD) commandDescription(fieldValue)?.let {
                HostTranslatableText(it, style = MaterialTheme.typography.bodySmall)
            }
        }
        BuilderFieldType.GESTURE -> NativeGestureSection(builderState.nativePresentationEnabled) {
            FieldTitle(label, help, labelRes = field.label, helpRes = helpRes, fieldKey = field.key, leadingIcon = leading)
            if (field.key == "brief_tap") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("default" to R.string.inline_show_page_e4d3a604, "callback" to R.string.inline_send_and_show_7e8613c6, "callback+collapse" to R.string.inline_send_and_collapse_b69d0e0d).forEach { (actions, actionRes) ->
                        HostFilterChip(actionRes, selected = fieldValue.ifBlank { "default" } == actions, onClick = { builderState.setField(field.key, actions) })
                    }
                }
            }
            if (quick && field.key == "brief_tap") {
                val custom = fieldValue.isNotBlank() && fieldValue !in listOf("default", "callback", "callback+collapse")
                ExpandablePanel(
                    stringResource(R.string.inline_advanced_card_tap_actions_3978858d),
                    initiallyExpanded = custom,
                    labelRes = R.string.inline_advanced_card_tap_actions_3978858d,
                    icon = PluginGlyph.ACTION.wire,
                    nested = true,
                    showDivider = false,
                ) {
                    ActionEditor(fieldValue, rules.actions(field.key).filterNot { it == "peek" && presentationBlocks.line != null }) { builderState.setField(field.key, it) }
                }
            } else ActionEditor(fieldValue, rules.actions(field.key).filterNot { it == "peek" && presentationBlocks.line != null }) { builderState.setField(field.key, it) }
        }
        BuilderFieldType.BUTTONS -> if (!fieldValue.dynamic()) ButtonsEditor(builderState, rules)
        BuilderFieldType.ROWS -> if (!fieldValue.dynamic()) RowsEditor(builderState)
        BuilderFieldType.HAPTIC -> HapticField(label, help, fieldValue, testKey = field.key, labelRes = field.label, helpRes = helpRes) { builderState.setField(field.key, it) }
    }
}

/** A discrete gesture block in the native Builder; other hosts retain their layout. */
@Composable
internal fun NativeGestureSection(nativeHost: Boolean, content: @Composable ColumnScope.() -> Unit) {
    if (nativeHost) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = content,
            )
        }
    } else Column(verticalArrangement = Arrangement.spacedBy(4.dp), content = content)
}

fun commandDescription(action: String): Int? = when (action) {
    "remove" -> R.string.inline_removes_the_specified_key_fr_ecf1a0b6
    "clear" -> R.string.inline_clears_the_selected_type_lea_16e29374
    "republish" -> R.string.inline_republishes_saved_entries_an_bc97789e
    "batch" -> R.string.inline_saves_and_publishes_the_conf_739999be
    "open_app" -> R.string.inline_opens_tasker_island_integrat_75b91046
    "expand" -> R.string.command_expand
    else -> ACTION_HELP[action]
}
