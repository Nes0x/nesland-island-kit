package pl.nes0x.taskerislandintegration.translation

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import pl.nes0x.taskerislandintegration.design.HostBuilderContextAction
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import pl.nes0x.taskerislandintegration.design.HostDialog
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import pl.nes0x.taskerislandintegration.design.hostStringResource as stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pl.nes0x.islandkit.cards.ui.R

/** Exact typed Builder resource, shared in the host menu alongside the ordinary contextual actions. */
@Composable
fun translationContextAction(
    id: Int,
    title: Int = R.string.local_translation_edit,
    icon: Int = R.drawable.rounded_translate_24,
): HostBuilderContextAction? {
    val context = LocalContext.current
    val store = TranslationStore.get(context)
    if (!store.editing || !TranslationEditorRequests.canOpen(context) || store.resourceKey(context, id) == null) return null
    return HostBuilderContextAction(
        title = stringResource(title),
        onClick = { TranslationEditorRequests.open(context, id) },
        icon = { Icon(painterResource(icon), contentDescription = null) },
    )
}

/** Mount once inside the application's theme. Editor requests carry an exact string resource ID. */
@Composable
internal fun TranslationEditorHost() {
    val context = LocalContext.current
    val id = TranslationEditorRequests.target(context) ?: return
    val store = TranslationStore.get(context)
    if (!store.editing) return
    key(id) { TranslationEditor(id) { TranslationEditorRequests.dismiss(context) } }
}

@Composable
private fun TranslationEditor(id: Int, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val store = TranslationStore.get(context)
    val locale = store.currentLocale(context)
    val source = remember(id) { store.bundled(context, id, "en") }
    var value by remember(id, locale) { mutableStateOf(store.editedValue(context, id, locale) ?: store.bundled(context, id, locale)) }
    val valid = TranslationFormat.isValid(source, value)
    HostDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(painterResource(R.drawable.rounded_translate_24), null, tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.local_translation_edit))
            }
        },
        text = { TranslationFields(source, value, { value = it }, valid) },
        confirmButton = {
            LocalTranslationStyle.current.primary(valid, false, { if (store.save(context, id, locale, value)) onDismiss() }) {
                Text(stringResource(R.string.local_translation_save))
            }
        },
        dismissButton = {
            TextButton(onClick = { store.reset(context, id, locale); onDismiss() }) { Text(stringResource(R.string.local_translation_reset)) }
        },
    )
}

@Composable
private fun TranslationFields(source: String, value: String, onChange: (String) -> Unit, valid: Boolean, onNext: (() -> Unit)? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TranslationFieldHeading(R.string.local_translation_english, R.drawable.rounded_language_24)
                Text(source, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyLarge)
            }
        }
        TranslationFieldHeading(R.string.local_translation_value, R.drawable.rounded_edit_24)
        val translationLabel = stringResource(R.string.local_translation_value)
        OutlinedTextField(
            value = value, onValueChange = { if (it.length <= 20000) onChange(it) },
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = translationLabel }.onPreviewKeyEvent { event ->
                if (onNext != null && !event.isShiftPressed && (event.key == Key.Enter || event.key == Key.NumPadEnter)) {
                    if (event.type == KeyEventType.KeyUp && valid) onNext()
                    true
                } else false
            },
            shape = RoundedCornerShape(16.dp),
            isError = !valid,
            supportingText = if (!valid) {{ Text(stringResource(R.string.local_translation_invalid)) }} else null,
            singleLine = onNext != null && !source.contains('\n') && !value.contains('\n'),
            keyboardOptions = KeyboardOptions(imeAction = if (onNext != null) ImeAction.Next else ImeAction.Default),
            keyboardActions = KeyboardActions(onNext = { if (valid) onNext?.invoke() }),
        )
    }
}

