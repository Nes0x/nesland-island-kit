package pl.nes0x.taskerislandintegration.builder

import pl.nes0x.taskerislandintegration.design.HostFilterChip
import pl.nes0x.taskerislandintegration.design.HostTextButton
import pl.nes0x.taskerislandintegration.design.HostOutlinedButton
import pl.nes0x.taskerislandintegration.design.HostDropdownMenuItem
import pl.nes0x.taskerislandintegration.design.HostTranslatableText
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import pl.nes0x.taskerislandintegration.design.hostStringResource as stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.CardHaptics
import pl.nes0x.islandkit.cards.configuration.ConfigurationJson
import pl.nes0x.islandkit.cards.configuration.NativePlacementChoices
import pl.nes0x.islandkit.cards.configuration.SurfaceButton
import pl.nes0x.islandkit.cards.configuration.SurfaceRow
import pl.nes0x.islandkit.cards.configuration.dynamic
import pl.nes0x.islandkit.cards.configuration.flagValue
import pl.nes0x.islandkit.cards.configuration.validation.ACTION_HELP
import pl.nes0x.islandkit.cards.configuration.validation.BuilderField
import pl.nes0x.islandkit.cards.configuration.validation.BuilderRules
import pl.nes0x.islandkit.cards.configuration.validation.TONES
import pl.nes0x.islandkit.cards.core.R as CoreR
import pl.nes0x.islandkit.cards.ui.R
import pl.nes0x.taskerislandintegration.design.DesignIcon
import pl.nes0x.taskerislandintegration.design.FieldTitle
import pl.nes0x.taskerislandintegration.design.HelpButton
import pl.nes0x.taskerislandintegration.design.HostBuilderLabel
import pl.nes0x.taskerislandintegration.design.HostChoiceOption
import pl.nes0x.taskerislandintegration.design.HostChoiceRequest
import pl.nes0x.taskerislandintegration.design.HostChoiceScope
import pl.nes0x.taskerislandintegration.design.IslandInputShape
import pl.nes0x.taskerislandintegration.design.LocalHostChoicePicker
import pl.nes0x.taskerislandintegration.design.SwitchRow
import pl.nes0x.taskerislandintegration.design.SwitchRowWithStatus
import pl.nes0x.taskerislandintegration.design.commandIcon

private fun tokensOf(fieldValue: String): List<String> = fieldValue.split("+", ",").map { it.trim() }.filter { it.isNotEmpty() }

private fun tokenBase(token: String): String = token.substringBefore(':').lowercase()

private fun canonicalToken(token: String): String = when (tokenBase(token)) {
    "tasker" -> "callback"
    "none" -> "ignore"
    "dismiss" -> "collapse"
    "open" -> "open_app"
    else -> tokenBase(token)
}

private fun tokenTarget(token: String): String = if (':' in token) token.substringAfter(':') else ""

private fun removeToken(actions: String, index: Int): String {
    val tokens = tokensOf(actions).toMutableList()
    if (index !in tokens.indices) return actions
    tokens.removeAt(index)
    return tokens.joinToString("+")
}

private fun addToken(actions: String, token: String): String {
    val tokens = tokensOf(actions)
    if (tokens.any { canonicalToken(it) == canonicalToken(token) && tokenTarget(it) == tokenTarget(token) }) return actions
    return (tokens + token).joinToString("+")
}

private fun booleanOptionLabelResource(field: BuilderField, option: String, keepCurrent: Boolean = false): Int? = when {
    option == "%" -> R.string.inline_tasker_variable_69a258e5
    keepCurrent && option.isEmpty() -> R.string.keep_current
    else -> choiceLabelResource(field, option)
}

