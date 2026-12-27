package pl.nes0x.islandkit.cards.configuration

import android.content.Context
import com.google.gson.Strictness
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import java.io.StringReader
import org.json.JSONArray
import org.json.JSONObject
import pl.nes0x.islandkit.cards.core.R

object ConfigurationJson {
    const val ROWS_LIMIT = 64
    const val MAX_DOCUMENT_CHARS = 1_000_000
    private val wholeVariable = Regex("%[A-Za-z][A-Za-z0-9_]*%?")
    fun isVariable(value: String) = wholeVariable.matches(value.trim())
    const val MAX_NESTING = 32
    const val BATCH_LIMIT = 23
    const val CELL_LIMIT = 2
    const val PAGE_LIMIT = 8
    private val listLimits = mapOf(
        "entries" to BATCH_LIMIT, "exp_pages" to PAGE_LIMIT, "compact_cells" to CELL_LIMIT,
        "exp_buttons" to SurfaceButton.LIMIT, "exp_rows" to ROWS_LIMIT,
    )
    val lists get() = listLimits.keys
    fun listLimit(key: String) = listLimits.getValue(key)

    // Field arrays also come from legacy string extras. Keep Android's original array reader.
    fun array(text: String): JSONArray = JSONArray(text)

    fun objects(text: String): List<JSONObject> = array(text).let { array ->
        List(array.length(), array::getJSONObject)
    }

    fun objectList(entries: List<JSONObject>): String = if (entries.isEmpty()) "" else JSONArray(entries).toString()

    fun copy(data: JSONObject) = JSONObject(data, data.keys().asSequence().toList().toTypedArray())

    fun fields(data: JSONObject): IslandConfiguration = buildMap {
        data.keys().forEach { key -> put(key, if (data.isNull(key)) "" else data.get(key).toString()) }
    }

    // Storage must retain _exp and string values, including explicit clears and nested JSON text.
    fun stored(entries: List<IslandConfiguration>): String = JSONArray(entries.map { JSONObject(it) }).toString()
    fun restore(text: String): List<IslandConfiguration> {
        checkDocument(text)
        return objects(text).map(::fields)
    }
    fun raw(fields: IslandConfiguration): String = JSONObject(fields).toString()

    fun rows(rows: List<SurfaceRow>) = objectList(rows.map { row ->
        JSONObject(mapOf("label" to row.label, "value" to row.value))
    })

    fun buttons(buttons: List<SurfaceButton>) = objectList(buttons.map { button ->
        JSONObject(
            buildMap {
                put("label", button.label)
                put("id", button.identifier)
                put("actions", button.actions)
                put("value", button.value)
                if (button.haptic.isNotBlank()) put("haptic", button.haptic)
            },
        )
    })

    /** Retain the source type of a list when editing individual nested fields. */
    fun update(data: JSONObject, field: String, value: String?) {
        when {
            value == null -> data.remove(field)
            data.has(field) && data.optString(field) == value -> Unit
            data.opt(field) is JSONArray && value.trimStart().startsWith("[") -> {
                val list = try { array(value) } catch (_: org.json.JSONException) { null }
                data.put(field, list ?: value)
            }
            else -> data.put(field, value)
        }
    }

    /** Private envelopes are produced locally and may contain images beyond the import limit. */
    fun document(vararg fields: Pair<String, Any?>): String =
        JSONObject(fields.toMap().filterValues { it != null }).toString()

    fun readDocument(text: String) = JSONObject(text)

    private fun JSONObject.removePrivateFields(exclude: Set<String>) {
        remove("token")
        remove("_exp")
        exclude.forEach { remove(it) }
    }

    private fun JSONArray.removeEntryMetadata(exclude: Set<String> = emptySet()) {
        for (index in 0 until length()) optJSONObject(index)?.removePrivateFields(exclude)
    }

    /** Preserve legacy list strings and arbitrary user data in a freshly parsed document. */
    fun publicDocument(document: JSONObject) = publicDocument(document, emptySet())

