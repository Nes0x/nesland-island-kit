package pl.nes0x.taskerislandintegration.design

import androidx.annotation.StringRes
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

/** Optional local translations. Hosts that do not opt in keep ordinary Android resources. */
val LocalHostStringResolver = staticCompositionLocalOf<(@Composable (Int, Array<out Any>) -> String)?> { null }
val LocalHostTranslationTarget = staticCompositionLocalOf<(@Composable (Modifier, Int) -> Modifier)?> { null }

@Composable
fun hostStringResource(@StringRes id: Int, vararg formatArgs: Any): String {
    val resolver = LocalHostStringResolver.current
    return if (resolver == null) {
        if (formatArgs.isEmpty()) stringResource(id) else stringResource(id, *formatArgs)
    } else resolver(id, formatArgs)
}

@Composable
fun Modifier.hostTranslationEditTarget(@StringRes id: Int): Modifier =
    LocalHostTranslationTarget.current?.invoke(this, id) ?: this

/** A typed label keeps its source identity when the host enables translation editing. */
@Composable
fun HostTranslatableText(
    @StringRes stringResId: Int,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current,
    formatArgs: Array<out Any> = emptyArray(),
    linkKey: String? = null,
    displayText: String? = null,
) {
    val label = displayText ?: hostStringResource(stringResId, *formatArgs)
    val content: @Composable (Modifier) -> Unit = { target ->
        Text(
        text = label,
        modifier = target,
        color = color, fontSize = fontSize, fontStyle = fontStyle, fontWeight = fontWeight,
        fontFamily = fontFamily, letterSpacing = letterSpacing, textDecoration = textDecoration,
        textAlign = textAlign, lineHeight = lineHeight, overflow = overflow, softWrap = softWrap,
        maxLines = maxLines, minLines = minLines, onTextLayout = onTextLayout, style = style,
        )
    }
    HostActionTarget(stringResId, linkKey, modifier, content = content)
}

/** Host actions keep resource identity separate from link keys. */
data class HostBuilderContextAction(
    val title: String,
    val onClick: () -> Unit,
    val icon: (@Composable () -> Unit)? = null,
)

internal val LocalHostFieldKey = androidx.compose.runtime.compositionLocalOf<String?> { null }

val LocalHostBuilderContextActions = staticCompositionLocalOf<(@Composable (String?, Int) -> List<HostBuilderContextAction>)?> { null }

@Composable
fun hostBuilderContextActions(key: String?, @StringRes labelRes: Int): List<HostBuilderContextAction> =
    LocalHostBuilderContextActions.current?.invoke(LocalHostFieldKey.current ?: key, labelRes).orEmpty()

internal val LocalDescriptionAction =
    staticCompositionLocalOf<(@Composable (Int) -> HostBuilderContextAction?)?> { null }

/** Give the entire control one gesture and one menu. Put the returned modifier after clickable
 * or selectable and before padding. Children with their own editing gestures keep priority. */
@Composable
fun HostActionTarget(
    @StringRes labelRes: Int?,
    key: String? = null,
    modifier: Modifier = Modifier,
    @StringRes descriptionRes: Int? = null,
    onContextAction: () -> Unit = {},
    content: @Composable (Modifier) -> Unit,
) {
    if (labelRes == null) {
        content(modifier)
        return
    }
    val actions = hostBuilderContextActions(key, labelRes)
    val description = if (descriptionRes != null && descriptionRes != labelRes) {
        LocalDescriptionAction.current?.invoke(descriptionRes)
    } else null
    if (actions.isEmpty() && description == null) content(modifier.hostTranslationEditTarget(labelRes))
    else HostActionMenu(modifier, labelRes, key, if (description == null) actions else actions + description, onContextAction, content)
}

/** Append these actions to an existing menu, never install a second gesture on the same row. */
@Composable
fun HostBuilderContextMenuItems(actions: List<HostBuilderContextAction>, onDismiss: () -> Unit) {
    actions.forEach { action ->
        DropdownMenuItem(
            text = { Text(action.title) },
            leadingIcon = action.icon,
            onClick = { onDismiss(); action.onClick() },
        )
    }
}

/** The label owns only long-press; parent tap, switch and input gestures remain untouched. */
@Composable
fun HostBuilderLabel(
    @StringRes labelRes: Int,
    key: String? = null,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    HostTranslatableText(labelRes, modifier, style = style, color = color, maxLines = maxLines,
        overflow = overflow, linkKey = key)
}

/** Observe the down on Main. An Initial-pass down would be seen again as consumed
 * by an enclosing selectable during the same event, cancelling the hold immediately. */
@Composable
fun Modifier.labelLongPress(@StringRes labelRes: Int, key: String? = null, action: () -> Unit): Modifier {
    val currentAction by rememberUpdatedState(action)
    return pointerInput(labelRes, key) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val press = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
            press.consume()
            currentAction()
            // A held switch, chip or step must not also tap its parent on release.
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }.semantics { onLongClick { currentAction(); true } }
}

@Composable
private fun HostActionMenu(
    modifier: Modifier,
    labelRes: Int,
    key: String?,
    actions: List<HostBuilderContextAction>,
    onContextAction: () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    var menu by remember(labelRes, key) { mutableStateOf(false) }
    Box(modifier.contextMenuFocus(menu), propagateMinConstraints = true) {
        content(Modifier.labelLongPress(labelRes, key) { menu = true })
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            HostBuilderContextMenuItems(actions) { menu = false; onContextAction() }
        }
    }
}

/** One long-press target for the entire menu row, including its icons and padding. */
@Composable
fun HostDropdownMenuItem(
    @StringRes labelRes: Int?,
    onClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    fallbackLabel: String = "",
    key: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    HostActionTarget(labelRes, key, modifier, onContextAction = onDismiss) { target ->
        DropdownMenuItem(
            text = { Text(labelRes?.let { hostStringResource(it) } ?: fallbackLabel) },
            modifier = target,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            onClick = onClick,
        )
    }
}

@Composable
fun HostButton(
    @StringRes labelRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    HostActionTarget(labelRes, modifier = modifier) { target ->
        androidx.compose.material3.Button(onClick = onClick, enabled = enabled, modifier = target) {
            Text(hostStringResource(labelRes))
        }
    }
}

/** Keep a chip's translated label, context actions and press area together. */
@Composable
fun HostFilterChip(
    @StringRes labelRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    HostActionTarget(labelRes) { target ->
        androidx.compose.material3.FilterChip(
            selected = selected,
            onClick = onClick,
            enabled = enabled,
            modifier = target,
            label = { Text(hostStringResource(labelRes)) },
        )
    }
}

/** A button's whole hit area owns its translation menu, not just its text glyphs. */
@Composable
fun HostOutlinedButton(
    @StringRes labelRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    key: String? = null,
    leadingContent: (@Composable RowScope.() -> Unit)? = null,
) {
    HostActionTarget(labelRes, key, modifier) { target ->
        androidx.compose.material3.OutlinedButton(onClick = onClick, enabled = enabled, modifier = target) {
            leadingContent?.invoke(this)
            Text(hostStringResource(labelRes))
        }
    }
}

/** Text actions use the same whole-control menu, without a second gesture on the label. */
@Composable
fun HostTextButton(
    @StringRes labelRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    key: String? = null,
) {
    HostActionTarget(labelRes, key, modifier) { target ->
        androidx.compose.material3.TextButton(onClick = onClick, enabled = enabled, modifier = target) {
            Text(hostStringResource(labelRes))
        }
    }
}
