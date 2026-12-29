package pl.nes0x.taskerislandintegration.translation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import pl.nes0x.taskerislandintegration.design.contextMenuFocus
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.Modifier
import pl.nes0x.taskerislandintegration.design.labelLongPress
import pl.nes0x.taskerislandintegration.design.LanguageUtils
import android.os.LocaleList
import org.json.JSONObject
import java.util.Locale
import pl.nes0x.islandkit.cards.ui.R


internal data class TranslationEntry(val id: Int, val key: String, val english: String, val sourcePath: String, val bundledInLocale: Boolean)

class TranslationStore private constructor(context: Context) {
    private val preferences = context.getSharedPreferences(context.getString(R.string.island_translation_preferences), Context.MODE_PRIVATE)
    private val catalogContext = context.applicationContext
    private fun groupByLocale(values: Map<String, String>) = values.entries
        .groupBy({ it.key.substringBefore(':') }, { it.key.substringAfter(':') to it.value })
        .mapValues { it.value.toMap() }

    private val edits = mutableStateOf(groupByLocale(readEdits()))
    var editing by mutableStateOf(preferences.getBoolean("editing", false))
        private set
    var showOverrides by mutableStateOf(preferences.getBoolean("show_overrides", true))
        private set

    fun setEditingEnabled(value: Boolean) {
        preferences.edit().putBoolean("editing", value).apply()
        editing = value
        if (!value) TranslationEditorRequests.clear()
    }

    fun setOverridesVisible(value: Boolean) {
        preferences.edit().putBoolean("show_overrides", value).apply()
        showOverrides = value
    }

    private fun readEdits(): Map<String, String> = runCatching {
        val json = JSONObject(preferences.getString("edits", "{}") ?: "{}")
        json.keys().asSequence().associateWith { json.getString(it) }
    }.getOrDefault(emptyMap())

    private fun persist(newEdits: Map<String, String>, origins: JSONObject = readOrigins()) {
        // Keep the existing override keys and visibility preferences untouched.
        origins.keys().asSequence().toList().filterNot(newEdits::containsKey).forEach { origins.remove(it) }
        val json = JSONObject(newEdits)
        preferences.edit().putString("edits", json.toString()).putString("contribution_origins", origins.toString()).apply()
        edits.value = groupByLocale(newEdits)
    }

    private fun readOrigins(): JSONObject = runCatching {
        JSONObject(preferences.getString("contribution_origins", "{}") ?: "{}")
    }.getOrElse { JSONObject() }

    fun resourceKey(context: Context, @StringRes id: Int): String? = runCatching {
        context.resources.getResourceEntryName(id).takeIf { key ->
            context.resources.getResourcePackageName(id) == resourcePackage(context) && key in allowedKeys
        }
    }.getOrNull()

    private fun resourcePackage(context: Context): String = context.resources.getResourcePackageName(R.string.local_translation_title)

    private val allowedKeys by lazy {
        catalogContext.assets.open("translation_keys.txt").bufferedReader().useLines {
            it.filter(String::isNotBlank).associate { line -> line.substringBefore("|") to line.substringAfter("|") }
        }
    }

    private val localeCoverage by lazy {
        runCatching { catalogContext.assets.open("translation_coverage.txt").bufferedReader().useLines { lines ->
            lines.mapNotNull { line ->
                val locale = line.substringBefore('|')
                val key = line.substringAfter('|', "")
                if (locale.isBlank() || key.isBlank()) null else locale to key
            }.groupBy({ it.first }, { it.second }).mapValues { it.value.toSet() }
        } }.getOrDefault(emptyMap())
    }

    internal fun catalog(context: Context): List<TranslationEntry> {
        val english = localizedContext(context, "en")
        val locale = currentLocale(context)
        val covered = localeCoverage[locale].orEmpty()
        return allowedKeys.mapNotNull { (key, path) ->
            val id = context.resources.getIdentifier(key, "string", resourcePackage(context))
            if (id == 0) return@mapNotNull null
            runCatching { TranslationEntry(id, key, english.resources.getString(id), path, locale == "en" || key in covered) }.getOrNull()
        }.sortedBy(TranslationEntry::key)
    }

