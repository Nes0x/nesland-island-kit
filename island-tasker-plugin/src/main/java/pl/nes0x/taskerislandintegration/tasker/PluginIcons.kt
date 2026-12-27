package pl.nes0x.taskerislandintegration.tasker

import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import pl.nes0x.taskerislandintegration.design.DesignIcon
import pl.nes0x.taskerislandintegration.design.PluginGlyph
import pl.nes0x.islandkit.cards.configuration.CardEvent

// Share vector assets between Tasker discovery and Compose; adjacent labels provide accessibility.
@Composable
fun PluginIcon(name: String, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.primary) {
    DesignIcon(name, modifier, tint)
}

fun blockIcon(block: TaskerBlock): String = when (block) {
    TaskerBlock.IslandAction -> PluginGlyph.ACTION
    TaskerBlock.IslandQuery -> PluginGlyph.QUERY
    TaskerBlock.Json -> PluginGlyph.JSON
    TaskerBlock.AnyEvent -> PluginGlyph.EVENT
    TaskerBlock.InstalledState -> PluginGlyph.INSTALLED
    TaskerBlock.ConnectedState -> PluginGlyph.CONNECTED
    TaskerBlock.ForkState -> PluginGlyph.FORK
    TaskerBlock.ActiveState -> PluginGlyph.ACTIVE
}.wire

fun eventIcon(gesture: String): String = when (CardEvent.fromWire(gesture)) {
    CardEvent.TAP -> PluginGlyph.TAP
    CardEvent.CARD_TAP -> PluginGlyph.TAP
    CardEvent.LONG_PRESS -> PluginGlyph.LONG
    CardEvent.BACKGROUND_TAP -> PluginGlyph.BACKGROUND
    CardEvent.OPEN -> PluginGlyph.OPEN
    CardEvent.BUTTON -> PluginGlyph.BUTTON
    CardEvent.INPUT -> PluginGlyph.INPUT
    CardEvent.PAGE -> PluginGlyph.PAGE
    CardEvent.OPTION -> PluginGlyph.OPTION
    CardEvent.SHOWN -> PluginGlyph.EXPAND
    CardEvent.HIDDEN -> PluginGlyph.COLLAPSE
    CardEvent.DISMISS -> PluginGlyph.DISMISS
    CardEvent.TIMEOUT -> PluginGlyph.TIME
    CardEvent.EXPIRE -> PluginGlyph.EXPIRE
    CardEvent.ANY, null -> PluginGlyph.EVENT
}.wire

