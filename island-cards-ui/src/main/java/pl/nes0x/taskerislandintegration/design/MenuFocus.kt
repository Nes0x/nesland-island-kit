package pl.nes0x.taskerislandintegration.design

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp

class MenuFocusState {
    var activeId by mutableStateOf<Any?>(null)
}

val LocalMenuFocusState = compositionLocalOf { MenuFocusState() }
val LocalMenuFocusBlur = staticCompositionLocalOf { 0.dp }

/** Focus one control, not a string label shared by unrelated controls. */
@Composable
fun Modifier.contextMenuFocus(open: Boolean): Modifier {
    val state = LocalMenuFocusState.current
    val token = remember { Any() }
    DisposableEffect(state, token, open) {
        if (open) state.activeId = token
        onDispose { if (state.activeId === token) state.activeId = null }
    }
    val dim = state.activeId != null && state.activeId !== token
    val alpha by animateFloatAsState(if (dim) 0.5f else 1f, tween(500), label = "menu_focus_alpha")
    val blur by animateDpAsState(if (dim) LocalMenuFocusBlur.current else 0.dp, tween(500), label = "menu_focus_blur")
    return this.then(if (alpha < 1f) Modifier.alpha(alpha) else Modifier)
        .then(if (blur > 0.dp) Modifier.blur(blur) else Modifier)
}
