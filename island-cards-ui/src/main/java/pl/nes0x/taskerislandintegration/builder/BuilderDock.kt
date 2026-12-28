package pl.nes0x.taskerislandintegration.builder

import pl.nes0x.taskerislandintegration.design.HostTranslatableText
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import pl.nes0x.taskerislandintegration.design.hostStringResource as stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pl.nes0x.islandkit.cards.ui.R
import pl.nes0x.taskerislandintegration.design.DockedNavigationRow
import pl.nes0x.taskerislandintegration.design.DockedNavigationSurface

@Composable
fun BuilderDock(
    canGoBack: Boolean,
    nextLabel: String = "",
    nextEnabled: Boolean,
    onExit: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onTest: (() -> Unit)? = null,
    testEnabled: Boolean = true,
    testDescription: String = stringResource(R.string.builder_test),
    nextLabelRes: Int? = null,
) {
    DockedNavigationSurface(Modifier.testTag("builder_footer")) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val compact = maxWidth < 320.dp || LocalDensity.current.fontScale > 1.2f
            DockedNavigationRow {
                IconButton(onClick = onExit, modifier = Modifier.size(48.dp)) {
                    Icon(
                        painterResource(R.drawable.builder_close_24), stringResource(R.string.builder_exit),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (canGoBack) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            painterResource(R.drawable.builder_arrow_back_24), stringResource(R.string.builder_back),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (onTest != null) {
                    FilledTonalButton(
                        onClick = onTest,
                        enabled = testEnabled,
                        modifier = Modifier.height(48.dp).widthIn(min = 48.dp).testTag("builder_test"),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Icon(painterResource(R.drawable.builder_play_arrow_24), testDescription, Modifier.size(18.dp))
                        if (!compact) {
                            Spacer(Modifier.width(4.dp))
                            HostTranslatableText(R.string.builder_test_short, style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
                Button(
                    onClick = onNext,
                    enabled = nextEnabled,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("builder_next"),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    if (nextLabelRes != null) HostTranslatableText(
                        nextLabelRes, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    ) else Text(
                        nextLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
