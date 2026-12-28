package pl.nes0x.taskerislandintegration.design

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import pl.nes0x.taskerislandintegration.design.hostStringResource as stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import pl.nes0x.islandkit.cards.ui.R

@Composable
fun HelpButton(title: String, detail: String, adjacent: Boolean = false, titleRes: Int? = null, detailRes: Int? = null, fieldKey: String? = null) {
    if (detail.isBlank()) return
    var open by rememberSaveable { mutableStateOf(false) }
    val description = stringResource(R.string.help_for, title)
    IconButton(onClick = { open = true }) {
        Box(
            modifier = if (adjacent) Modifier.fillMaxSize().padding(start = 6.dp) else Modifier,
            contentAlignment = if (adjacent) Alignment.CenterStart else Alignment.Center,
        ) {
            Text("?", Modifier.clearAndSetSemantics { contentDescription = description },
                color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        }
    }
    if (open) HostDialog(
        onDismissRequest = { open = false },
        contentOwnsScroll = true,
        informational = true,
        title = { if (titleRes != null) HostBuilderLabel(titleRes, fieldKey) else Text(title) },
        text = {
            SelectionContainer {
                val scroll = Modifier.verticalScroll(rememberScrollState())
                if (detailRes != null) HostBuilderLabel(detailRes, modifier = scroll) else Text(detail, scroll)
            }
        },
        confirmButton = {
            TextButton(onClick = { open = false }) { HostTranslatableText(R.string.inline_close_573daf18) }
        },
    )
}

@Composable
fun FieldTitle(label: String, help: String, labelRes: Int? = null, helpRes: Int? = null, fieldKey: String? = null, leadingIcon: (@Composable () -> Unit)? = null) {
    HostActionTarget(labelRes, fieldKey, descriptionRes = helpRes) { target ->
        Row(Modifier.fillMaxWidth().then(target), verticalAlignment = Alignment.CenterVertically) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(Modifier.width(8.dp))
            }
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
            HelpButton(label, help, titleRes = labelRes, detailRes = helpRes, fieldKey = fieldKey)
        }
    }
}

@Composable
fun SwitchRow(label: String, checked: Boolean, leadingIcon: (@Composable () -> Unit)? = null, onChange: (Boolean) -> Unit) =
    SwitchRowWithStatus(label, checked, leadingIcon = leadingIcon, onChange = onChange)

@Composable
fun SwitchRow(labelRes: Int, checked: Boolean, leadingIcon: (@Composable () -> Unit)? = null, onChange: (Boolean) -> Unit) =
    SwitchRowWithStatus(stringResource(labelRes), checked, leadingIcon = leadingIcon, labelRes = labelRes, onChange = onChange)

@Composable
internal fun SwitchRowWithStatus(
    label: String,
    checked: Boolean,
    status: String? = null,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    labelRes: Int? = null,
    fieldKey: String? = null,
    helpRes: Int? = null,
    onChange: (Boolean) -> Unit,
) {
    HostActionTarget(labelRes, fieldKey, descriptionRes = helpRes) { target ->
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
                .then(target),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            leadingIcon?.invoke()
            Column(Modifier.weight(1f)) {
                Text(label)
                if (status != null) Text(status, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked, onCheckedChange = null, enabled = enabled)
        }
    }
}
