package pl.nes0x.islandkit.cards.configuration

/**
 * Shared wire format for per-card vibration overrides. Existing profiles omit these fields and
 * therefore inherit the global Island vibration settings.
 */
object CardHaptics {
    const val DEFAULT = "default"
    const val OFF = "off"
    const val TYPES_DEFAULT = "default"
    const val INTENSITY_MIN = 10
    const val INTENSITY_MAX = 100

    const val PILL = "haptic_pill"
    const val LINE = "haptic_line"
    const val CARD = "haptic_card"
    const val LONG = "haptic_long"
    const val BACKGROUND = "haptic_background"
    const val BUTTON = "haptic_button"
    const val SWITCH = "haptic_switch"
    const val BUTTON_FIELD = "haptic"

    val fields: List<String> = listOf(PILL, LINE, CARD, LONG, BACKGROUND, BUTTON, SWITCH)
    val allFields: Set<String> = fields.toSet() + BUTTON_FIELD
    val types: List<String> = listOf(TYPES_DEFAULT, "subtle", "tick", "click", "double", "strong", "rumble")

    data class Config(val mode: String, val type: String, val intensity: Int) {
        val wire: String get() = encode(mode, type, intensity)
    }

    fun parse(raw: String?): Config {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty() || value == DEFAULT) return Config(DEFAULT, TYPES_DEFAULT, INTENSITY_MAX)
        if (value == OFF) return Config(OFF, TYPES_DEFAULT, INTENSITY_MAX)
        val parts = value.split(':')
        val type = parts[0].lowercase().takeIf { it in types } ?: TYPES_DEFAULT
        val intensity = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(INTENSITY_MIN, INTENSITY_MAX) ?: INTENSITY_MAX
        return Config("custom", type, intensity)
    }

    fun encode(mode: String, type: String = TYPES_DEFAULT, intensity: Int = INTENSITY_MAX): String = when (mode) {
        OFF -> OFF
        "custom" -> "${type.lowercase().takeIf { it in types } ?: TYPES_DEFAULT}:${intensity.coerceIn(INTENSITY_MIN, INTENSITY_MAX)}"
        else -> DEFAULT
    }

    fun isValid(raw: String): Boolean {
        val value = raw.trim()
        if (value.isEmpty() || value == DEFAULT || value == OFF) return true
        val parts = value.split(':')
        if (parts.size != 2) return false
        if (parts[0].lowercase() !in types) return false
        val intensity = parts[1].toIntOrNull() ?: return false
        return intensity in INTENSITY_MIN..INTENSITY_MAX
    }
}
