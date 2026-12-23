package pl.nes0x.taskerislandintegration.builder.feedback

enum class BuilderOperation { COPY, PROFILE, IMPORT, DOCUMENT, LIBRARY, SAVE, TEST }

data class BuilderOperationFeedback(
    val sequence: Long,
    val messages: List<String>,
    val attention: Boolean,
)

data class BuilderHighlight(val text: String, val attention: Boolean, val sequence: Long = 0)

data class BuilderFeedback(
    val problems: List<String>,
    val display: List<String>,
    val tips: List<String>,
    val results: List<BuilderOperationFeedback> = emptyList(),
    val importantDisplay: List<String> = emptyList(),
    val topics: Map<String, String> = emptyMap(),
) {
    val count get() = problems.size + display.size + tips.size + results.size
    private val importantMessages get() = problems + importantDisplay
    private val latestResult get() = results.maxByOrNull { it.sequence }

    fun hasNewEntriesSince(previous: BuilderFeedback): Boolean =
        problems.any { it !in previous.problems } || display.any { it !in previous.display } ||
            tips.any { it !in previous.tips } || results.any { it !in previous.results }

    fun newHighlight(previous: BuilderFeedback): BuilderHighlight? {
        val latest = latestResult
        if (latest != null && latest !in previous.results) {
            latest.messages.firstOrNull()?.let { return BuilderHighlight(it, latest.attention, latest.sequence) }
        }
        return importantMessages.firstOrNull { it !in previous.importantMessages }?.let { BuilderHighlight(it, true) }
    }

    fun contains(highlight: BuilderHighlight): Boolean =
        if (highlight.sequence == 0L) highlight.text in importantMessages
        else results.any { it.sequence == highlight.sequence && it.messages.firstOrNull() == highlight.text }
}