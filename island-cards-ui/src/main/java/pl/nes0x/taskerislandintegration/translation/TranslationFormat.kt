package pl.nes0x.taskerislandintegration.translation

/** Values are Android runtime text, not XML. Escape only during export. */
internal object TranslationFormat {
    private val format = Regex("%(?:(\\d+)\\$)?[-#+ 0,(<]*\\d*(?:\\.\\d+)?([tT][a-zA-Z]|[a-zA-Z%])")

    private fun signature(value: String): List<Pair<Int, String>> {
        var next = 1
        var previous = 0
        return format.findAll(value).mapNotNull { match ->
            val conversion = match.groupValues[2]
            if (conversion == "%" || conversion == "n") return@mapNotNull null
            val index = match.groupValues[1].toIntOrNull() ?: if ('<' in match.value) previous else next++
            previous = index
            index to conversion.lowercase()
        }.sortedWith(compareBy({ it.first }, { it.second })).toList()
    }

    fun isValid(source: String, value: String): Boolean {
        if (value.isBlank() || value.length > 20000 || value.any { it.code < 0x20 && it != '\t' && it != '\n' && it != '\r' }) return false
        val sourceSignature = signature(source)
        if (sourceSignature.isEmpty()) return true
        if (sourceSignature != signature(value)) return false
        val validator = TranslationValidator.validate(source, value.replace("'", "\\'"))
        if (validator.hasCrashRisk) return false
        if (format.replace(value, "").contains('%')) return false
        return true
    }

    fun escapeXml(value: String): String = buildString {
        append('"')
        for (c in value) append(when (c) {
            '&' -> "&amp;"
            '<' -> "&lt;"
            '>' -> "&gt;"
            '"' -> "\\&quot;"
            '\\' -> "\\\\"
            '\n' -> "\\n"
            '\r' -> "\\r"
            '\t' -> "\\t"
            else -> c.toString()
        })
        append('"')
    }

    fun toXml(edits: Map<String, String>, sourcePaths: Map<String, String> = emptyMap()): String = buildString {
        appendLine("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
        appendLine("<resources>")
        edits.toSortedMap().forEach { (key, value) ->
            require(key.matches(Regex("[A-Za-z0-9_]+")))
            sourcePaths[key]?.let { path -> appendLine("    <!-- Source: ${path.replace("--", "-")} -->") }
            appendLine("    <string name=\"$key\">${escapeXml(value)}</string>")
        }
        appendLine("</resources>")
    }
}
