package pl.nes0x.taskerislandintegration.builder

import pl.nes0x.taskerislandintegration.design.HostTextButton
import pl.nes0x.taskerislandintegration.design.HostTranslatableText
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import pl.nes0x.taskerislandintegration.design.hostStringResource as stringResource
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.CardHaptics
import pl.nes0x.islandkit.cards.configuration.ConfigurationJson
import pl.nes0x.islandkit.cards.configuration.builderLegacyAlias
import pl.nes0x.islandkit.cards.configuration.fieldValueOrAlias
import pl.nes0x.islandkit.cards.configuration.normalizedKind
import pl.nes0x.islandkit.cards.configuration.pageFields
import pl.nes0x.islandkit.cards.configuration.parseConfiguration
import pl.nes0x.islandkit.cards.configuration.validation.BuilderFieldType
import pl.nes0x.islandkit.cards.configuration.validation.BuilderRules
import pl.nes0x.islandkit.cards.configuration.validation.modeLabelResource
import pl.nes0x.islandkit.cards.configuration.validation.modeSchema
import pl.nes0x.islandkit.cards.core.R as CoreR
import pl.nes0x.islandkit.cards.ui.R
import pl.nes0x.taskerislandintegration.design.ExpandablePanel
import pl.nes0x.taskerislandintegration.design.FieldTitle
import pl.nes0x.taskerislandintegration.design.HelpButton
import pl.nes0x.taskerislandintegration.design.IslandInputShape

@Composable
internal fun ListTextEditor(
    key: String, value: String, variableTitle: String? = null, onChange: (String) -> Unit,
) {
    val title = variableTitle ?: stringResource(R.string.edit_list_text)
    ExpandablePanel(title, initiallyExpanded = value.startsWith("%"), showDivider = variableTitle != null,
        labelRes = if (variableTitle == null) R.string.edit_list_text else R.string.list_variable) {
        OutlinedTextField(
            value, onChange,
            label = { HostTranslatableText(if (variableTitle != null) R.string.inline_tasker_variable_69a258e5 else R.string.json_or_variable) },
            supportingText = { HostTranslatableText(R.string.variable_list_hint, formatArgs = arrayOf("%$key", listVariableExample(key))) },
            maxLines = 6, modifier = Modifier.fillMaxWidth(),
            shape = IslandInputShape,
        )
    }
}