    fun publicDocument(document: JSONObject, exclude: Set<String>): String {
        document.removePrivateFields(exclude)
        val entries = document.opt("entries")
        when {
            entries is JSONArray -> entries.removeEntryMetadata(exclude)
            entries is String && entries.trimStart().startsWith("[") -> {
                val list = array(entries)
                list.removeEntryMetadata(exclude)
                document.put("entries", list.toString())
            }
        }
        return document.toString()
    }

    // Validate before JSONObject can collapse duplicate fields (including escaped names).
    // A second "kind" or "action" must never change the scope of a reviewed command.
    private fun JsonReader.checkValue(remaining: Int) {
        when (peek()) {
            JsonToken.BEGIN_OBJECT -> {
                if (remaining <= 0) throw ConfigurationProblem(R.string.document_invalid)
                beginObject()
                val names = hashSetOf<String>()
                while (hasNext()) {
                    if (!names.add(nextName())) throw ConfigurationProblem(R.string.document_duplicate)
                    checkValue(remaining - 1)
                }
                endObject()
            }
            JsonToken.BEGIN_ARRAY -> {
                if (remaining <= 0) throw ConfigurationProblem(R.string.document_invalid)
                beginArray()
                while (hasNext()) checkValue(remaining - 1)
                endArray()
            }
            else -> skipValue()
        }
    }

    /** Call on bounded input before constructing a tree that would lose duplicate keys. */
    fun checkDocument(source: String, maxDepth: Int = MAX_NESTING) {
        JsonReader(StringReader(source)).use { reader ->
            reader.strictness = Strictness.STRICT
            reader.checkValue(maxDepth)
            if (reader.peek() != JsonToken.END_DOCUMENT) throw ConfigurationProblem(R.string.document_invalid)
        }
    }

    private fun documentSource(text: String, opening: Char): String {
        val source = text.trim().removePrefix("json:").trim()
        if (source.length > MAX_DOCUMENT_CHARS) throw ConfigurationProblem(R.string.document_too_large)
        if (source.isEmpty()) throw ConfigurationProblem(R.string.document_missing)
        if (source.first() != opening) throw ConfigurationProblem(R.string.document_invalid)
        checkDocument(source)
        return source
    }

    fun parse(text: String) = JSONObject(documentSource(text, '{')).also(::checkTargets)

    /** A null selector must never become an empty string that widens a command. */
    fun checkTargets(document: JSONObject) {
        if (document.has(CardCommand.FIELD) && document.isNull(CardCommand.FIELD) ||
            document.has("kind") && document.isNull("kind") ||
            document.has("key") && document.isNull("key")
        ) throw ConfigurationProblem(R.string.invalid_action_target)
    }
    fun parseCollection(text: String) = JSONArray(documentSource(text, '['))

    fun encode(configuration: IslandConfiguration, original: JSONObject = JSONObject()): JSONObject {
        val result = JSONObject()
        configuration.forEach { (key, value) ->
            if (key == "token" || key == "_exp") return@forEach
            val previous = original.opt(key)
            when {
                key in lists && value.trimStart().startsWith("[") -> {
                    val array = runCatching { array(value) }.getOrNull()
                    if (array != null) {
                        if (key == "entries") array.removeEntryMetadata()
                        result.put(key, array)
                    } else result.put(key, value)
                }
                previous != null && previous.toString() == value -> result.put(key, previous)
                else -> result.put(key, value)
            }
        }
        return result
    }
}

fun requestDocument(context: Context, text: String): JSONObject {
    require(text.length <= MAX_REQUEST_CHARS) { context.getString(R.string.inline_payload_too_large_for_ipc_19cbeff0) }
    return ConfigurationJson.parse(text)
}

fun parseConfiguration(context: Context, text: String): IslandConfiguration =
    ConfigurationJson.fields(requestDocument(context, text))

fun parseConfiguration(jsonObject: JSONObject) = ConfigurationJson.fields(jsonObject)
