package pl.nes0x.islandkit.cards.configuration.validation

import android.content.Context
import org.json.JSONArray
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.ConfigurationJson
import pl.nes0x.islandkit.cards.configuration.flagValue
import pl.nes0x.islandkit.cards.configuration.dynamic
import pl.nes0x.islandkit.cards.configuration.entryLimits
import pl.nes0x.islandkit.cards.configuration.normalizeBriefTap
import pl.nes0x.islandkit.cards.configuration.normalizedKind
import pl.nes0x.islandkit.cards.configuration.parseConfiguration
import pl.nes0x.islandkit.cards.configuration.stringValue

/** Validate all entries before applying any of them. A variable kind can only wait in a draft. */
class BatchValidator(value: String, private val nativePresentationEnabled: Boolean = false) {
    val normalized: JSONArray? by lazy(LazyThreadSafetyMode.NONE) {
        runCatching { normalizeBatch(value) }.getOrNull()
    }

    private fun normalizeBatch(value: String): JSONArray {
        val array = ConfigurationJson.array(value)
        require(array.length() in 1..ConfigurationJson.BATCH_LIMIT)
        for (index in 0 until array.length()) {
            val jsonObject = array.getJSONObject(index)
            ConfigurationJson.checkTargets(jsonObject)
            val entry = parseConfiguration(jsonObject).toMutableMap()
            require(entry.stringValue(CardCommand.FIELD).isBlank() && "token" !in entry && "entries" !in entry)
            // Do not let normalization silently swallow an unresolved or invalid display request.
            for (field in listOf("peek", "expand")) {
                val flag = entry.stringValue(field)
                require(flag.isBlank() || flag.flagValue() == false)
            }
            val kind = entry.normalizedKind()
            if (kind.dynamic()) continue
            require(kind in entryLimits)
            if (kind == CardKind.BRIEF.wire) entry.normalizeBriefTap()
            val rules = BuilderRules(kind, entry, nativePresentationEnabled)
            require(entry.keys.all { it == "kind" || it in rules.fields })
            array.put(index, ConfigurationJson.encode(rules.payload(), jsonObject))
        }
        return array
    }

    fun isValid(context: Context, runtime: Boolean): Boolean {
        val array = normalized ?: return false
        for (index in 0 until array.length()) {
            val entry = parseConfiguration(array.getJSONObject(index))
            val kind = entry.normalizedKind()
            if (kind.dynamic()) {
                if (runtime) return false
                continue
            }
            if (BuilderRules(kind, entry, nativePresentationEnabled).errors(context, runtime).isNotEmpty()) return false
        }
        return true
    }
}
