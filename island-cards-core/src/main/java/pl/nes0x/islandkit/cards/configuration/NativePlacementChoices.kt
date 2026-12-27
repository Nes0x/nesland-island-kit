package pl.nes0x.islandkit.cards.configuration

/** Optional native-host placement overrides. Non-native hosts never expose these fields. */
object NativePlacementChoices {
    val keys = listOf("nesland_capsule", "nesland_bubble")
    val options = listOf("inherit", "on", "off")

    fun normalize(value: String?): String? = when (value?.trim()?.lowercase()) {
        "inherit", "default" -> "inherit"
        "on", "true", "1" -> "on"
        "off", "false", "0" -> "off"
        else -> null
    }

    fun overrideValue(value: String?): Boolean? = when (normalize(value)) {
        "on" -> true
        "off" -> false
        else -> null
    }
}
