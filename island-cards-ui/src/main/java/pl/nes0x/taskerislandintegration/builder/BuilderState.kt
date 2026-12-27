package pl.nes0x.taskerislandintegration.builder

import android.content.Context
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.ConfigurationJson
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.SurfaceButton
import pl.nes0x.islandkit.cards.configuration.SurfaceRow
import pl.nes0x.islandkit.cards.configuration.booleanValue
import pl.nes0x.islandkit.cards.configuration.builderLegacyAlias
import pl.nes0x.islandkit.cards.configuration.configurationMessage
import pl.nes0x.islandkit.cards.configuration.flagValue
import pl.nes0x.islandkit.cards.configuration.parseConfiguration
import pl.nes0x.islandkit.cards.configuration.validation.BuilderRules
import pl.nes0x.islandkit.cards.configuration.validation.ConfigurationValidator
import pl.nes0x.islandkit.cards.configuration.validation.ValidationIssue
import pl.nes0x.islandkit.cards.ui.R
import pl.nes0x.taskerislandintegration.builder.feedback.BuilderOperation
import pl.nes0x.taskerislandintegration.builder.feedback.BuilderOperationFeedback

open class BuilderState {
    var mode by mutableStateOf(CardKind.ITEM.wire)
    var step by mutableIntStateOf(0)
    var hapticsEnabled by mutableStateOf(false)
    var nativePresentationEnabled by mutableStateOf(false)
    // A provider targeting the original SDK can hide host-specific legacy extensions without
    // changing the shared schema or discarding imported values.
    var legacyHostExtensionsEnabled by mutableStateOf(true)
    val values = mutableStateMapOf<String, String>()
    val buttons = mutableStateListOf<SurfaceButton>()
    val rows = mutableStateListOf<SurfaceRow>()

    fun setField(fieldName: String, fieldValue: String) {
        if (fieldValue.isEmpty()) values.remove(fieldName) else values[fieldName] = fieldValue
        if (mode == CardKind.ITEM.wire && fieldValue.flagValue() == true) {
            val other = when (fieldName) {
                "peek" -> "expand"
                "expand" -> "peek"
                else -> return
            }
            // Only replace an explicit choice, never a Tasker variable.
            if (values.booleanValue(other)) values[other] = "false"
        }
    }

    fun setVisibleField(key: String, value: String) {
        setField(key, value)
        builderLegacyAlias(mode, key)?.let(values::remove)
    }

    val operationFeedback = mutableStateMapOf<BuilderOperation, BuilderOperationFeedback>()
    private var feedbackSequence = 0L

    fun report(
        operation: BuilderOperation,
        messages: List<String>,
        attention: Boolean = false,
    ) {
        operationFeedback[operation] = BuilderOperationFeedback(++feedbackSequence, messages, attention)
    }

    fun clearFeedback(operation: BuilderOperation) {
        operationFeedback.remove(operation)
    }

    var testResult by mutableStateOf<BuilderOperationFeedback?>(null)
        private set

    fun reportTest(context: Context, messages: List<String>?, attention: Boolean) {
        testResult = messages?.let { BuilderOperationFeedback(++feedbackSequence, it, attention) }
        if (messages == null) report(BuilderOperation.TEST, listOf(context.getString(R.string.review_failed)), attention = true)
        else clearFeedback(BuilderOperation.TEST)
    }

    var activeDialog by mutableStateOf<BuilderDialog>(BuilderDialog.Closed)
    var dialog: String
        get() = activeDialog.wire
        set(value) { activeDialog = BuilderDialog.fromWire(value) }
    var rejectedSource by mutableStateOf<String?>(null)
        private set
    var editingJson by mutableStateOf<String?>(null)
    var pendingFile by mutableStateOf("")
    var graphicalJson by mutableStateOf(false)
    var projectIdentifier by mutableStateOf<String?>(null)
    var portable by mutableStateOf(false)
    private var original by mutableStateOf(JSONObject())
    var unsupported by mutableStateOf<List<String>>(emptyList())
        private set

    fun restoreValues(jsonObject: JSONObject, unknown: List<String>, rejected: String?) {
        rejectedSource = rejected
        original = jsonObject
        values.putAll(parseConfiguration(jsonObject))
        unsupported = unknown
    }

    fun acknowledgeUnknown() { unsupported = emptyList() }

    fun openExisting(context: Context, previous: IslandConfiguration) {
        val source = ConfigurationJson.raw(previous - "token")
        runCatching { importJson(context, source) }.onFailure {
            reset(CardKind.ITEM.wire)
            rejectedSource = source
            editingJson = source
            activeDialog = BuilderDialog.Import
            unsupported = listOf(it.configurationMessage(context, R.string.builder_invalid_document))
        }
        previous["token"]?.let { values["token"] = it }
    }

    fun reset(newMode: String) {
        mode = newMode
        values.clear()
        buttons.clear()
        rows.clear()
        rejectedSource = null
        projectIdentifier = null
        portable = false
        original = JSONObject()
        unsupported = emptyList()
    }

    fun draft() = draftFields(values, buttons, rows)

    // Snapshot reads invalidate this only on a field, list or mode change.
    private val currentRules by derivedStateOf { BuilderRules(mode, draft(), nativePresentationEnabled) }
    fun rules() = currentRules
    fun buildConfiguration(): IslandConfiguration = rules().payload()
    fun errors(context: Context, rules: BuilderRules = rules()): List<String> =
        issues(context, rules).map { it.message }

    fun issues(context: Context, rules: BuilderRules = rules()): List<ValidationIssue> = buildList {
        addAll(ConfigurationValidator(rules, context, runtime = false).issues())
        if (rules.surface && buttons.any { it.label.isBlank() }) add(ValidationIssue(context.getString(R.string.inline_enter_button_labels_94db1118)))
        if (rules.surface && rows.any { it.label.isBlank() }) add(ValidationIssue(context.getString(R.string.inline_enter_row_labels_f4c628a6)))
    }

    fun json(configuration: IslandConfiguration = buildConfiguration()) = ConfigurationJson.encode(configuration, original)

    fun importJson(context: Context, text: String, acceptUnknown: Boolean = false) =
        applyImport(DraftImport.parse(context, text, acceptUnknown, nativePresentationEnabled))

    fun applyImport(draft: DraftImport) {
        reset(draft.mode)
        portable = legacyHostExtensionsEnabled && draft.values.keys.any { it in EXTENDED_FIELDS }
        original = draft.original
        unsupported = draft.unknown
        values.putAll(draft.values)
        buttons.addAll(draft.buttons)
        rows.addAll(draft.rows)
    }

    fun load(context: Context, text: String): String = try {
        importJson(context, text, acceptUnknown = true)
        if (unsupported.isEmpty()) context.getString(R.string.inline_loaded_b73f304a) else
            context.getString(R.string.inline_skipped_fields_5f56df1f) + " · " + unsupported.joinToString()
    } catch (exception: Exception) {
        exception.configurationMessage(context, R.string.builder_invalid_document)
    }

}
