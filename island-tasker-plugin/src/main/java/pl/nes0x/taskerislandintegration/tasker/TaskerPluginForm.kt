package pl.nes0x.taskerislandintegration.tasker

import pl.nes0x.taskerislandintegration.design.HostFilterChip
import pl.nes0x.taskerislandintegration.design.hostTranslationEditTarget
import pl.nes0x.taskerislandintegration.design.HostTextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import pl.nes0x.taskerislandintegration.design.HostDropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import pl.nes0x.taskerislandintegration.design.HostTranslatableText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import pl.nes0x.taskerislandintegration.design.hostStringResource as stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.CardEvent
import pl.nes0x.islandkit.cards.configuration.ITEM_KEY_LIMIT
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.dynamic
import pl.nes0x.islandkit.cards.configuration.validation.VIEW
import pl.nes0x.islandkit.cards.configuration.validation.modeLabelResource
import pl.nes0x.islandkit.cards.ui.R
import pl.nes0x.taskerislandintegration.builder.variableSupport
import pl.nes0x.taskerislandintegration.design.DesignIcon
import pl.nes0x.taskerislandintegration.design.ExpandablePanel
import pl.nes0x.taskerislandintegration.design.FieldTitle
import pl.nes0x.taskerislandintegration.design.PluginScreenHeader
import pl.nes0x.taskerislandintegration.design.HostChoiceOption
import pl.nes0x.taskerislandintegration.design.HostChoiceRequest
import pl.nes0x.taskerislandintegration.design.HostChoiceScope
import pl.nes0x.taskerislandintegration.design.LocalHostChoicePicker

/** Optional host-defined event with stable wire values and localized source filters. */
data class TaskerEventKeyOption(val key: String, val label: Int)

data class TaskerEventOption(
    val gesture: String,
    val label: Int,
    val explanation: Int,
    val keyOptions: List<TaskerEventKeyOption>,
    val keyPrompt: Int,
    val clearFiltersLabel: Int,
) {
    fun hasIncompatibleFilters(values: Map<String, String>): Boolean =
        !values["kind"].isNullOrBlank() || !values["id"].isNullOrBlank() ||
            values["key"].orEmpty().let { key -> key.isNotBlank() && keyOptions.none { it.key == key } }
}

/** Host additions are opt-in. The companion gets its original choices and wildcard behavior. */
data class TaskerHostEventOptions(
    val choices: List<TaskerEventOption>,
    val wildcardLabel: Int,
    val wildcardExplanation: Int,
    val groupLabel: Int,
)

/** Event filters shared by the built-in Tasker plugin forms. Values match the persisted wire names. */
enum class TaskerEventFilter(val event: CardEvent, val label: Int) {
    Any(CardEvent.ANY, R.string.event_any),
    Tap(CardEvent.TAP, R.string.event_tap),
    CardTap(CardEvent.CARD_TAP, R.string.event_card_tap),
    LongPress(CardEvent.LONG_PRESS, R.string.event_long),
    BackgroundTap(CardEvent.BACKGROUND_TAP, R.string.event_background_tap),
    Open(CardEvent.OPEN, R.string.event_open),
    Button(CardEvent.BUTTON, R.string.event_button),
    Input(CardEvent.INPUT, R.string.event_input),
    Page(CardEvent.PAGE, R.string.event_page),
    Switch(CardEvent.OPTION, R.string.event_switch),
    Shown(CardEvent.SHOWN, R.string.event_shown),
    Hidden(CardEvent.HIDDEN, R.string.event_hidden),
    Dismiss(CardEvent.DISMISS, R.string.event_dismiss),
    Timeout(CardEvent.TIMEOUT, R.string.event_timeout),
    Expire(CardEvent.EXPIRE, R.string.event_expire),
    ;

    val gesture: String get() = event.wire

    companion object {
        /** Historical companion field. Other hosts supply their own event field. */
        const val FIELD = "event_filter"
        fun fromGesture(gesture: String) = entries.firstOrNull { it.event.wire == gesture }
    }
}

/** Optional host-specific anchored navigation; the default companion Save stays inline. */
data class TaskerPluginFooter(
    val saveLabel: String,
    val enabled: Boolean,
    val onCancel: () -> Unit,
    val onSave: () -> Unit,
)

val LocalTaskerPluginFooter = compositionLocalOf<(@Composable (TaskerPluginFooter) -> Unit)?> { null }

