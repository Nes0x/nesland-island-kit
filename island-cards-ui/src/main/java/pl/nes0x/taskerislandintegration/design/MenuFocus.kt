package pl.nes0x.taskerislandintegration.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha

class MenuFocusState {
    var activeId by mutableStateOf<Any?>(null)
}

val LocalMenuFocusState = compositionLocalOf { MenuFocusState() }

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
    val target = if (dim) 0.5f else 1f
    val opacity = if (LocalAppMotionEnabled.current) {
        animateFloatAsState(target, tween(180), label = "menu_focus_alpha").value
    } else target
    return if (opacity < 1f) alpha(opacity) else this
}