@Composable
internal fun ObjectListEditor(
    field: String,
    raw: String,
    parent: BuilderRules? = null,
    hapticsEnabled: Boolean = false,
    inheritedButtonVibration: String = "",
    nativePresentationEnabled: Boolean = false,
    legacyHostExtensionsEnabled: Boolean = true,
    change: (String) -> Unit,
) {
    val context = LocalContext.current
    val items = remember(raw) {
        runCatching {
            ConfigurationJson.objects(raw.ifBlank { "[]" })
        }.getOrNull()
    } ?: return
    val limit = ConfigurationJson.listLimit(field)
    fun update(block: MutableList<JSONObject>.() -> Unit) {
        val list = items.toMutableList().apply(block)
        change(ConfigurationJson.objectList(list))
    }
    val labels = items.map { item ->
        listOf("label", "key", "exp_title", "text", "id", "value")
            .firstNotNullOfOrNull { key -> item.optString(key).takeIf { it.isNotBlank() } }.orEmpty()
    }
    if (BuilderOrderControl(labels, raw) { order ->
        change(ConfigurationJson.objectList(order.map(items::get)))
    }) return
    items.forEachIndexed { index, jsonObject ->
        val entry = remember(raw, index) { parseConfiguration(jsonObject) }
        val kind = entry.normalizedKind()
        ExpandablePanel("#${index + 1} · " + jsonObject.optString("key", jsonObject.optString("exp_title", jsonObject.optString("text")))) {
            if (field == "entries") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CARD_KINDS.forEach { identifier ->
                        FilterChip(kind == identifier, {
                            if (identifier != kind) update {
                                val allowed = BuilderRules(identifier, entry, nativePresentationEnabled).fields
                                val common = entry.filterKeys { it in allowed }
                                val changed = ConfigurationJson.encode(common, jsonObject).put("kind", identifier)
                                if (nativePresentationEnabled && identifier == CardKind.ITEM.wire && !changed.has("line_visible")) {
                                    changed.put("line_visible", "false")
                                }
                                this[index] = changed
                            }
                        }, { modeLabelResource(identifier)?.let { HostTranslatableText(it) } ?: Text(identifier) })
                    }
                }
            }
            val rules = remember(entry, kind, nativePresentationEnabled) { BuilderRules(kind, entry, nativePresentationEnabled) }
            val keys = when (field) {
                "compact_cells" -> listOf("key", "text", "emoji", "tone", "solo_only")
                "exp_pages" -> pageFields.filterNot { it == "exp_icon_b64" }
                "exp_buttons" -> listOf("label", "id", "value", "actions") + if (hapticsEnabled) listOf("haptic") else emptyList()
                "exp_rows" -> listOf("label", "value")
                else -> rules.fields.keys.filter {
                    rules.visibleInForm(it) && it !in setOf("token","peek","peek_ms","expand","entries") &&
                        (legacyHostExtensionsEnabled || it !in EXTENDED_FIELDS)
                }
            }
            @Composable fun EntryField(key: String) {
                val value = if (field == "entries") entry.fieldValueOrAlias(kind, key) else jsonObject.optString(key)
                fun updateField(text: String) = update {
                    this[index] = ConfigurationJson.copy(jsonObject).apply {
                        ConfigurationJson.update(this, key, text.takeIf { it.isNotEmpty() })
                        if (field == "entries") builderLegacyAlias(kind, key)?.let { remove(it) }
                    }
                }
                val definition = rules.fields[key]
                val helpRes = definition?.help?.takeIf { it != 0 }
                val help = helpRes?.let { stringResource(it) }.orEmpty()
                val labelRes = when (key) {
                    "haptic" -> CoreR.string.builder_haptic_button
                    "label" -> R.string.inline_label_39d86997
                    "value" -> R.string.inline_value_c0a60e09
                    "key" -> if (field == "compact_cells") R.string.cell_id else R.string.plugin_key
                    "id" -> R.string.inline_identifier_id_6787905b
                    "text" -> R.string.inline_text_3f7b586c
                    "actions" -> R.string.inline_actions_7c98da5b
                    else -> definition?.label
                }
                val label = labelRes?.let { stringResource(it) } ?: key
                when {
                    key in symbolFields -> {
                        val imageKey = symbolFields[key]
                        SymbolField(label, help, value, imageKey?.let { jsonObject.optString(it) }, labelRes = labelRes, helpRes = helpRes) { emoji, image ->
                            update {
                                this[index] = ConfigurationJson.copy(jsonObject).apply {
                                    if (emoji.isEmpty()) remove(key) else put(key, emoji)
                                    if (imageKey != null) {
                                        if (image.isEmpty()) remove(imageKey) else put(imageKey, image)
                                    }
                                }
                            }
                        }
                    }
                    key == "exp_image_b64" -> SymbolField(label, help, "", value, imageOnly = true, labelRes = labelRes, helpRes = helpRes) { _, image ->
                        updateField(image)
                    }
                    key == "haptic" -> HapticField(
                        label,
                        context.getString(CoreR.string.builder_haptic_button_help),
                        value,
                        testKey = CardHaptics.BUTTON_FIELD, labelRes = labelRes, helpRes = CoreR.string.builder_haptic_button_help,
                        inheritedButtonVibration = inheritedButtonVibration,
                    ) { updateField(it) }
                    hapticsEnabled && definition?.type == BuilderFieldType.HAPTIC -> HapticField(
                        label, help, value, testKey = key, labelRes = labelRes, helpRes = helpRes,
                    ) { updateField(it) }
                    key in ConfigurationJson.lists -> {
                        FieldTitle(label, help, labelRes, helpRes)
                        ObjectListEditor(
                            key, value, rules, hapticsEnabled,
                            inheritedButtonVibration = if (field == "entries") entry[CardHaptics.BUTTON].orEmpty() else inheritedButtonVibration,
                            nativePresentationEnabled = nativePresentationEnabled,
                            legacyHostExtensionsEnabled = legacyHostExtensionsEnabled,
                            change = ::updateField,
                        )
                        ListTextEditor(key, value, onChange = ::updateField)
                    }
                    key == "actions" || definition?.type == BuilderFieldType.GESTURE -> NativeGestureSection(nativePresentationEnabled) {
                        FieldTitle(label, help, labelRes, helpRes)
                        ActionEditor(value, (parent ?: rules).actions(key), ::updateField)
                    }
                    definition?.type == BuilderFieldType.BOOL -> BooleanField(definition, value, rules, onPick = ::updateField)
                    definition != null && key in pl.nes0x.islandkit.cards.configuration.NativeImageSize.keys ->
                        NativeImageSizeField(definition, value, rules, onPick = ::updateField)
                    definition != null && key in pl.nes0x.islandkit.cards.configuration.NativePlacementChoices.keys ->
                        NativePlacementField(definition, value, rules, onPick = ::updateField)
                    definition?.type == BuilderFieldType.CHOICE ->
                        ChipsField(definition, value, listOf("") + definition.options, { choiceLabelResource(definition, it) }, onPick = ::updateField)
                    else -> OutlinedTextField(value, ::updateField, label = { if (labelRes != null) HostTranslatableText(labelRes) else Text(label) },
                        supportingText = variableSupport(key, value),
                        trailingIcon = if (help.isNotEmpty()) { { HelpButton(label, help, titleRes = labelRes, detailRes = helpRes) } } else null,
                        modifier = Modifier.fillMaxWidth(), shape = IslandInputShape)
                }
            }
            if (field == "entries") {
                val nativeFields = pl.nes0x.islandkit.cards.configuration.NativePlacementChoices.keys.filter { it in keys }
                if (nativeFields.isNotEmpty()) ExpandablePanel(stringResource(R.string.builder_visibility_section), labelRes = R.string.builder_visibility_section, initiallyExpanded = true) {
                    nativeFields.forEach { key(it) { EntryField(it) } }
                }
                rules.schema.groups.forEach { group ->
                    val visible = group.fields.filter { it.key in keys }
                    if (visible.isNotEmpty()) key(kind, group.title) {
                        ExpandablePanel(stringResource(group.title), labelRes = group.title, initiallyExpanded = group.startOpen, icon = groupIcon(group)) {
                            visible.forEach { key(it.key) { EntryField(it.key) } }
                        }
                    }
                }
            } else {
                keys.forEach { key(it) { EntryField(it) } }
            }
            HostTextButton(R.string.inline_remove_1eefacec, onClick = { update { removeAt(index) } })
        }
    }
    OutlinedButton(enabled = items.size < limit, onClick = {
        update {
            add(when {
                field == "exp_buttons" -> JSONObject().put("actions", "callback")
                field == "entries" && nativePresentationEnabled -> JSONObject().put("line_visible", "false")
                else -> JSONObject()
            })
        }
    }) {
        HostTranslatableText(when (field) {
            "compact_cells" -> R.string.inline_add_cell_b5128f5f
            "entries" -> R.string.inline_add_entry_34ffd82b
            "exp_pages" -> R.string.inline_add_page_7e5fe9d0
            "exp_buttons" -> R.string.inline_add_button_b49ead73
            else -> R.string.inline_add_row_2a03a950
        })
    }
}
