package pl.nes0x.taskerislandintegration.builder

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

/** An optional host-specific list reorder editor. Orders always use original item indices. */
data class BuilderOrderRequest(
    val labels: List<String>,
    val revision: Any,
    val onApply: (List<Int>) -> Unit,
)

/** Returns true while the host is editing order, so the original item fields stay out of the way. */
val LocalBuilderOrderEditor = compositionLocalOf<(@Composable (BuilderOrderRequest) -> Boolean)?> { null }

@Composable
internal fun BuilderOrderControl(labels: List<String>, revision: Any, onApply: (List<Int>) -> Unit): Boolean {
    if (labels.size < 2) return false
    val request = BuilderOrderRequest(labels, revision) { order ->
        if (order.size == labels.size && order.toSet() == labels.indices.toSet()) onApply(order)
    }
    return LocalBuilderOrderEditor.current?.invoke(request) ?: SharedBuilderOrderEditor(request)
}
