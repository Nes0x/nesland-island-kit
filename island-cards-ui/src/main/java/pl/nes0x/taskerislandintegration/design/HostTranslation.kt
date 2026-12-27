package pl.nes0x.taskerislandintegration.design

import androidx.annotation.StringRes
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

/** Optional host-local translations; the standalone companion keeps Android resources. */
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
) {
    Text(
        text = hostStringResource(stringResId),
        modifier = modifier.hostTranslationEditTarget(stringResId),
        color = color, fontSize = fontSize, fontStyle = fontStyle, fontWeight = fontWeight,
        fontFamily = fontFamily, letterSpacing = letterSpacing, textDecoration = textDecoration,
        textAlign = textAlign, lineHeight = lineHeight, overflow = overflow, softWrap = softWrap,
        maxLines = maxLines, minLines = minLines, onTextLayout = onTextLayout, style = style,
    )
}
