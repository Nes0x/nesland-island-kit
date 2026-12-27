package pl.nes0x.taskerislandintegration.builder

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import pl.nes0x.taskerislandintegration.design.hostStringResource as stringResource
import androidx.compose.ui.unit.dp
import pl.nes0x.islandkit.cards.ui.R
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.stringValue
import pl.nes0x.islandkit.cards.configuration.validation.BuilderRules
import pl.nes0x.islandkit.cards.configuration.validation.MODES
import pl.nes0x.islandkit.cards.configuration.validation.modeLabelResource
import pl.nes0x.taskerislandintegration.design.BuilderIcon
import pl.nes0x.taskerislandintegration.design.DesignIcon
import pl.nes0x.taskerislandintegration.design.ExpandablePanel
import pl.nes0x.taskerislandintegration.design.FieldTitle
import pl.nes0x.taskerislandintegration.design.HostChoiceOption
import pl.nes0x.taskerislandintegration.design.HostChoiceRequest
import pl.nes0x.taskerislandintegration.design.HostChoiceScope
import pl.nes0x.taskerislandintegration.design.LocalHostChoicePicker
import pl.nes0x.islandkit.cards.ui.preview.IslandPreviewRenderer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BuilderBasics(
    builderState: BuilderState,
    rules: BuilderRules,
    previewRenderer: IslandPreviewRenderer,
    onSelect: (String) -> Unit,
    onChangeMode: (String) -> Unit,
) = BuilderBasicsContent(builderState, rules, previewRenderer, { onSelect(it.wire) }, onChangeMode)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BuilderBasicsContent(
    builderState: BuilderState,
    rules: BuilderRules,
    previewRenderer: IslandPreviewRenderer,
    onSelect: (BuilderDialog) -> Unit,
    onChangeMode: (String) -> Unit,
) {
    val context = LocalContext.current
    BuilderGroupSurface {
        FieldTitle(stringResource(R.string.inline_what_would_you_like_to_creat_0fafd524), stringResource(R.string.inline_fields_accept_tasker_variabl_9c6e5bab))
        val hostPicker = LocalHostChoicePicker.current
        if (hostPicker != null) {
            hostPicker(HostChoiceRequest(
                scope = HostChoiceScope.BUILDER_MODE,
                title = stringResource(R.string.inline_what_would_you_like_to_creat_0fafd524),
                selected = builderState.mode,
                choices = MODES.map { (id, name) ->
                    HostChoiceOption(id, stringResource(name), modeDescription(id))
                },
                onSelected = { identifier -> if (identifier != builderState.mode) onChangeMode(identifier) },
            ))
        } else {
            var showModes by remember { mutableStateOf(false) }
            Box(Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { showModes = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    BuilderIcon(builderState.mode)
                    Spacer(Modifier.width(12.dp))
                    Text(modeLabelResource(builderState.mode)?.let(context::getString) ?: builderState.mode, Modifier.weight(1f))
                    Text("⌄")
                }
                DropdownMenu(expanded = showModes, onDismissRequest = { showModes = false }) {
                    MODES.forEach { (identifier, name) ->
                        DropdownMenuItem(
                            text = { Text(context.getString(name)) },
                            leadingIcon = { BuilderIcon(identifier) },
                            onClick = {
                                showModes = false
                                if (identifier != builderState.mode) onChangeMode(identifier)
                            },
                        )
                    }
                }
            }
        }
        Text(modeDescription(builderState.mode), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick = { onSelect(BuilderDialog.Templates) }, modifier = Modifier.fillMaxWidth()) {
            DesignIcon("items", Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(context.getString(R.string.inline_start_with_a_template_db97a523))
        }
        ExpandablePanel(context.getString(R.string.inline_more_ways_to_start_025aa8ea), showDivider = false) {
            OutlinedButton(onClick = { onSelect(BuilderDialog.Library) }, modifier = Modifier.fillMaxWidth()) {
                Text(context.getString(R.string.inline_library_7fbb546c))
            }
            OutlinedButton(onClick = { onSelect(BuilderDialog.Import) }, modifier = Modifier.fillMaxWidth()) {
                Text(context.getString(R.string.inline_import_json_8fd15d8a))
            }
        }
    }
    BuilderGroupSurface {
        Text(stringResource(R.string.builder_content_section), style = MaterialTheme.typography.titleSmall)
        rules.schema.basic.filter { rules.visibleInForm(it.key) }.forEach { field ->
            key(builderState.mode, field.key) { FieldEditor(field, builderState, rules, previewRenderer, quick = true) }
        }
    }
    if (rules.inputKeys.any { it != "kind" && it != "token" }) {
        TextButton(onClick = { onSelect(BuilderDialog.Reset) }) { Text(context.getString(R.string.inline_clear_form_54b7be48)) }
    }
}

@Composable
internal fun BuilderGroupSurface(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            content = content,
        )
    }
}

@Composable
fun BuilderExport(
    builderState: BuilderState,
    rules: BuilderRules,
    hostDescription: String,
    canExport: Boolean,
    onJsonCopy: () -> Unit,
    extensionContent: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val configuration = rules.payload()
    Text(configurationSummary(builderState.mode, configuration), style = MaterialTheme.typography.titleMedium)

    if (builderState.mode == CardCommand.MODE) {
        commandDescription(configuration.stringValue(CardCommand.FIELD))?.let { Text(stringResource(it)) }
    }
    ExpandablePanel(context.getString(R.string.inline_show_json_ab3dcc66), icon = "json", card = true) {
        FieldTitle(stringResource(R.string.inline_configuration_details_6695a488),
            hostDescription + "\n" + stringResource(R.string.inline_active_fields_681a355f) +
                " · " + (configuration.keys - "token").joinToString())
        val pretty = remember(builderState, rules) { builderState.json(configuration).toString(2) }
        SelectionContainer { Text(pretty, style = MaterialTheme.typography.bodySmall) }
        TextButton(onClick = onJsonCopy, enabled = canExport) { Text(context.getString(R.string.inline_copy_json_only_a917d7f1)) }
    }
    extensionContent()
}
