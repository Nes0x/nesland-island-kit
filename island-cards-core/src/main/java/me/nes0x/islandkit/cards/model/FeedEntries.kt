package me.nes0x.islandkit.cards.model

import me.nes0x.islandkit.cards.configuration.ATTACHMENT_HEIGHT_DP
import me.nes0x.islandkit.cards.configuration.BEAT_MS
import me.nes0x.islandkit.cards.configuration.ITEM_KEY_LIMIT
import me.nes0x.islandkit.cards.configuration.IslandConfiguration
import me.nes0x.islandkit.cards.configuration.LONG_TEXT_LIMIT
import me.nes0x.islandkit.cards.configuration.OPTION_TITLE_LIMIT
import me.nes0x.islandkit.cards.configuration.PANEL_HEIGHT_DP
import me.nes0x.islandkit.cards.configuration.SHORT_TEXT_LIMIT
import me.nes0x.islandkit.cards.configuration.TRAILING_TEXT_LIMIT
import me.nes0x.islandkit.cards.configuration.booleanValue
import me.nes0x.islandkit.cards.configuration.briefCardShape
import me.nes0x.islandkit.cards.configuration.fieldValueOrAlias
import me.nes0x.islandkit.cards.configuration.hasBriefPage
import me.nes0x.islandkit.cards.configuration.hasExpanded
import me.nes0x.islandkit.cards.configuration.integerOrNull
import me.nes0x.islandkit.cards.configuration.isDisabled
import me.nes0x.islandkit.cards.configuration.stringValue

internal class BriefCard(fields: IslandConfiguration) {
    val key = fields.stringValue("key").take(ITEM_KEY_LIMIT)
    val title = fields.fieldValueOrAlias("brief", "title").take(SHORT_TEXT_LIMIT)
    val subtitle = fields.stringValue("subtitle").take(LONG_TEXT_LIMIT)
    val icon = EntryIcon.from(fields)
    val tone = Tone.from(fields["tone"])
    val trailingIcon = EntryIcon.from(fields, "trailing_")
    val trailingText = fields.stringValue("trailing_text").take(TRAILING_TEXT_LIMIT).ifBlank { null }
    val trailingTone = Tone.from(fields["trailing_tone"] ?: fields["tone"])
    val shape = briefCardShape(fields.stringValue("shape"))
    val drawsContent = fields.booleanValue("draws_content")
    val tap = fields["card_tap"]?.takeIf { it.isNotBlank() }
    val pageHeightDp = if (!fields.hasBriefPage()) null else {
        val defaultHeight = if (fields.hasExpanded()) 240 else 96
        (fields.integerOrNull("page_height") ?: fields.integerOrNull("exp_height") ?: defaultHeight).coerceIn(PANEL_HEIGHT_DP)
    }
}

internal class MediaAttachment(fields: IslandConfiguration) {
    val key = fields.stringValue("key").take(ITEM_KEY_LIMIT)
    val matchTitle = fields["match_title"]?.take(LONG_TEXT_LIMIT)
    val heightDp = (fields.integerOrNull("exp_height") ?: 72).coerceIn(ATTACHMENT_HEIGHT_DP)
    val beatMs = fields.finite("beat_ms")?.coerceIn(BEAT_MS)
    val beatOffsetMs = fields.finite("beat_offset_ms")
    val movingLights = !fields.isDisabled("moving_lights")

    private fun IslandConfiguration.finite(name: String) = this[name]?.toFloatOrNull()?.takeIf { it.isFinite() }
}

internal class IslandOption(fields: IslandConfiguration) {
    val key = fields.stringValue("key").take(64)
    val title = fields.fieldValueOrAlias("option", "title").ifBlank { fields.stringValue("key") }.take(OPTION_TITLE_LIMIT)
    val checked = fields.booleanValue("checked")
}