/**
 * Shared Material 3 Expressive tasker editor used by the built-in plugin.
 * Keeps the same validation, contextual fields, help and variable guidance as the
 * TaskerIslandIntegration form, while allowing the host to choose its operational
 * prefix and persisted event field name.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskerPluginForm(
    block: TaskerBlock,
    initial: IslandConfiguration,
    variablePrefix: String,
    eventVariableHelp: String,
    onCancel: () -> Unit,
    onSave: (IslandConfiguration) -> Unit,
    eventField: String = "gesture",
    availableKinds: Set<String> = setOf(CardKind.ITEM.wire, CardKind.BRIEF.wire, CardKind.OPTION.wire, CardKind.ATTACH.wire),
    onOpenBuilder: ((String) -> Unit)? = null,
    saveLabel: String? = null,
    availableQueries: Set<IslandQueryType> = IslandQueryType.entries.toSet(),
    hostEventOptions: TaskerHostEventOptions? = null,
) {
    val values = remember(block, availableQueries) {
        mutableStateMapOf<String, String>().apply {
            putAll(initial)
            if (block == TaskerBlock.IslandQuery && this[IslandQueryType.FIELD].isNullOrBlank()) {
                IslandQueryType.entries.firstOrNull { it in availableQueries }?.let {
                    this[IslandQueryType.FIELD] = it.name
                }
            }
        }
    }
    val selectedQuery = IslandQueryType.from(values)
    val operation = if (block == TaskerBlock.IslandQuery) selectedQuery?.operation else block.operation
    val event = block.type == TaskerBlockType.EVENT
    val customJson = block == TaskerBlock.Json
    val hostEvent = hostEventOptions?.choices?.firstOrNull { it.gesture == values[eventField] }.takeIf { event }
    val hostFiltersConflict = hostEvent?.hasIncompatibleFilters(values) == true
    val needsKey = event && hostEvent == null || operation == "active"
    val key = values["key"].orEmpty()
    val keyTooLong = needsKey && key.length > ITEM_KEY_LIMIT && !key.dynamic()
    val hasContent = block != TaskerBlock.IslandQuery || selectedQuery != null
    val jsonReady = !customJson || !values["json"].isNullOrBlank()
    val colors = MaterialTheme.colorScheme
    val sectionShape = MaterialTheme.shapes.large

    val footer = LocalTaskerPluginFooter.current
    val enabled = !keyTooLong && !hostFiltersConflict && jsonReady && hasContent
    val actualSaveLabel = saveLabel ?: stringResource(R.string.plugin_save)
    val save = { onSave(values.filterValues { it.isNotBlank() }) }
    val content: @Composable (Modifier) -> Unit = { area ->
        Column(
            area.verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PluginScreenHeader(
                title = stringResource(block.label),
                badgeIcon = blockIcon(block).takeIf { footer == null },
                leading = if (footer != null) ({ PluginIcon(blockIcon(block)) }) else null,
            ) {
                if (footer == null) {
                    IconButton(modifier = Modifier.hostTranslationEditTarget(R.string.inline_close_573daf18), onClick = onCancel) {
                        Icon(
                            painter = androidx.compose.ui.res.painterResource(R.drawable.ic_plugin_dismiss),
                            contentDescription = stringResource(R.string.inline_close_573daf18),
                        )
                    }
                }
            }

            when {
                event -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = sectionShape,
                        color = colors.surfaceContainerLow,
                    ) {
                        Column(
                            Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TaskerEventFields(values, eventField, keyTooLong, availableKinds, eventVariableHelp, hostEventOptions)
                        }
                    }
                }

                block.type == TaskerBlockType.QUERY || block.type == TaskerBlockType.STATE -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = sectionShape,
                        color = colors.surfaceContainerLow,
                    ) {
                        Column(
                            Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TaskerQueryFields(block, values, keyTooLong, availableKinds, availableQueries, variablePrefix)
                        }
                    }
                }
            }

            if (customJson) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = sectionShape,
                    color = colors.surfaceContainerLow,
                ) {
                    Column(
                        Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = values["json"].orEmpty(),
                            onValueChange = { value ->
                                if (value.isEmpty()) values.remove("json") else values["json"] = value
                            },
                            label = { HostTranslatableText(stringResId = R.string.builder_json_dialog_title) },
                            minLines = 5,
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            supportingText = {
                                Text(
                                    stringResource(R.string.variable_json_hint) + "\n" +
                                        stringResource(R.string.image_size_variable_help),
                                )
                            },
                        )
                        if (onOpenBuilder != null) {
                            OutlinedButton(
                                onClick = { onOpenBuilder(values["json"].orEmpty()) },
                                shape = CircleShape,
                                modifier = Modifier.hostTranslationEditTarget(R.string.plugin_open_builder).fillMaxWidth().heightIn(min = 48.dp),
                            ) {
                                PluginIcon("json")
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.plugin_open_builder))
                            }
                        }
                    }
                }
            }

            if (footer == null) {
                Button(
                    onClick = save,
                    enabled = enabled,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    PluginIcon("save", tint = LocalContentColor.current)
                    Spacer(Modifier.width(8.dp))
                    Text(actualSaveLabel, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    Surface(Modifier.fillMaxSize(), color = colors.background) {
        if (footer == null) {
            content(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing))
        } else {
            Column(
                Modifier.fillMaxSize().windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                ),
            ) {
                content(Modifier.weight(1f).fillMaxWidth())
                footer(TaskerPluginFooter(actualSaveLabel, enabled, onCancel, save))
            }
        }
    }
}

@Composable
fun TaskerEventFields(
    values: MutableMap<String, String>,
    eventField: String,
    keyTooLong: Boolean,
    availableKinds: Set<String>,
    variableHelp: String,
    hostOptions: TaskerHostEventOptions? = null,
    availableEvents: List<TaskerEventFilter> = TaskerEventFilter.entries,
) {
    EventFilterPicker(values, eventField, hostOptions, availableEvents)
    val host = hostOptions?.choices?.firstOrNull { it.gesture == values[eventField] }
    if (host == null) EventFilters(values, eventField, keyTooLong, availableKinds)
    else HostEventFilters(values, host)
    FieldTitle(
        label = stringResource(R.string.plugin_task_variables),
        help = stringResource(R.string.plugin_event_support) + "\n\n" + variableHelp,
    )
}

@Composable
fun TaskerQueryFields(
    block: TaskerBlock,
    values: MutableMap<String, String>,
    keyTooLong: Boolean,
    availableKinds: Set<String>,
    availableQueries: Set<IslandQueryType>,
    variablePrefix: String,
) {
    val query = IslandQueryType.from(values)
    val operation = if (block == TaskerBlock.IslandQuery) {
        QueryTypePicker(values, availableQueries)
        query?.operation
    } else block.operation
    if (operation == "active" || operation == "items") KindFilter(values, availableKinds)
    if (operation == "active") KeyField(values, keyTooLong, event = false, inputShape = MaterialTheme.shapes.medium)
    operation?.let {
        val output = if (block == TaskerBlock.IslandQuery) query?.output ?: it else it
        Text(
            text = stringResource(R.string.query_result, variablePrefix + output),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EventFilters(
    values: MutableMap<String, String>,
    eventField: String,
    keyTooLong: Boolean,
    availableKinds: Set<String>,
) {
    val gesture = values[eventField].orEmpty()
    val selected = TaskerEventFilter.fromGesture(gesture)?.event ?: CardEvent.ANY
    val kinds = if (selected == CardEvent.ANY) availableKinds else selected.kinds
    val supportsId = selected == CardEvent.ANY || selected.supportsId
    val kind = values["kind"].orEmpty()
    val id = values["id"].orEmpty()
    val hasFilters = kind.isNotBlank() || id.isNotBlank() || !values["key"].isNullOrBlank()
    // Never silently drop a saved filter or broaden a profile after changing event type.
    val conflict = (kind.isNotBlank() && kind !in kinds && !kind.dynamic()) ||
        (!supportsId && id.isNotBlank())
    if (keyTooLong) {
        Text(
            stringResource(R.string.plugin_key) + " · " + stringResource(R.string.inline_field_too_long, ITEM_KEY_LIMIT),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
        )
    }
    if (conflict) {
        HostTranslatableText(stringResId = R.string.filter_conflict,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
        )
    }
    ExpandablePanel(stringResource(R.string.filters), initiallyExpanded = hasFilters) {
        HostTranslatableText(stringResId = R.string.plugin_optional_filters,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (kinds.size > 1 || kind.isNotBlank()) KindFilter(values, kinds)
        KeyField(values, keyTooLong, event = true, inputShape = MaterialTheme.shapes.medium)
        if (supportsId || id.isNotBlank()) {
            val label = when (gesture) {
                "button" -> R.string.inline_identifier_id_6787905b
                CardEvent.OPTION.wire -> R.string.switch_id
                else -> R.string.plugin_identifier
            }
            val idValue = values["id"].orEmpty()
            OutlinedTextField(
                value = idValue,
                onValueChange = { if (it.isEmpty()) values.remove("id") else values["id"] = it },
                label = { HostTranslatableText(label) },
                supportingText = variableSupport("id", idValue),
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KindFilter(values: MutableMap<String, String>, kinds: Set<String>) {
    val selected = values["kind"].orEmpty()
    HostTranslatableText(stringResId = R.string.plugin_kind, style = MaterialTheme.typography.labelLarge)
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (listOf("") + kinds + selected).distinct().forEach { kind ->
            val kindLabel = if (kind.isBlank()) R.string.plugin_all else modeLabelResource(kind)
            FilterChip(
                modifier = if (kindLabel != null) Modifier.hostTranslationEditTarget(kindLabel) else Modifier,
                selected = selected == kind,
                onClick = { if (kind.isEmpty()) values.remove("kind") else values["kind"] = kind },
                leadingIcon = { PluginIcon(kind.ifBlank { "items" }, Modifier.size(18.dp)) },
                label = { Text(kindLabel?.let { stringResource(it) } ?: kind) },
            )
        }
    }
}

@Composable
private fun KeyField(
    values: MutableMap<String, String>,
    keyTooLong: Boolean,
    event: Boolean,
    inputShape: androidx.compose.ui.graphics.Shape,
) {
    val value = values["key"].orEmpty()
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.isEmpty()) values.remove("key") else values["key"] = it },
        label = { HostTranslatableText(stringResId = R.string.plugin_key) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        isError = keyTooLong,
        supportingText = when {
            keyTooLong && !event -> { { HostTranslatableText(R.string.inline_field_too_long, formatArgs = arrayOf(ITEM_KEY_LIMIT)) } }
            !event && value.isBlank() -> { { HostTranslatableText(stringResId = R.string.query_default_key) } }
            else -> variableSupport("key", value)
        },
        shape = inputShape,
    )
}

@Composable
private fun EventFilterPicker(
    values: MutableMap<String, String>,
    eventField: String,
    hostEventOptions: TaskerHostEventOptions?,
    availableEvents: List<TaskerEventFilter>,
) {
    var expanded by remember { mutableStateOf(false) }
    val gesture = values[eventField].orEmpty()
    val selected = TaskerEventFilter.fromGesture(gesture)
    val hostSelected = hostEventOptions?.choices?.firstOrNull { it.gesture == gesture }
    fun explanationFor(option: TaskerEventFilter?) = when (option) {
        TaskerEventFilter.Open -> R.string.plugin_event_open_description
        TaskerEventFilter.Shown, TaskerEventFilter.Hidden -> R.string.plugin_event_view_description
        TaskerEventFilter.Dismiss -> R.string.plugin_event_dismiss_description
        TaskerEventFilter.Timeout -> R.string.plugin_event_timeout_description
        TaskerEventFilter.Expire -> R.string.plugin_event_expire_description
        TaskerEventFilter.Any -> hostEventOptions?.wildcardExplanation ?: R.string.plugin_event_any_description
        else -> null
    }
    HostTranslatableText(stringResId = R.string.plugin_event_type, style = MaterialTheme.typography.titleMedium)
    val hostPicker = LocalHostChoicePicker.current
    if (hostPicker != null) {
        val choices = availableEvents.map { option ->
            HostChoiceOption(
                value = option.gesture,
                label = stringResource(
                    if (option == TaskerEventFilter.Any && hostEventOptions != null) hostEventOptions.wildcardLabel
                    else option.label,
                ),
                description = explanationFor(option)?.let { stringResource(it) },
                labelRes = if (option == TaskerEventFilter.Any && hostEventOptions != null) hostEventOptions.wildcardLabel else option.label,
                descriptionRes = explanationFor(option),
            )
        } + hostEventOptions?.choices.orEmpty().map { option ->
            HostChoiceOption(option.gesture, stringResource(option.label), stringResource(option.explanation), labelRes = option.label, descriptionRes = option.explanation)
        }
        hostPicker(HostChoiceRequest(
            scope = HostChoiceScope.ISLAND_EVENT,
            title = stringResource(R.string.plugin_event_type),
            titleRes = R.string.plugin_event_type,
            selected = gesture,
            choices = choices,
            onSelected = { next -> if (next.isEmpty()) values.remove(eventField) else values[eventField] = next },
        ))
    } else {
        Box(Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { expanded = true },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) {
                PluginIcon(eventIcon(gesture))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when {
                        hostSelected != null -> stringResource(hostSelected.label)
                        selected == TaskerEventFilter.Any && hostEventOptions != null -> stringResource(hostEventOptions.wildcardLabel)
                        selected != null -> stringResource(selected.label)
                        else -> gesture
                    },
                    modifier = Modifier.weight(1f),
                )
                Text("⌄", Modifier.clearAndSetSemantics {})
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                availableEvents.forEach { option ->
                    HostDropdownMenuItem(
                        labelRes = if (option == TaskerEventFilter.Any && hostEventOptions != null) hostEventOptions.wildcardLabel else option.label,
                        onDismiss = { expanded = false },
                        leadingIcon = { PluginIcon(eventIcon(option.gesture)) },
                        onClick = {
                            if (option.gesture.isEmpty()) values.remove(eventField) else values[eventField] = option.gesture
                            expanded = false
                        },
                    )
                }
                if (hostEventOptions != null && hostEventOptions.choices.isNotEmpty()) {
                    HorizontalDivider()
                    HostTranslatableText(hostEventOptions.groupLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                hostEventOptions?.choices.orEmpty().forEach { option ->
                    HostDropdownMenuItem(
                        labelRes = option.label,
                        onDismiss = { expanded = false },
                        leadingIcon = { PluginIcon(eventIcon(option.gesture)) },
                        onClick = {
                            // Only the event changes; incompatible saved filters must be explicitly cleared.
                            values[eventField] = option.gesture
                            expanded = false
                        },
                    )
                }
            }
        }
    }
    (hostSelected?.explanation ?: explanationFor(selected))?.let { explanation ->
        HostTranslatableText(explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HostEventFilters(values: MutableMap<String, String>, option: TaskerEventOption) {
    if (option.hasIncompatibleFilters(values)) {
        HostTranslatableText(stringResId = R.string.filter_conflict,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
        )
        HostTextButton(option.clearFiltersLabel, onClick = {
            values.remove("kind")
            values.remove("id")
            if (option.keyOptions.none { it.key == values["key"] }) values.remove("key")
        })
    }
    if (option.keyOptions.isNotEmpty()) {
        val key = values["key"].orEmpty()
        HostTranslatableText(option.keyPrompt, style = MaterialTheme.typography.labelLarge)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HostFilterChip(
                labelRes = R.string.plugin_all,
                selected = key.isBlank(),
                onClick = { values.remove("key") },
            )
            option.keyOptions.forEach { choice ->
                HostFilterChip(
                    labelRes = choice.label,
                    selected = key == choice.key,
                    onClick = { values["key"] = choice.key },
                )
            }
        }
    }
}

@Composable
private fun QueryTypePicker(values: MutableMap<String, String>, availableQueries: Set<IslandQueryType>) {
    var expanded by remember { mutableStateOf(false) }
    val selected = IslandQueryType.from(values)
    fun choose(option: IslandQueryType) {
        values[IslandQueryType.FIELD] = option.name
        if (option !in setOf(IslandQueryType.Active, IslandQueryType.Items)) values.remove("kind")
        if (option != IslandQueryType.Active) values.remove("key")
        expanded = false
    }
    HostTranslatableText(stringResId = R.string.plugin_query_prompt, style = MaterialTheme.typography.titleMedium)
    val hostPicker = LocalHostChoicePicker.current
    if (hostPicker != null) {
        hostPicker(HostChoiceRequest(
            scope = HostChoiceScope.ISLAND_QUERY,
            title = stringResource(R.string.plugin_query_prompt),
            titleRes = R.string.plugin_query_prompt,
            selected = selected?.name.orEmpty(),
            choices = IslandQueryType.entries.filter { it in availableQueries }.map { option ->
                HostChoiceOption(
                    option.name,
                    stringResource(option.label),
                    stringResource(R.string.plugin_active_entry_description).takeIf {
                        option == IslandQueryType.Active || option == IslandQueryType.Items
                    },
                    labelRes = option.label,
                    descriptionRes = R.string.plugin_active_entry_description.takeIf {
                        option == IslandQueryType.Active || option == IslandQueryType.Items
                    },
                )
            },
            onSelected = { name ->
                availableQueries.firstOrNull { it.name == name }?.let(::choose)
            },
        ))
    } else {
        Box(Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { expanded = true },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.hostTranslationEditTarget(selected?.label ?: R.string.plugin_choose_query).fillMaxWidth().heightIn(min = 52.dp),
            ) {
                PluginIcon(selected?.icon ?: "query")
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (selected != null) stringResource(selected.label) else stringResource(R.string.plugin_choose_query),
                    modifier = Modifier.weight(1f),
                )
                Text("⌄", Modifier.clearAndSetSemantics {})
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                IslandQueryType.entries.filter { it in availableQueries }.forEach { option ->
                    HostDropdownMenuItem(
                        labelRes = option.label,
                        onDismiss = { expanded = false },
                        leadingIcon = { PluginIcon(option.icon) },
                        onClick = { choose(option) },
                    )
                }
            }
        }
    }
    if (selected == IslandQueryType.Active || selected == IslandQueryType.Items) {
        HostTranslatableText(stringResId = R.string.plugin_active_entry_description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
