package pl.nes0x.taskerislandintegration.tasker

import android.content.Context
import android.os.Bundle
import org.json.JSONArray
import org.json.JSONObject
import pl.nes0x.islandkit.cards.configuration.ConfigurationJson
import pl.nes0x.islandkit.cards.configuration.ConfigurationProblem
import pl.nes0x.islandkit.cards.core.R as CoreR
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.dynamic
import pl.nes0x.islandkit.cards.configuration.normalizeBriefTap
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.CardKinds
import pl.nes0x.islandkit.cards.configuration.validation.BuilderRules
import pl.nes0x.islandkit.cards.configuration.validation.configurationMode

/** Tasker replaces bundle strings verbatim. Keep JSON punctuation outside substitution. */
object TaskerFields {
    const val VERSION = "ti_builder_version"
    private const val PREFIX = "ti_field_"
    const val FORMAT = 1
    // Outside the replaceable field namespace. An intentionally blank kind still means clear all.
    private const val DYNAMIC_TARGETS = "ti_dynamic_targets"
    private val targets = setOf("kind", "key", CardCommand.FIELD)

    fun write(bundle: Bundle, configuration: IslandConfiguration): Array<String> {
        bundle.putInt(VERSION, FORMAT)
        val dynamicTargets = configuration.filter { (key, value) -> key in targets && value.dynamic() }.keys
        if (dynamicTargets.isNotEmpty()) bundle.putString(DYNAMIC_TARGETS, dynamicTargets.joinToString(" "))
        val replacements = mutableListOf<String>()
        configuration.forEach { (key, value) ->
            bundle.putString(PREFIX + key, value)
            if (key == "token") return@forEach
            val structuredValue = parseStructuredValue(key, value)
            if (structuredValue == null) replacements += PREFIX + key
            else visit(structuredValue, "ti_part_$key") { path, leaf ->
                bundle.putString(path, leaf)
                replacements += path
                leaf
            }
        }
        return replacements.toTypedArray()
    }

    fun isVersioned(bundle: Bundle) = bundle.getInt(VERSION) == FORMAT

    fun token(bundle: Bundle): String? = bundle.getString(PREFIX + "token")

    fun read(bundle: Bundle): IslandConfiguration {
        val required = bundle.getString(DYNAMIC_TARGETS)?.split(' ').orEmpty()
        if (required.any { it !in targets || bundle.getString(PREFIX + it).isNullOrBlank() }) {
            throw ConfigurationProblem(CoreR.string.invalid_action_target)
        }
        return bundle.keySet().filter { it.startsWith(PREFIX) }.associate { field ->
            val key = field.removePrefix(PREFIX)
            val value = bundle.getString(field) ?: throw ConfigurationProblem(CoreR.string.invalid_action_target)
            key to substitute(bundle, key, value)
        }
    }

    private fun substitute(bundle: Bundle, key: String, value: String): String {
        val structuredValue = if (isVersioned(bundle)) parseStructuredValue(key, value) else null
        var changed = false
        if (structuredValue != null) visit(structuredValue, "ti_part_$key") { path, leaf ->
            val replacement = if (bundle.containsKey(path)) {
                bundle.getString(path) ?: throw ConfigurationProblem(CoreR.string.invalid_action_target)
            } else leaf
            if (replacement != leaf) changed = true
            replacement
        }
        return if (changed) structuredValue.toString() else value
    }

    /** Re-evaluate the same draft policy in both plugin hosts after variable substitution. */
    fun resolvedAction(context: Context, fields: IslandConfiguration, nativePresentationEnabled: Boolean = false): IslandConfiguration {
        val mode = configurationMode(context, fields)
        val input = if (mode == CardKinds.BRIEF && "tap" in fields) {
            fields.toMutableMap().apply { normalizeBriefTap() }
        } else fields
        return BuilderRules(mode, input, nativePresentationEnabled).payload()
    }

    private fun parseStructuredValue(key: String, value: String): Any? {
        if (!value.dynamic()) return null
        return runCatching {
            when (key) {
                "json" -> ConfigurationJson.parse(value)
                in ConfigurationJson.lists -> ConfigurationJson.array(value)
                else -> null
            }
        }.getOrNull()
    }

    private fun visit(
        node: Any, path: String, depth: Int = 0, command: Boolean = true,
        replace: (String, String) -> String,
    ) {
        require(depth <= ConfigurationJson.MAX_NESTING) { "Tasker JSON nesting limit exceeded" }
        fun child(value: Any, index: Int, key: String? = null): Any {
            val name = "${path}_$index"
            if (value is String && value.dynamic()) {
                val result = replace(name, value)
                if (command && key in targets && result.isBlank()) throw ConfigurationProblem(CoreR.string.invalid_action_target)
                return result
            }
            visit(value, name, depth + 1, command && (key == null || key == "entries"), replace)
            return value
        }
        when (node) {
            is JSONObject -> node.keys().asSequence().toList().sorted().forEachIndexed { index, key ->
                node.put(key, child(node.get(key), index, key))
            }
            is JSONArray -> for (index in 0 until node.length()) node.put(index, child(node.get(index), index))
        }
    }
}
