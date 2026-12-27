package pl.nes0x.taskerislandintegration.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import pl.nes0x.islandkit.cards.ui.R

enum class PluginGlyph(val wire: String, val drawable: Int, val section: Boolean = false) {
    ITEM("item", R.drawable.ic_plugin_item),
    BRIEF("brief", R.drawable.ic_plugin_brief),
    ATTACH("attach", R.drawable.ic_plugin_attach),
    OPTION("option", R.drawable.ic_plugin_option),
    ACTION("action", R.drawable.ic_plugin_action, section = true),
    QUERY("query", R.drawable.ic_plugin_query, section = true),
    EVENT("event", R.drawable.ic_plugin_event, section = true),
    EXPAND("expand", R.drawable.ic_plugin_expand),
    COLLAPSE("collapse", R.drawable.ic_plugin_collapse),
    PEEK("peek", R.drawable.ic_plugin_peek, section = true),
    REMOVE("remove", R.drawable.ic_plugin_remove),
    CLEAR("clear", R.drawable.ic_plugin_clear),
    BATCH("batch", R.drawable.ic_plugin_batch),
    JSON("json", R.drawable.ic_plugin_json, section = true),
    INSTALLED("installed", R.drawable.ic_plugin_installed),
    CONNECTED("connected", R.drawable.ic_plugin_connected),
    VERSION("version", R.drawable.ic_plugin_version),
    FORK("fork", R.drawable.ic_plugin_fork),
    ACTIVE("active", R.drawable.ic_plugin_active),
    ITEMS("items", R.drawable.ic_plugin_items, section = true),
    TAP("tap", R.drawable.ic_plugin_tap, section = true),
    LONG("long", R.drawable.ic_plugin_long),
    BACKGROUND("background", R.drawable.ic_plugin_background),
    OPEN("open", R.drawable.ic_plugin_open),
    BUTTON("button", R.drawable.ic_plugin_button, section = true),
    INPUT("input", R.drawable.ic_plugin_input, section = true),
    PAGE("page", R.drawable.ic_plugin_page, section = true),
    DISMISS("dismiss", R.drawable.ic_plugin_dismiss),
    TIME("time", R.drawable.ic_plugin_time),
    EXPIRE("expire", R.drawable.ic_plugin_expire),
    REFRESH("refresh", R.drawable.ic_plugin_refresh, section = true),
    IGNORE("ignore", R.drawable.ic_plugin_ignore),
    KEY("key", R.drawable.ic_plugin_key),
    SAVE("save", R.drawable.ic_plugin_save),
    HISTORY("history", R.drawable.ic_plugin_history),
    ;

    companion object {
        private val byWire = entries.associateBy { it.wire }
        fun fromWire(value: String): PluginGlyph? = byWire[value]
    }
}

@Composable
fun DesignIcon(name: String, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.primary) {
    if (name == "info" || name == "warning") {
        BuilderIcon(name, modifier, tint)
        return
    }
    val resource = (PluginGlyph.fromWire(name) ?: PluginGlyph.ACTION).drawable
    Icon(painterResource(resource), contentDescription = null, modifier = modifier.size(24.dp), tint = tint)
}

@Composable
internal fun SectionIcon(name: String, modifier: Modifier = Modifier) {
    if (PluginGlyph.fromWire(name)?.section == true) DesignIcon(name, modifier) else BuilderIcon(name, modifier)
}

@Composable
fun BuilderIcon(kind: String, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.primary) {
    val color = tint
    Canvas(modifier.size(24.dp)) {
        val scale = size.width / 24f
        val stroke = Stroke(width = 1.8f * scale)
        fun p(x: Float, y: Float) = Offset(x * scale, y * scale)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(color, p(x1, y1), p(x2, y2), stroke.width)
        fun rect(x: Float, y: Float, w: Float, h: Float, r: Float = 2f) =
            drawRoundRect(color, p(x, y), Size(w * scale, h * scale), CornerRadius(r * scale), style = stroke)
        when (kind) {
            PluginGlyph.ITEM.wire -> { rect(2f, 7f, 20f, 10f, 5f); drawCircle(color, 1.5f * scale, p(7f, 12f)); line(11f, 12f, 17f, 12f) }
            PluginGlyph.BRIEF.wire -> { rect(4f, 3f, 16f, 18f); line(8f, 8f, 16f, 8f); line(8f, 12f, 16f, 12f); line(8f, 16f, 13f, 16f) }
            PluginGlyph.ATTACH.wire -> { line(9f, 18f, 9f, 5f); line(9f, 5f, 19f, 3f); line(19f, 3f, 19f, 16f); drawCircle(color, 3f * scale, p(6f, 18f)); drawCircle(color, 3f * scale, p(16f, 16f)) }
            PluginGlyph.OPTION.wire -> { rect(2f, 6f, 20f, 12f, 6f); drawCircle(color, 3.5f * scale, p(16f, 12f)) }
            PluginGlyph.ACTION.wire -> { line(4f, 12f, 20f, 12f); line(14f, 6f, 20f, 12f); line(14f, 18f, 20f, 12f) }
            "shape" -> { rect(2f, 4f, 20f, 6f, 1.5f); rect(2f, 13f, 9f, 9f, 1.5f); rect(13f, 13f, 9f, 9f, 1.5f) }
            "text" -> { line(5f, 5f, 19f, 5f); line(12f, 5f, 12f, 19f); line(8f, 19f, 16f, 19f) }
            "image" -> { rect(3f, 4f, 18f, 16f); drawCircle(color, 1.4f * scale, p(8f, 9f)); line(4f, 18f, 13f, 10f); line(13f, 10f, 20f, 16f) }
            "appearance" -> { drawCircle(color, 8f * scale, p(12f, 12f), style = stroke); drawCircle(color, 2f * scale, p(12f, 12f)); line(12f, 2f, 12f, 6f) }
            "warning" -> { line(12f, 3f, 22f, 20f); line(22f, 20f, 2f, 20f); line(2f, 20f, 12f, 3f); line(12f, 9f, 12f, 13f); drawCircle(color, scale, p(12f, 16f)) }
            "info" -> { drawCircle(color, 9f * scale, p(12f, 12f), style = stroke); drawCircle(color, scale, p(12f, 8f)); line(12f, 11f, 12f, 17f) }
            "time" -> { drawCircle(color, 9f * scale, p(12f, 12f), style = stroke); line(12f, 6f, 12f, 12f); line(12f, 12f, 16f, 15f) }
            "gesture" -> { drawCircle(color, 5f * scale, p(12f, 8f), style = stroke); line(12f, 8f, 12f, 21f); line(12f, 21f, 19f, 15f) }
            "settings" -> { for ((y, x) in listOf(6f to 9f, 12f to 15f, 18f to 10f)) { line(3f, y, 21f, y); drawCircle(color, 2.4f * scale, p(x, y)) } }
            else -> { rect(4f, 4f, 16f, 16f); line(8f, 9f, 16f, 9f); line(8f, 14f, 16f, 14f) }
        }
    }
}

internal fun commandIcon(action: String): String = when (action) {
    "remove", "clear", "expand", "collapse", "dismiss", "peek", "batch" -> action
    "keep_alive" -> "time"
    "republish" -> "refresh"
    "open_app", "open" -> "open"
    "callback", "tasker" -> "event"
    "ignore", "none" -> "ignore"
    else -> PluginGlyph.ACTION.wire
}
