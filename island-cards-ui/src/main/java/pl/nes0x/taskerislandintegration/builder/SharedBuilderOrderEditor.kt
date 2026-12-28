package pl.nes0x.taskerislandintegration.builder

import pl.nes0x.taskerislandintegration.design.hostTranslationEditTarget
import pl.nes0x.taskerislandintegration.design.HostTextButton
import pl.nes0x.taskerislandintegration.design.HostButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import pl.nes0x.taskerislandintegration.design.HostTranslatableText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import pl.nes0x.taskerislandintegration.design.hostStringResource as stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import pl.nes0x.islandkit.cards.ui.R
import android.view.HapticFeedbackConstants
import sh.calvin.reorderable.ReorderableColumn

/** The same draggable handles as Island source and overview ordering, with a staged draft. */
@Composable
fun SharedBuilderOrderEditor(
    request: BuilderOrderRequest,
    onHaptic: (() -> Unit)? = null,
    backHandler: @Composable (Boolean, () -> Unit) -> Unit = { enabled, cancel -> BackHandler(enabled, cancel) },
): Boolean {
    val view = LocalView.current
    fun haptic() {
        if (onHaptic != null) onHaptic() else view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }
    var editing by remember(request.revision) { mutableStateOf(false) }
    var order by remember(request.revision) { mutableStateOf(request.labels.indices.toList()) }
    fun cancel() {
        order = request.labels.indices.toList()
        editing = false
    }
    backHandler(editing, ::cancel)

    if (!editing) {
        Button(
            modifier = Modifier.hostTranslationEditTarget(R.string.builder_change_order),
            onClick = {
                haptic()
                order = request.labels.indices.toList()
                editing = true
            },
        ) {
            Icon(painterResource(R.drawable.builder_swap_vert_24), contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.builder_change_order))
        }
        return false
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HostTranslatableText(stringResId = R.string.builder_drag_order_hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(modifier = Modifier.clip(RoundedCornerShape(24.dp)), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            ReorderableColumn(
                list = order,
                onSettle = { from, to ->
                    if (from in order.indices && to in order.indices && from != to) {
                        order = order.toMutableList().apply { add(to, removeAt(from)) }
                    }
                },
                verticalArrangement = Arrangement.spacedBy(2.dp),
                onMove = { haptic() },
            ) { index, originalIndex, _ ->
                key(originalIndex) {
                    ReorderableItem {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                (index + 1).toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                request.labels[originalIndex].ifBlank {
                                    stringResource(R.string.builder_order_unnamed_item, originalIndex + 1)
                                },
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            IconButton(modifier = Modifier.draggableHandle().testTag("builder_order_handle_$originalIndex"), onClick = {}) {
                                Icon(
                                    painterResource(R.drawable.builder_drag_handle_24),
                                    contentDescription = stringResource(R.string.builder_drag_reorder),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HostButton(R.string.builder_order_save, onClick = {
                val updated = order
                cancel()
                request.onApply(updated)
            })
            HostTextButton(R.string.main_cancel, onClick = ::cancel)
        }
    }
    return true
}
