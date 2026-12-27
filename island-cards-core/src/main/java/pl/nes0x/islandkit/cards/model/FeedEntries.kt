package pl.nes0x.islandkit.cards.model

import pl.nes0x.islandkit.cards.configuration.ATTACHMENT_HEIGHT_DP
import pl.nes0x.islandkit.cards.configuration.BEAT_MS
import pl.nes0x.islandkit.cards.configuration.ITEM_KEY_LIMIT
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.LONG_TEXT_LIMIT
import pl.nes0x.islandkit.cards.configuration.OPTION_TITLE_LIMIT
import pl.nes0x.islandkit.cards.configuration.PANEL_HEIGHT_DP
import pl.nes0x.islandkit.cards.configuration.SHORT_TEXT_LIMIT
import pl.nes0x.islandkit.cards.configuration.TRAILING_TEXT_LIMIT
import pl.nes0x.islandkit.cards.configuration.booleanValue
import pl.nes0x.islandkit.cards.configuration.briefCardShape
import pl.nes0x.islandkit.cards.configuration.displayPrefix
import pl.nes0x.islandkit.cards.configuration.fieldValueOrAlias
import pl.nes0x.islandkit.cards.configuration.hasBriefPage
import pl.nes0x.islandkit.cards.configuration.hasExpanded
import pl.nes0x.islandkit.cards.configuration.integerOrNull
import pl.nes0x.islandkit.cards.configuration.isDisabled
import pl.nes0x.islandkit.cards.configuration.stringValue

class BriefCard(fields: IslandConfiguration) {
    val key = fields.stringValue("key").take(ITEM_KEY_LIMIT)
    val title = fields.fieldValueOrAlias("brief", "title").displayPrefix(SHORT_TEXT_LIMIT)
    val subtitle = fields.stringValue("subtitle").displayPrefix(LONG_TEXT_LIMIT)
    val icon = EntryIcon.from(fields)
    val tone = Tone.from(fields["tone"])
    val trailingIcon = EntryIcon.from(fields, "trailing_")
    val trailingText = fields.stringValue("trailing_text").displayPrefix(TRAILING_TEXT_LIMIT).ifBlank { null }
    val trailingTone = Tone.from(fields["trailing_tone"] ?: fields["tone"])
    val shape = briefCardShape(fields.stringValue("shape"))
    val drawsContent = fields.booleanValue("draws_content")
    val tap = fields["card_tap"]?.takeIf { it.isNotBlank() }
    val pageHeightDp = if (!fields.hasBriefPage()) null else {
        val defaultHeight = if (fields.hasExpanded()) 240 else 96
        (fields.integerOrNull("page_height") ?: fields.integerOrNull("exp_height") ?: defaultHeight).coerceIn(PANEL_HEIGHT_DP)
    }
}

class MediaAttachment(fields: IslandConfiguration) {
    val key = fields.stringValue("key").take(ITEM_KEY_LIMIT)
    val matchTitle = fields["match_title"]?.displayPrefix(LONG_TEXT_LIMIT)
    val heightDp = (fields.integerOrNull("exp_height") ?: 72).coerceIn(ATTACHMENT_HEIGHT_DP)
    val beatMs = fields.finite("beat_ms")?.coerceIn(BEAT_MS)
    val beatOffsetMs = fields.finite("beat_offset_ms")
    val movingLights = !fields.isDisabled("moving_lights")

    private fun IslandConfiguration.finite(name: String) = this[name]?.toFloatOrNull()?.takeIf { it.isFinite() }
}

class IslandOption(fields: IslandConfiguration) {
    val key = fields.stringValue("key").take(64)
    val title = fields.fieldValueOrAlias("option", "title").ifBlank { fields.stringValue("key") }.displayPrefix(OPTION_TITLE_LIMIT)
    val checked = fields.booleanValue("checked")
}