@Composable
internal fun BooleanField(
    field: BuilderField, rawValue: String, rules: BuilderRules,
    showFieldIcon: Boolean = false, onPick: (String) -> Unit,
) {
    val label = stringResource(field.label)
    val value = rawValue.flagValue()?.toString() ?: rawValue
    val options = listOf("", "true", "false")
    // In a partial update an omitted flag leaves the previous value alone.
    if (value !in options || (rules.partialUpdate && field.key != "merge")) {
        ChipsField(field, value, options, {
            if (it.isEmpty() && rules.partialUpdate && field.key != "merge") R.string.keep_current
            else choiceLabelResource(field, it)
        }, showFieldIcon = showFieldIcon, onPick = onPick)
        return
    }
    val checked = when (field.key) {
        "expanded" -> rules.surface
        "compact_visible", "line_visible", "page", "page_header", "input_clear", "moving_lights" -> value != "false"
        else -> value == "true"
    }
    var menu by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { SwitchRowWithStatus(label, checked, labelRes = field.label, fieldKey = field.key, helpRes = field.help.takeIf { it != 0 }) { onPick(it.toString()) } }
        if (field.help != 0) HelpButton(label, stringResource(field.help), titleRes = field.label, detailRes = field.help, fieldKey = field.key)
        Box {
            val more = stringResource(R.string.more_for, label)
            IconButton(onClick = { menu = true }) {
                Text("⋮", Modifier.clearAndSetSemantics { contentDescription = more }, style = MaterialTheme.typography.titleLarge)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                (options + "%").forEach { option ->
                    HostDropdownMenuItem(
                        labelRes = booleanOptionLabelResource(field, option),
                        fallbackLabel = option,
                        key = field.key,
                        onDismiss = { menu = false },
                        trailingIcon = if (option == value) ({ Text("\u2713") }) else null,
                        onClick = { menu = false; onPick(option) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChipsField(
    field: BuilderField, value: String, options: List<String>, labelRes: (String) -> Int?,
    showFieldIcon: Boolean = false, onPick: (String) -> Unit,
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val description = field.help.takeIf { it != 0 }?.let { stringResource(it) }.orEmpty()
        val help = if (field.options == TONES) listOf(
            description,
            stringResource(R.string.inline_uses_the_island_accent_color_55bde464),
            stringResource(R.string.inline_uses_the_essentials_warning_bf001eab),
            stringResource(R.string.inline_keeps_the_original_icon_colo_50030151),
        ).joinToString("\n\n") else description
        FieldTitle(
            if (field.key == CardCommand.FIELD) stringResource(R.string.choose_command) else stringResource(field.label),
            help,
            labelRes = if (field.key == CardCommand.FIELD) R.string.choose_command else field.label,
            helpRes = field.help.takeIf { it != 0 && field.options != TONES },
            fieldKey = field.key,
            leadingIcon = if (showFieldIcon) ({ FormFieldIcon(field) }) else null,
        )
        val hostPicker = LocalHostChoicePicker.current
        if (field.key == CardCommand.FIELD && hostPicker != null) {
            hostPicker(HostChoiceRequest(
                scope = HostChoiceScope.BUILDER_COMMAND,
                title = stringResource(R.string.choose_command),
                titleRes = R.string.choose_command,
                selected = value,
                choices = options.map { option -> HostChoiceOption(option, labelRes(option)?.let { stringResource(it) } ?: option, labelRes = labelRes(option)) },
                onSelected = onPick,
            ))
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { option ->
                    val icon = when {
                        field.key == CardCommand.FIELD && option.isNotBlank() -> commandIcon(option)
                        field.key == "kind" && option.isNotBlank() -> option
                        else -> null
                    }
                    val res = labelRes(option)
                    pl.nes0x.taskerislandintegration.design.HostActionTarget(res, field.key) { target ->
                        FilterChip(
                            selected = value == option, onClick = { onPick(option) }, modifier = target,
                            leadingIcon = if (icon != null) { { DesignIcon(icon, Modifier.size(18.dp)) } } else null,
                            label = { Text(if (res != null) stringResource(res) else option) },
                        )
                    }
                }
                if (field.key != CardCommand.FIELD) {
                    val variable = stringResource(R.string.inline_tasker_variable_69a258e5)
                    FilterChip(value == "%" || value.dynamic(), { if (!value.dynamic()) onPick("%") }, {
                        Text("%", Modifier.clearAndSetSemantics { contentDescription = variable })
                    })
                }
            }
        }
        if (value.isNotEmpty() && value !in options) {
            if (field.key != "kind" || value !in field.options) {
                OutlinedTextField(
                    value, onPick, label = { HostTranslatableText(R.string.inline_tasker_variable_69a258e5) },
                    supportingText = { ChoiceVariableHint(field, options) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    shape = IslandInputShape,
                )
            }
        }
    }
}


/** Explicit standard value resets an existing size in a merge; omission leaves it unchanged. */
@Composable
internal fun NativeImageSizeField(
    field: BuilderField,
    value: String,
    rules: BuilderRules,
    showFieldIcon: Boolean = false,
    onPick: (String) -> Unit,
) {
    val options = if (rules.partialUpdate) listOf("") + field.options else field.options
    val selected = if (value.isBlank() && !rules.partialUpdate) pl.nes0x.islandkit.cards.configuration.NativeImageSize.STANDARD.wire else value
    ChipsField(field, selected, options, { choiceLabelResource(field, it) }, showFieldIcon, onPick)
}

/** Host-provided source defaults for the native placement switch, before global visibility gates. */
val LocalNativePlacementDefaults = compositionLocalOf<Map<String, Boolean>> { emptyMap() }

/** A direct switch for explicit values; inheritance, omission and variables remain available in the menu. */
@Composable
internal fun NativePlacementField(
    field: BuilderField,
    value: String,
    rules: BuilderRules,
    showFieldIcon: Boolean = false,
    onPick: (String) -> Unit,
) {
    val options = if (rules.partialUpdate) listOf("") + field.options else field.options
    val selected = if (value.isBlank() && !rules.partialUpdate) "inherit"
        else NativePlacementChoices.normalize(value) ?: value
    val variable = selected !in options
    val inherited = LocalNativePlacementDefaults.current[field.key]
    val checked = NativePlacementChoices.overrideValue(selected)
        ?: if (selected == "inherit") inherited else null
    val label = stringResource(field.label)
    val variableLabel = stringResource(R.string.inline_tasker_variable_69a258e5)
    val status = when {
        variable -> variableLabel
        selected == "" -> stringResource(R.string.keep_current)
        else -> null
    }
    var menu by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                SwitchRowWithStatus(
                    label = label,
                    checked = checked == true,
                    status = status,
                    labelRes = field.label, fieldKey = field.key,
                    enabled = checked != null,
                    leadingIcon = if (showFieldIcon) ({ FormFieldIcon(field) }) else null,
                ) { onPick(if (it) "on" else "off") }
            }
            if (field.help != 0) HelpButton(label, stringResource(field.help), titleRes = field.label, detailRes = field.help, fieldKey = field.key)
            Box {
                val more = stringResource(R.string.more_for, label)
                IconButton(onClick = { menu = true }) {
                    Text("\u22EE", Modifier.clearAndSetSemantics { contentDescription = more },
                        style = MaterialTheme.typography.titleLarge)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    (options + "%").forEach { option ->
                        val active = if (option == "%") variable else selected == option
                        HostDropdownMenuItem(
                            labelRes = booleanOptionLabelResource(field, option, keepCurrent = true),
                            fallbackLabel = option,
                            key = field.key,
                            onDismiss = { menu = false },
                            trailingIcon = if (active) ({ Text("\u2713") }) else null,
                            onClick = {
                                menu = false
                                if (option != "%" || !variable) onPick(option)
                            },
                        )
                    }
                }
            }
        }
        if (variable) OutlinedTextField(
            value, onPick,
            label = { HostBuilderLabel(R.string.inline_tasker_variable_69a258e5) },
            supportingText = { ChoiceVariableHint(field, options) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = IslandInputShape,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActionEditor(actions: String, allowed: List<String>, onChange: (String) -> Unit) {
    val context = LocalContext.current
    val dynamic = actions.dynamic() || actions.trim() == "%"
    var rawEditor by rememberSaveable { mutableStateOf(false) }
    val tokens = tokensOf(actions)
    val canonical = tokens.map(::canonicalToken)
    val hostOrdersLists = LocalBuilderOrderEditor.current != null
    var addMenu by remember { mutableStateOf(false) }

    if (dynamic) {
        OutlinedTextField(
            value = actions,
            onValueChange = onChange,
            label = { HostTranslatableText(R.string.inline_actions_in_execution_order_ebbdeaae) },
            supportingText = if (hostOrdersLists) null else ({
                Column {
                    HostTranslatableText(R.string.inline_join_actions_with_example_ca_00da97d2)
                    HostTranslatableText(R.string.action_sequence_variable_note, formatArgs = arrayOf(allowed.joinToString(", ")))
                }
            }),
            trailingIcon = if (hostOrdersLists) ({
                HelpButton(
                    stringResource(R.string.inline_actions_in_execution_order_ebbdeaae),
                    stringResource(R.string.inline_join_actions_with_example_ca_00da97d2) + "\n\n" +
                        stringResource(R.string.action_sequence_variable_note, allowed.joinToString(", ")),
                )
            }) else null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = IslandInputShape,
        )
        return
    }

    if (!hostOrdersLists) {
        HostTranslatableText(R.string.action_sequence_order_hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (tokens.isEmpty()) {
            HostTranslatableText(R.string.action_sequence_empty,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    val labels = tokens.map { token ->
        val target = tokenTarget(token)
        actionLabel(canonicalToken(token)) + if (target.isNotBlank()) " · $target" else ""
    }
    if (BuilderOrderControl(labels, actions) { order ->
        onChange(order.map(tokens::get).joinToString("+"))
    }) return
    tokens.forEachIndexed { index, token ->
        val base = canonicalToken(token)
        val target = tokenTarget(token)
        val label = actionLabel(base) + if (target.isNotBlank()) " · $target" else ""
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        (index + 1).toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    DesignIcon(commandIcon(base), Modifier.size(20.dp))
                    val labelRes = pl.nes0x.islandkit.cards.configuration.validation.actionLabelResource(base)
                    if (labelRes != null) HostTranslatableText(labelRes, Modifier.weight(1f), displayText = label, style = MaterialTheme.typography.bodyMedium)
                    else Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    ACTION_HELP[base]?.let { help ->
                        HelpButton(label, stringResource(help), adjacent = true, detailRes = help)
                    }
                    if (hostOrdersLists) {
                        val removeLabel = stringResource(R.string.inline_remove_1eefacec)
                        IconButton(
                            onClick = { onChange(removeToken(actions, index)) },
                            modifier = Modifier.semantics { contentDescription = removeLabel },
                        ) {
                            DesignIcon(commandIcon("remove"), Modifier.size(20.dp))
                        }
                    }
                }
                if (!hostOrdersLists) FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HostTextButton(R.string.inline_remove_1eefacec, onClick = { onChange(removeToken(actions, index)) })
                }
            }
        }
    }

    val available = allowed.filterNot { token -> canonical.any { it == canonicalToken(token) } }
    if (hostOrdersLists && available.isNotEmpty()) {
        Box {
            HostOutlinedButton(R.string.action_sequence_add, onClick = { addMenu = true })
            DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }) {
                available.forEach { token ->
                    HostDropdownMenuItem(
                        labelRes = pl.nes0x.islandkit.cards.configuration.validation.actionLabelResource(token),
                        fallbackLabel = token,
                        onDismiss = { addMenu = false },
                        leadingIcon = { DesignIcon(commandIcon(token), Modifier.size(20.dp)) },
                        onClick = { addMenu = false; onChange(addToken(actions, token)) },
                    )
                }
            }
        }
    } else if (!hostOrdersLists && allowed.isNotEmpty()) {
        HostTranslatableText(R.string.action_sequence_add, style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            allowed.forEach { token ->
                // expand can be added once; expand:ID stays editable through the text editor.
                val present = canonical.any { it == canonicalToken(token) }
                if (!present) {
                    FilterChip(
                        selected = false,
                        onClick = { onChange(addToken(actions, token)) },
                        leadingIcon = { DesignIcon(commandIcon(token), Modifier.size(18.dp)) },
                        label = { pl.nes0x.islandkit.cards.configuration.validation.actionLabelResource(token)?.let { HostBuilderLabel(it) } ?: Text(token) },
                    )
                }
            }
        }
    }
    if ("clear" in canonical) {
        HostTranslatableText(CoreR.string.inline_remove_all_saved_items_cards_88e2a0cf, color = MaterialTheme.colorScheme.error)
    }

    HostTextButton(if (rawEditor) R.string.action_sequence_hide_text else R.string.action_sequence_edit_text, onClick = { rawEditor = !rawEditor })
    if (rawEditor) {
        OutlinedTextField(
            value = actions,
            onValueChange = onChange,
            label = { HostTranslatableText(R.string.inline_actions_in_execution_order_ebbdeaae) },
            supportingText = if (hostOrdersLists) null else ({ HostTranslatableText(R.string.inline_join_actions_with_example_ca_00da97d2) }),
            trailingIcon = if (hostOrdersLists) ({
                HelpButton(stringResource(R.string.action_sequence_edit_text), stringResource(R.string.inline_join_actions_with_example_ca_00da97d2))
            }) else null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = IslandInputShape,
        )
    }
    if (!hostOrdersLists && tokens.size > 1 && !rawEditor) {
        Text(actionSummary(actions), style = MaterialTheme.typography.bodySmall)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HapticField(
    label: String,
    help: String,
    value: String,
    testKey: String? = null,
    inheritedButtonVibration: String = "",
    labelRes: Int? = null,
    helpRes: Int? = null,
    onChange: (String) -> Unit,
) {
    val block = LocalBuilderHapticBlock.current
    if (block != null && !LocalBuilderHapticWarningShown.current) {
        BlockedBuilderDependencyRow(label, block, labelRes = labelRes)
        return
    }
    val enabled = block == null
    val config = CardHaptics.parse(value)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label.isNotBlank()) {
            if (enabled) FieldTitle(label, help, labelRes, helpRes)
            else if (labelRes != null) HostBuilderLabel(labelRes, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f))
            else Text(label, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                style = MaterialTheme.typography.labelLarge)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HostFilterChip(
                labelRes = R.string.builder_haptic_default,
                enabled = enabled,
                selected = config.mode == CardHaptics.DEFAULT,
                onClick = { onChange(CardHaptics.DEFAULT) },
            )
            HostFilterChip(
                labelRes = R.string.builder_haptic_off,
                enabled = enabled,
                selected = config.mode == CardHaptics.OFF,
                onClick = { onChange(CardHaptics.OFF) },
            )
            HostFilterChip(
                labelRes = R.string.builder_haptic_custom,
                enabled = enabled,
                selected = config.mode == "custom",
                onClick = {
                    onChange(
                        CardHaptics.encode(
                            "custom",
                            config.type,
                            config.intensity,
                        ),
                    )
                },
            )
        }
        if (config.mode == "custom") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CardHaptics.types.forEach { type ->
                    FilterChip(
                        enabled = enabled,
                        selected = config.type == type,
                        onClick = { onChange(CardHaptics.encode("custom", type, config.intensity)) },
                        label = { hapticTypeLabel(type)?.let { HostBuilderLabel(it) } ?: Text(type) },
                    )
                }
            }
            val intensity = LocalBuilderIntensity.current
            val change: (Int) -> Unit = { onChange(CardHaptics.encode("custom", config.type, it)) }
            if (intensity != null) {
                intensity(pl.nes0x.taskerislandintegration.design.LocalHostFieldKey.current, enabled, config.intensity, change)
            } else {
                HostTranslatableText(R.string.builder_haptic_intensity, formatArgs = arrayOf(config.intensity),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.38f),
                )
                Slider(
                    enabled = enabled,
                    value = config.intensity.toFloat(),
                    onValueChange = { change(it.toInt()) },
                    valueRange = CardHaptics.INTENSITY_MIN.toFloat()..CardHaptics.INTENSITY_MAX.toFloat(),
                    steps = 8,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (enabled && testKey != null) {
            LocalBuilderHapticTest.current?.invoke(BuilderHapticTestRequest(testKey, value, inheritedButtonVibration))
        }
    }
}

private fun hapticTypeLabel(type: String): Int? = when (type) {
    CardHaptics.TYPES_DEFAULT -> R.string.builder_haptic_default
    "subtle" -> R.string.builder_haptic_type_subtle
    "tick" -> R.string.builder_haptic_type_tick
    "click" -> R.string.builder_haptic_type_click
    "double" -> R.string.builder_haptic_type_double
    "strong" -> R.string.builder_haptic_type_strong
    "rumble" -> R.string.builder_haptic_type_rumble
    else -> null
}

@Composable
internal fun ButtonsEditor(builderState: BuilderState, rules: BuilderRules) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldTitle(stringResource(R.string.inline_buttons_up_to_4_05d1d25c), stringResource(R.string.inline_add_buttons_to_the_view_each_15ca830d), labelRes = R.string.inline_buttons_up_to_4_05d1d25c, helpRes = R.string.inline_add_buttons_to_the_view_each_15ca830d) {
            DesignIcon("button", Modifier.size(20.dp))
        }
        val buttons = builderState.buttons.toList()
        if (BuilderOrderControl(buttons.map { it.label.ifBlank { it.identifier } }, buttons) { order ->
            val updated = order.map(buttons::get)
            builderState.buttons.clear()
            builderState.buttons.addAll(updated)
        }) return@Column
        builderState.buttons.forEachIndexed { index, button ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(button.label, { builderState.buttons[index] = button.copy(label = it) }, label = { HostTranslatableText(R.string.inline_button_label_e19d60a5) },
                        supportingText = variableSupport("label", button.label), singleLine = true, modifier = Modifier.fillMaxWidth(), shape = IslandInputShape)
                    OutlinedTextField(button.identifier, { builderState.buttons[index] = button.copy(identifier = it) }, label = { HostTranslatableText(R.string.inline_identifier_id_6787905b) },
                        supportingText = variableSupport("id", button.identifier), singleLine = true, modifier = Modifier.fillMaxWidth(), shape = IslandInputShape)
                    OutlinedTextField(button.value, { builderState.buttons[index] = button.copy(value = it) }, label = { HostTranslatableText(R.string.inline_value_value_optional_eb60c812) },
                        supportingText = variableSupport("value", button.value), singleLine = true, modifier = Modifier.fillMaxWidth(), shape = IslandInputShape)
                    ActionEditor(button.actions, rules.actions("button")) { builderState.buttons[index] = button.copy(actions = it) }
                    if (builderState.hapticsEnabled) {
                        HapticField(
                            context.getString(CoreR.string.builder_haptic_button),
                            context.getString(CoreR.string.builder_haptic_button_help),
                            button.haptic,
                            testKey = CardHaptics.BUTTON_FIELD,
                            labelRes = CoreR.string.builder_haptic_button, helpRes = CoreR.string.builder_haptic_button_help,
                            inheritedButtonVibration = builderState.values[CardHaptics.BUTTON].orEmpty(),
                        ) { builderState.buttons[index] = button.copy(haptic = it) }
                    }
                    HostTextButton(R.string.inline_remove_button_c6cfa41e, onClick = { builderState.buttons.removeAt(index) })
                }
            }
        }
        HostOutlinedButton(R.string.inline_add_button_b49ead73,
            onClick = { builderState.buttons.add(SurfaceButton(actions = "callback")) },
            enabled = builderState.buttons.size < SurfaceButton.LIMIT,
        )
    }
}

