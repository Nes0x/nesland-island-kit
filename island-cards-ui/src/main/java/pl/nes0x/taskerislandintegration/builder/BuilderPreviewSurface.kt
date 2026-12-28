package pl.nes0x.taskerislandintegration.builder

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import pl.nes0x.taskerislandintegration.design.HostTranslatableText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import pl.nes0x.taskerislandintegration.design.hostStringResource as stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pl.nes0x.islandkit.cards.ui.R
import pl.nes0x.taskerislandintegration.builder.feedback.BuilderFeedback
import pl.nes0x.taskerislandintegration.builder.feedback.BuilderFeedbackButton
import pl.nes0x.taskerislandintegration.design.FloatingNavigationSurface
import pl.nes0x.taskerislandintegration.design.appExpansionMotion

/** Hosts supply the actual compact rendering, command action and interactive controls. */
@Composable
fun BuilderPreviewSurface(
    modifier: Modifier,
    hasPreview: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    feedback: BuilderFeedback,
    onFeedback: () -> Unit,
    compact: @Composable (Modifier) -> Unit,
    command: @Composable (Modifier) -> Unit = { Spacer(it) },
    details: @Composable () -> Unit,
) {
    FloatingNavigationSurface(modifier.testTag("builder_preview_panel"), shape = builderPanelShape) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (hasPreview) {
                    PreviewToggle(expanded, onToggle, Modifier.weight(1f), compact)
                } else {
                    command(Modifier.weight(1f))
                }
                BuilderFeedbackButton(feedback, onFeedback)
            }
            Box(Modifier.fillMaxWidth().appExpansionMotion()) {
                if (hasPreview && expanded) details()
            }
        }
    }
}

@Composable
private fun PreviewToggle(
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier,
    compact: @Composable (Modifier) -> Unit,
) {
    val label = stringResource(R.string.builder_preview)
    val action = stringResource(if (expanded) R.string.builder_collapse_preview else R.string.builder_expand_preview)
    val state = stringResource(if (expanded) R.string.builder_preview_expanded else R.string.builder_preview_collapsed)
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier.heightIn(min = 48.dp)
            .testTag("builder_inline_preview")
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClickLabel = action, role = Role.Button, onClick = onToggle)
            .semantics {
                stateDescription = state
                contentDescription = label
            }
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (expanded) {
            HostTranslatableText(R.string.builder_preview, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge,
                color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else {
            compact(Modifier.weight(1f))
        }
        Icon(
            painterResource(if (expanded) R.drawable.builder_keyboard_arrow_up_24 else R.drawable.builder_keyboard_arrow_down_24),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(20.dp),
        )
    }
}