    fun editedValue(context: Context, @StringRes id: Int, locale: String): String? =
        resourceKey(context, id)?.let { edits.value[normalize(locale)]?.get(it) }

    fun currentLocale(context: Context): String = LanguageUtils.resolveSupportedLanguageTag(context.resources.configuration.locales[0]?.toLanguageTag())

    fun bundled(context: Context, @StringRes id: Int, locale: String): String =
        localizedContext(context, locale).resources.getString(id)

    private fun localizedContext(context: Context, locale: String): Context = context.createConfigurationContext(
        Configuration(context.resources.configuration).apply { setLocales(LocaleList(Locale.forLanguageTag(locale))) },
    )

    fun save(context: Context, @StringRes id: Int, locale: String, value: String): Boolean {
        val key = resourceKey(context, id) ?: return false
        if (!TranslationFormat.isValid(bundled(context, id, "en"), value)) return false
        val next = flattenedEdits().toMutableMap()
        val storageKey = storageKey(locale, key)
        val origins = readOrigins()
        val baseline = bundled(context, id, locale)
        if (value == baseline) {
            next.remove(storageKey)
            origins.remove(storageKey)
        } else {
            next[storageKey] = value
            origins.put(storageKey, JSONObject()
                .put("source", bundled(context, id, "en"))
                .put("baseline", baseline)
                .put("path", allowedKeys.getValue(key)))
        }
        persist(next, origins)
        return true
    }

    fun reset(context: Context, @StringRes id: Int, locale: String) {
        val key = resourceKey(context, id) ?: return
        persist(flattenedEdits() - storageKey(locale, key))
    }

    private fun flattenedEdits(): Map<String, String> = edits.value.flatMap { (locale, values) ->
        values.map { (key, value) -> storageKey(locale, key) to value }
    }.toMap()

    fun resetLocale(locale: String) = persist(flattenedEdits().filterKeys { !it.startsWith("${normalize(locale)}:") })

    fun localeEdits(locale: String): Map<String, String> = edits.value[normalize(locale)].orEmpty()

    fun exportXml(locale: String): String = TranslationFormat.toXml(localeEdits(locale).filterKeys { it in allowedKeys }, allowedKeys)

    /** Export only edited resource values, never application settings or user-created content. */
    fun exportContribution(context: Context, locale: String, repository: String): String {
        val origins = readOrigins()
        val entries = org.json.JSONArray()
        localeEdits(locale).toSortedMap().forEach { (key, value) ->
            val path = allowedKeys[key] ?: return@forEach
            val id = context.resources.getIdentifier(key, "string", resourcePackage(context))
            if (id == 0) return@forEach
            val source = bundled(context, id, "en")
            val baseline = bundled(context, id, locale)
            val origin = origins.optJSONObject(storageKey(locale, key))
            val reviewed = origin != null && origin.optString("source") == source &&
                origin.optString("baseline") == baseline && origin.optString("path") == path
            entries.put(JSONObject().put("key", key)
                .put("repository", if (path.startsWith("nesland-island-kit/")) "Nes0x/nesland-island-kit" else repository)
                .put("sourcePath", path.removePrefix("nesland-island-kit/"))
                .put("source", source).put("baseline", baseline)
                .put("translation", value).put("reviewRequired", !reviewed))
        }
        return JSONObject().put("schema", 1).put("app", repository)
            .put("locale", normalize(locale)).put("entries", entries).toString(2)
    }

