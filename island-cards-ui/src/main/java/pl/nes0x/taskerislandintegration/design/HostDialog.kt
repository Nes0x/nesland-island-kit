package pl.nes0x.taskerislandintegration.design

import androidx.annotation.StringRes
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import pl.nes0x.taskerislandintegration.design.hostStringResource as stringResource
import pl.nes0x.islandkit.cards.ui.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

/** Optional client presentation without changing the existing dialog's state or callbacks. */
data class HostDialogRequest(
    val onDismissRequest: () -> Unit,
    val title: @Composable () -> Unit,
    val confirmButton: @Composable () -> Unit,
    val text: (@Composable () -> Unit)?,
    val dismissButton: (@Composable () -> Unit)?,
    val contentOwnsScroll: Boolean,
    val informational: Boolean,
)

val LocalHostDialog = compositionLocalOf<(@Composable (HostDialogRequest) -> Unit)?> { null }

@Composable
internal fun HostDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    text: (@Composable () -> Unit)? = null,
    dismissButton: (@Composable () -> Unit)? = null,
    contentOwnsScroll: Boolean = false,
    informational: Boolean = false,
) {
    val renderer = LocalHostDialog.current
    if (renderer == null) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = title,
            confirmButton = confirmButton,
            text = text,
            dismissButton = dismissButton,
        )
    } else {
        renderer(HostDialogRequest(
            onDismissRequest, title, confirmButton, text, dismissButton, contentOwnsScroll, informational,
        ))
    }
}

@Composable
fun ConfirmationDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    HostDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message, Modifier.verticalScroll(rememberScrollState())) },
        contentOwnsScroll = true,
        confirmButton = { Button(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { HostTextButton(R.string.main_cancel, onClick = onDismiss) },
    )
}

/** Keep the package name outside editable text and preserve the original String overload. */
@Composable
fun ConfirmationDialog(
    @StringRes title: Int,
    @StringRes message: Int,
    @StringRes confirmLabel: Int,
    messagePrefix: String = "",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    HostDialog(
        onDismissRequest = onDismiss,
        title = { HostTranslatableText(title) },
        text = {
            HostTranslatableText(
                message, Modifier.verticalScroll(rememberScrollState()),
                displayText = messagePrefix + stringResource(message),
            )
        },
        contentOwnsScroll = true,
        confirmButton = { HostButton(confirmLabel, onClick = onConfirm) },
        dismissButton = { HostTextButton(R.string.main_cancel, onClick = onDismiss) },
    )
}
