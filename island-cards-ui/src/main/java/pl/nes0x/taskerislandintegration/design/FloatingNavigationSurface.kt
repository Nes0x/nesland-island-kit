package pl.nes0x.taskerislandintegration.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

val FloatingNavigationMaxWidth = 480.dp

@Composable
fun FloatingNavigationSurface(
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.widthIn(max = FloatingNavigationMaxWidth).fillMaxWidth(),
        shape = shape,
        color = colors.surfaceContainerHigh,
        border = BorderStroke(1.dp, colors.outlineVariant),
        shadowElevation = 4.dp,
        content = content,
    )
}

object DockDimensions {
    val SideMargin = 24.dp
    val Corner = 24.dp
    val ItemHeight = 60.dp
}

@Composable
fun DockedNavigationSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    NavigationDock(surfaceModifier = modifier) { content() }
}

@Composable
fun NavigationDock(
    modifier: Modifier = Modifier,
    surfaceModifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxWidth().padding(horizontal = DockDimensions.SideMargin)) {
        Surface(
            modifier = surfaceModifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = DockDimensions.Corner, topEnd = DockDimensions.Corner),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 3.dp,
            shadowElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().windowInsetsPadding(
                    WindowInsets.navigationBars.union(WindowInsets.displayCutout).union(WindowInsets.ime)
                        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                ),
                content = content,
            )
        }
    }
}

@Composable
fun DockedNavigationRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = DockDimensions.ItemHeight)
            .padding(horizontal = 5.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