@Composable
internal fun RowsEditor(builderState: BuilderState) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldTitle(stringResource(CoreR.string.inline_information_rows_4ab5aef4), stringResource(R.string.inline_label_and_value_rows_the_bui_0b06aaea), labelRes = CoreR.string.inline_information_rows_4ab5aef4, helpRes = R.string.inline_label_and_value_rows_the_bui_0b06aaea) {
            DesignIcon("items", Modifier.size(20.dp))
        }
        val rows = builderState.rows.toList()
        if (BuilderOrderControl(rows.map { row -> listOf(row.label, row.value).filter(String::isNotBlank).joinToString(" · ") }, rows) { order ->
            val updated = order.map(rows::get)
            builderState.rows.clear()
            builderState.rows.addAll(updated)
        }) return@Column
        builderState.rows.forEachIndexed { index, row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(row.label, { builderState.rows[index] = row.copy(label = it) }, label = { HostTranslatableText(R.string.inline_label_39d86997) },
                    supportingText = variableSupport("label", row.label), singleLine = true, modifier = Modifier.weight(1f), shape = IslandInputShape)
                OutlinedTextField(row.value, { builderState.rows[index] = row.copy(value = it) }, label = { HostTranslatableText(R.string.inline_value_c0a60e09) },
                    supportingText = variableSupport("value", row.value), singleLine = true, modifier = Modifier.weight(1f), shape = IslandInputShape)
            }
            HostTextButton(R.string.inline_remove_row_9ed817e8, onClick = { builderState.rows.removeAt(index) })
        }
        HostOutlinedButton(R.string.inline_add_row_8184648e, enabled = builderState.rows.size < ConfigurationJson.ROWS_LIMIT, onClick = { builderState.rows.add(SurfaceRow()) })
    }
}
