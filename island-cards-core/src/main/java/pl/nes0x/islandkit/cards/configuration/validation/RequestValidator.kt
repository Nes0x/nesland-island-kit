package pl.nes0x.islandkit.cards.configuration.validation

import android.content.Context
import com.sameerasw.island.sdk.IslandSurfaceKey
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.core.R
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.MAX_REQUEST_CHARS
import pl.nes0x.islandkit.cards.configuration.MAX_REQUEST_FIELDS
import pl.nes0x.islandkit.cards.configuration.TOKEN_LIMIT
import pl.nes0x.islandkit.cards.configuration.entryLimits
import pl.nes0x.islandkit.cards.configuration.normalizeBriefTap
import pl.nes0x.islandkit.cards.configuration.normalizedKind
import pl.nes0x.islandkit.cards.configuration.stringValue

fun configurationMode(context: Context, configuration: IslandConfiguration) =
    if (configuration.stringValue(CardCommand.FIELD).isNotBlank()) CardCommand.MODE else targetKind(context, configuration)

fun validateInput(context: Context, raw: IslandConfiguration): IslandConfiguration = validateInput(context, raw, false)

fun validateInput(
    context: Context,
    raw: IslandConfiguration,
    nativePresentationEnabled: Boolean,
): IslandConfiguration {
    require(raw.size <= MAX_REQUEST_FIELDS) { context.getString(R.string.inline_too_many_input_fields_3ec04918) }
    require(raw.entries.sumOf { it.key.length.toLong() + it.value.length } <= MAX_REQUEST_CHARS) {
        context.getString(R.string.inline_payload_too_large_for_ipc_19cbeff0)
    }
    require(raw.stringValue("token").length <= TOKEN_LIMIT) { context.getString(R.string.inline_invalid_token_adc51146) }

    val normalized = raw.toMutableMap()
    val action = normalized.stringValue(CardCommand.FIELD).trim().lowercase()
    normalized[CardCommand.FIELD]?.let { normalized[CardCommand.FIELD] = action }
    val mode = if (action.isNotBlank()) CardCommand.MODE else targetKind(context, normalized)
    if (mode == CardKind.BRIEF.wire) normalized.normalizeBriefTap()
    if (action == CardCommand.CLEAR.wire && normalized.stringValue("kind").isBlank()) normalized.remove("kind")
    val rules = BuilderRules(mode, normalized, nativePresentationEnabled)
    val allowed = rules.fields.keys + "kind" + (if (action.isBlank()) setOf(CardCommand.FIELD) else emptySet())
    val unknown = normalized.keys - allowed
    require(unknown.isEmpty()) {
        context.getString(R.string.inline_unsupported_fields_1_s_83004d87, unknown.sorted().joinToString())
    }
    val errors = rules.errors(context, runtime = true)
    require(errors.isEmpty()) { errors.joinToString() }
    return normalized
}

fun targetKind(context: Context, raw: IslandConfiguration): String = raw.normalizedKind().also {
    require(it in entryLimits) { context.getString(R.string.inline_unknown_type_1_s_3e255b07, it) }
}

fun validateKey(context: Context, kind: String, key: String) {
    require(kind != CardKind.ITEM.wire || (!IslandSurfaceKey.isBrief(key) && !IslandSurfaceKey.isAttachment(key))) {
        context.getString(R.string.inline_pill_keys_cannot_start_with_73925d19)
    }
    require(kind != CardKind.OPTION.wire || '=' !in key) { context.getString(R.string.inline_switch_keys_cannot_contain_53832a4b) }
}
