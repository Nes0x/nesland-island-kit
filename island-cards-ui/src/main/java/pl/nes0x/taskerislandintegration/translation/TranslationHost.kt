package pl.nes0x.taskerislandintegration.translation

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import pl.nes0x.islandkit.cards.ui.R
import pl.nes0x.taskerislandintegration.design.LocalDescriptionAction
import pl.nes0x.taskerislandintegration.design.LocalMenuFocusState
import pl.nes0x.taskerislandintegration.design.MenuFocusState
import pl.nes0x.taskerislandintegration.design.HostBuilderContextAction
import pl.nes0x.taskerislandintegration.design.LocalHostBuilderContextActions
import pl.nes0x.taskerislandintegration.design.LocalHostStringResolver
import pl.nes0x.taskerislandintegration.design.LocalHostTranslationTarget

/** Apps may supply their existing surfaces. Editing, validation and storage are shared. */
@OptIn(ExperimentalMaterial3Api::class)
class TranslationStyle(
    val sheet: @Composable (() -> Unit, @Composable () -> Unit) -> Unit = { close, content ->
        ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            content()
        }
    },
    val toggle: @Composable (Boolean, (Boolean) -> Unit) -> Unit = { value, change ->
        Switch(checked = value, onCheckedChange = change)
    },
    val primary: @Composable (Boolean, Boolean, () -> Unit, @Composable () -> Unit) -> Unit =
        { enabled, destructive, click, label ->
            Button(onClick = click, enabled = enabled, colors = if (destructive) ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError,
            ) else ButtonDefaults.buttonColors()) { label() }
        },
)

internal val LocalTranslationStyle = staticCompositionLocalOf { TranslationStyle() }
private val LocalEditorInstalled = staticCompositionLocalOf { false }

/** Mount once per Activity, including the plug-in editor. Nested themes keep the active host menu. */
@Composable
fun TranslationHost(
    style: TranslationStyle = LocalTranslationStyle.current,
    content: @Composable () -> Unit,
) {
    val installed = LocalEditorInstalled.current
    val install = !installed && TranslationEditorRequests.canOpen(LocalContext.current)
    val existing = LocalHostBuilderContextActions.current
    val menuFocus = if (installed) LocalMenuFocusState.current else remember { MenuFocusState() }
    val actions: @Composable (String?, Int) -> List<HostBuilderContextAction> =
        { _, id -> listOfNotNull(translationContextAction(id)) }
    CompositionLocalProvider(
        LocalTranslationStyle provides style,
        LocalMenuFocusState provides menuFocus,
        LocalEditorInstalled provides (installed || install),
        LocalHostStringResolver provides { id, args -> translatedStringResource(id, *args) },
        LocalHostTranslationTarget provides { modifier, id -> modifier.translationEditTarget(id) },
        LocalHostBuilderContextActions provides (existing ?: actions),
        LocalDescriptionAction provides { id -> translationContextAction(id, R.string.translation_row_edit_description, R.drawable.rounded_edit_24) },
    ) {
        content()
        if (install) TranslationEditorHost()
    }
}