    fun resolve(context: Context, @StringRes id: Int, vararg args: Any): String {
        // With several preferred languages Android can silently fill a missing label
        // from the second language. Use the same single locale as the editor preview.
        val resources = context.resources
        val multiple = resources.configuration.locales.size() > 1
        val fallback = {
            val source = if (multiple) primaryResources(context) else resources
            if (args.isEmpty()) source.getString(id) else source.getString(id, *args)
        }
        if (!showOverrides || edits.value.isEmpty()) return fallback()
        val locale = currentLocale(context)
        if (localeEdits(locale).isEmpty()) return fallback()
        val override = editedValue(context, id, locale) ?: return fallback()
        return if (args.isEmpty()) override else runCatching {
            String.format(Locale.forLanguageTag(locale), override, *args)
        }.getOrElse { fallback() }
    }

    private var primary: Pair<Configuration, android.content.res.Resources>? = null

    @Synchronized
    private fun primaryResources(context: Context): android.content.res.Resources {
        val config = context.resources.configuration
        primary?.let { if (it.first == config) return it.second }
        val single = Configuration(config).apply {
            setLocales(LocaleList(Locale.forLanguageTag(currentLocale(context))))
        }
        return catalogContext.createConfigurationContext(single).resources.also {
            primary = Configuration(config) to it
        }
    }

    companion object {
        @Volatile private var instance: TranslationStore? = null
        fun get(context: Context): TranslationStore {
            val app = context.applicationContext
            return instance?.takeIf { it.catalogContext === app } ?: synchronized(this) {
                instance?.takeIf { it.catalogContext === app } ?: TranslationStore(app).also { instance = it }
            }
        }
        internal fun normalize(locale: String): String = Locale.forLanguageTag(locale.replace('_', '-')).toLanguageTag()
        internal fun storageKey(locale: String, key: String): String = "${normalize(locale)}:$key"
    }
}

@Composable
fun translatedStringResource(@StringRes id: Int, vararg formatArgs: Any): String {
    val context = LocalContext.current
    // Observe locale changes as well as override state.
    LocalConfiguration.current
    return TranslationStore.get(context).resolve(context, id, *formatArgs)
}

@Composable
fun Modifier.translationEditTarget(@StringRes id: Int, onBeforeOpen: () -> Unit = {}): Modifier {
    val context = LocalContext.current
    val store = TranslationStore.get(context)
    if (!store.editing || !TranslationEditorRequests.canOpen(context) || store.resourceKey(context, id) == null) return this
    // Explicit, known resource only; ordinary taps and disabled-mode long presses remain unchanged.
    val owner = remember(id) { Any() }
    return contextMenuFocus(TranslationEditorRequests.focused(owner)).labelLongPress(id) {
        onBeforeOpen()
        TranslationEditorRequests.openFromControl(context, id, owner)
    }
}

object TranslationEditorRequests {
    private data class Request(val activity: java.lang.ref.WeakReference<Activity>, val id: Int, val control: Any?)
    private var request by mutableStateOf<Request?>(null)

    private fun activity(context: Context): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> if (context.baseContext === context) null else activity(context.baseContext)
        else -> null
    }

    fun canOpen(context: Context): Boolean = activity(context)?.let { !it.isFinishing && !it.isDestroyed } == true

    fun open(context: Context, @StringRes id: Int) = openFromControl(context, id, null)

    // Resource IDs can repeat in a list. Only focus the control that received the hold.
    internal fun focused(control: Any): Boolean = request?.control === control

    internal fun openFromControl(context: Context, @StringRes id: Int, control: Any?) {
        val owner = activity(context) ?: return
        if (owner.isFinishing || owner.isDestroyed || !TranslationStore.get(context).editing) return
        if (TranslationStore.get(context).resourceKey(context, id) == null) return
        request = Request(java.lang.ref.WeakReference(owner), id, control)
    }

    fun target(context: Context): Int? {
        val owner = activity(context) ?: return null
        return request?.takeIf { it.activity.get() === owner }?.id
    }

    fun clear() { request = null }

    fun dismiss(context: Context) {
        if (target(context) != null) request = null
    }
}
