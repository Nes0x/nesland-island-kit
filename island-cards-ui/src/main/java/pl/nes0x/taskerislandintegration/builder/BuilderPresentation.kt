package pl.nes0x.taskerislandintegration.builder

import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import pl.nes0x.taskerislandintegration.design.hostStringResource as stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.island.sdk.IslandCardShape
import pl.nes0x.taskerislandintegration.design.PluginGlyph
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.Gestures
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.stringValue
import pl.nes0x.islandkit.cards.configuration.validation.BuilderField
import pl.nes0x.islandkit.cards.configuration.validation.BuilderFieldType
import pl.nes0x.islandkit.cards.configuration.validation.BuilderGroup
import pl.nes0x.islandkit.cards.configuration.validation.TONES
import pl.nes0x.islandkit.cards.configuration.validation.actionLabelResource
import pl.nes0x.islandkit.cards.configuration.validation.modeLabelResource
import pl.nes0x.islandkit.cards.core.R as CoreR
import pl.nes0x.islandkit.cards.ui.R
import pl.nes0x.taskerislandintegration.design.BuilderIcon
import pl.nes0x.taskerislandintegration.design.DesignIcon

@Composable
internal fun modeDescription(mode: String): String = when (mode) {
    CardKind.ITEM.wire -> stringResource(R.string.builder_mode_item_description)
    CardKind.BRIEF.wire -> stringResource(R.string.builder_mode_brief_description)
    CardKind.ATTACH.wire -> stringResource(R.string.builder_mode_attach_description)
    CardKind.OPTION.wire -> stringResource(R.string.builder_mode_option_description)
    CardCommand.MODE -> stringResource(R.string.builder_mode_action_description)
    else -> ""
}

// Display text only. Never substitute these labels for the underlying protocol values.
@Composable
internal fun actionLabel(value: String): String =
    actionLabelResource(value)?.let { stringResource(it) } ?: value

@Composable
internal fun choiceLabel(field: BuilderField, value: String): String = when {
    value.isEmpty() -> stringResource(R.string.builder_choice_default)
    field.key in setOf("nesland_capsule", "nesland_bubble") -> when (value) {
        "inherit" -> stringResource(R.string.builder_choice_default)
        "on" -> stringResource(R.string.builder_choice_yes)
        "off" -> stringResource(R.string.builder_choice_no)
        else -> value
    }
    field.type == BuilderFieldType.BOOL -> when (value) {
        "true" -> stringResource(R.string.builder_choice_yes)
        "false" -> stringResource(R.string.builder_choice_no)
        else -> value
    }
    field.key == "shape" -> when (value.lowercase()) {
        IslandCardShape.WIDE -> stringResource(R.string.builder_shape_wide)
        IslandCardShape.SQUARE -> stringResource(R.string.builder_shape_square)
        else -> value
    }
    field.key == CardCommand.FIELD -> actionLabel(value)
    field.key == "kind" -> modeLabelResource(value)?.let { stringResource(it) } ?: value
    field.options == TONES -> when (value) {
        "accent" -> stringResource(R.string.builder_choice_accent)
        "alert" -> stringResource(R.string.builder_choice_warning)
        "none" -> stringResource(R.string.builder_choice_original_colors)
        else -> value
    }
    field.key == "placement" -> when (value) {
        "dynamic" -> stringResource(R.string.builder_choice_dynamic)
        "pinned" -> stringResource(R.string.builder_choice_pinned)
        else -> value
    }
    else -> value
}

@Composable
fun actionSummary(actions: String) = actionSummary(LocalContext.current, actions)

fun actionSummary(context: Context, actions: String): String =
    actions.split("+", ",").map(String::trim).filter(String::isNotEmpty).joinToString(" → ") { value ->
        val name = value.substringBefore(":")
        val action = Gestures.tokens(name, allowOpen = true).firstOrNull()
        val label = action?.let(::actionLabelResource)?.let(context::getString) ?: name
        if (":" in value) "$label · ${value.substringAfter(':')}" else label
    }

@Composable
fun configurationSummary(mode: String, configuration: IslandConfiguration): String {
    val action = configuration.stringValue(CardCommand.FIELD)
    val kind = if (mode == CardCommand.MODE) configuration.stringValue("kind") else mode
    val type = when {
        action == "clear" && kind.isBlank() -> stringResource(R.string.all_types)
        kind.isBlank() -> stringResource(CoreR.string.inline_pill_4b10a36b)
        else -> modeLabelResource(kind)?.let { stringResource(it) } ?: kind
    }
    val id = configuration.stringValue("key").ifBlank { "default" }
    return when (action) {
        "" -> if (mode == CardCommand.MODE) stringResource(R.string.inline_choose_an_action_02302009) else "$type · $id"
        "republish", "batch" -> actionLabel(action)
        "clear" -> "${actionLabel(action)} · $type"
        else -> "${actionLabel(action)} · $type · $id"
    }
}

internal fun groupIcon(group: BuilderGroup): String {
    val keys = group.fields.map { it.key }.toSet()
    return when {
        keys.any { it.startsWith("haptic_") } -> "gesture"
        "compact_cells" in keys -> "items"
        "line_start" in keys -> "peek"
        "tone" in keys -> CardKind.ITEM.wire
        "page" in keys || "subtitle" in keys -> CardKind.BRIEF.wire
        "match_title" in keys -> CardKind.ATTACH.wire
        "checked" in keys -> CardKind.OPTION.wire
        CardCommand.FIELD in keys -> PluginGlyph.ACTION.wire
        "expire_s" in keys || "expanded_timeout_s" in keys || keys == setOf("on_expire") -> "time"
        "exp_bg" in keys || "trailing_tone" in keys -> "appearance"
        "tap" in keys || "card_tap" in keys || "expanded_tap" in keys -> "gesture"
        "key" in keys -> "settings"
        else -> "content"
    }
}

@Composable
internal fun FormFieldIcon(field: BuilderField) {
    val name = when {
        field.key == "key" -> "key"
        field.key == CardCommand.FIELD -> PluginGlyph.ACTION.wire
        field.key == "kind" || field.key == "compact_cells" || field.key == "entries" -> "items"
        field.key == "shape" || field.key == "placement" || field.key.endsWith("_columns") -> "shape"
        field.key == "exp_pages" || field.key == "page" || field.key.startsWith("page_") -> "page"
        field.key == "data" -> "json"
        field.key == "exp_input" || field.key.startsWith("input_") -> "input"
        field.key == "match_title" -> CardKind.ATTACH.wire
        field.key.contains("emoji") || field.key.endsWith("_b64") -> "image"
        field.type == BuilderFieldType.COLOR || field.options == TONES -> "appearance"
        field.type == BuilderFieldType.GESTURE -> when (field.key) {
            "long_press" -> "long"
            "on_expire", "on_timeout" -> "time"
            else -> "tap"
        }
        field.key.endsWith("_ms") || field.key.endsWith("_s") -> "time"
        field.type == BuilderFieldType.BOOL -> CardKind.OPTION.wire
        field.type == BuilderFieldType.BUTTONS -> "button"
        field.type == BuilderFieldType.HAPTIC -> "gesture"
        field.type in setOf(BuilderFieldType.INT, BuilderFieldType.DECIMAL, BuilderFieldType.ROWS) -> "settings"
        else -> "text"
    }
    if (name in setOf("shape", "text", "image", "appearance", "settings")) {
        BuilderIcon(name, Modifier.size(20.dp))
    } else {
        DesignIcon(name, Modifier.size(20.dp))
    }
}
