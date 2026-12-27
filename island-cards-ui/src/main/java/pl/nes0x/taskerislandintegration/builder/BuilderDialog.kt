package pl.nes0x.taskerislandintegration.builder

import pl.nes0x.islandkit.cards.configuration.validation.MODES

/** Stable values for saved editor state and the original string-based builder API. */
sealed class BuilderDialog(val wire: String) {
    data object Closed : BuilderDialog("")
    data object Preview : BuilderDialog("preview")
    data object Feedback : BuilderDialog("feedback")
    data object Library : BuilderDialog("library")
    data object Import : BuilderDialog("import")
    data object Templates : BuilderDialog("templates")
    data object Reset : BuilderDialog("reset")
    data object Save : BuilderDialog("save")
    data class ChangeMode(val mode: String) : BuilderDialog(MODE_PREFIX + mode)

    companion object {
        private const val MODE_PREFIX = "mode/"
        private val dialogs by lazy {
            listOf(Closed, Preview, Feedback, Library, Import, Templates, Reset, Save).associateBy { it.wire }
        }

        fun fromWire(value: String): BuilderDialog {
            if (!value.startsWith(MODE_PREFIX)) return dialogs[value] ?: Closed
            val mode = value.removePrefix(MODE_PREFIX)
            return if (MODES.any { it.first == mode }) ChangeMode(mode) else Closed
        }
    }
}