@Composable
private fun TranslationFieldHeading(labelRes: Int, iconRes: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(painterResource(iconRes), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(stringResource(labelRes), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun TranslationSettingsSheet(filePrefix: String, repository: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val store = TranslationStore.get(context)
    val locale = store.currentLocale(context)
    var sequential by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    val edits = store.localeEdits(locale)
    var exportLocale by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(locale) }
    val scope = rememberCoroutineScope()
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val contribution = store.exportContribution(context, exportLocale, repository)
            val success = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(contribution.toByteArray(Charsets.UTF_8))
                    true
                } ?: false }.getOrDefault(false)
            }
            Toast.makeText(context, if (success) R.string.local_translation_exported else R.string.local_translation_export_error, Toast.LENGTH_SHORT).show()
        }
    }
    if (sequential) {
        TranslationSequenceSheet(onDismiss = { sequential = false })
        return
    }
    LocalTranslationStyle.current.sheet(onDismiss) {
        Column(Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.local_translation_title), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.local_translation_summary))
            TranslationSwitch(R.string.local_translation_edit_mode, store.editing, store::setEditingEnabled)
            TranslationSwitch(R.string.local_translation_visible, store.showOverrides, store::setOverridesVisible)
            Text(stringResource(R.string.local_translation_count, edits.size))
            Button(modifier = Modifier.translationEditTarget(R.string.local_translation_sequential).fillMaxWidth(), onClick = { sequential = true }) { Text(stringResource(R.string.local_translation_sequential)) }
            OutlinedButton(modifier = Modifier.translationEditTarget(R.string.local_translation_export).fillMaxWidth(), enabled = edits.isNotEmpty(), onClick = { exportLocale = locale; exportLauncher.launch("$filePrefix-translations-$locale-${java.util.UUID.randomUUID().toString().take(8)}.json") }) {
                Text(stringResource(R.string.local_translation_export))
            }
            OutlinedButton(modifier = Modifier.translationEditTarget(R.string.local_translation_github).fillMaxWidth(), enabled = edits.isNotEmpty(), onClick = {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Nes0x/nesland-island-kit/tree/main/translations/contributions"))) }
                    .onFailure { Toast.makeText(context, R.string.local_translation_browser_error, Toast.LENGTH_SHORT).show() }
            }) { Text(stringResource(R.string.local_translation_github)) }
            Text(stringResource(R.string.local_translation_github_info), style = MaterialTheme.typography.bodySmall)
            TextButton(modifier = Modifier.translationEditTarget(R.string.local_translation_reset_all), enabled = edits.isNotEmpty(), onClick = { confirmReset = true }) { Text(stringResource(R.string.local_translation_reset_all)) }
        }
    }
    if (confirmReset) HostDialog(
        onDismissRequest = { confirmReset = false },
        title = { Text(stringResource(R.string.local_translation_reset_all)) },
        text = { Text(stringResource(R.string.local_translation_reset_confirm)) },
        confirmButton = {
            LocalTranslationStyle.current.primary(true, true, { store.resetLocale(locale); confirmReset = false }) { Text(stringResource(R.string.local_translation_reset)) }
        },
        dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(stringResource(android.R.string.cancel)) } },
    )
}

@Composable
private fun TranslationSwitch(@androidx.annotation.StringRes title: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().translationEditTarget(title), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(title), Modifier.weight(1f))
        LocalTranslationStyle.current.toggle(checked, onChange)
    }
}

@Composable
private fun TranslationSequenceSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val store = TranslationStore.get(context)
    val locale = store.currentLocale(context)
    val allEntries by produceState<List<TranslationEntry>?>(null, context, locale) {
        value = withContext(Dispatchers.IO) { store.catalog(context) }
    }
    var onlyMissing by remember(locale) { mutableStateOf(locale != "en" && locale != "pl") }
    val entries = remember(allEntries, onlyMissing) { allEntries?.let { list -> if (onlyMissing) list.filterNot { it.bundledInLocale } else list } }
    var index by remember(locale, onlyMissing) { mutableIntStateOf(0) }
    val entry = entries?.getOrNull(index)
    LocalTranslationStyle.current.sheet(onDismiss) {
        Column(Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.local_translation_sequential), style = MaterialTheme.typography.headlineSmall)
            TranslationSwitch(R.string.local_translation_missing_only, onlyMissing) { onlyMissing = it }
            if (entries == null) {
                CircularProgressIndicator()
            } else if (entry == null) {
                Text(stringResource(R.string.local_translation_complete))
                Button(onClick = onDismiss) { Text(stringResource(R.string.local_translation_done)) }
            } else key(entry.key, locale) {
                Text(stringResource(R.string.local_translation_progress, index + 1, entries.size))
                if (!entry.bundledInLocale) Text(stringResource(R.string.local_translation_missing_entry), color = MaterialTheme.colorScheme.primary)
                Text(entry.key, style = MaterialTheme.typography.labelSmall)
                Text(entry.sourcePath, style = MaterialTheme.typography.labelSmall)
                var value by remember { mutableStateOf(store.editedValue(context, entry.id, locale) ?: store.bundled(context, entry.id, locale)) }
                val valid = TranslationFormat.isValid(entry.english, value)
                val next = { if (store.save(context, entry.id, locale, value)) index++ }
                TranslationFields(entry.english, value, { value = it }, valid, next)
                Button(onClick = next, enabled = valid, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.local_translation_next)) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { index-- }, enabled = index > 0) { Text(stringResource(R.string.local_translation_previous)) }
                    TextButton(onClick = { index++ }) { Text(stringResource(R.string.local_translation_skip)) }
                    TextButton(onClick = { store.reset(context, entry.id, locale); value = store.bundled(context, entry.id, locale) }) { Text(stringResource(R.string.local_translation_reset)) }
                }
            }
        }
    }
}
