package pl.nes0x.islandkit.cards.configuration

import kotlin.math.roundToInt

/** Bounded, opt-in native presentation sizes. Older and unresolved values retain the original layout. */
enum class NativeImageSize(val wire: String, private val multiplier: Float, val customBriefHeightDp: Int) {
    STANDARD("standard", 1f, 64),
    LARGE("large", 4f / 3f, 128),
    EXTRA_LARGE("extra_large", 16f / 9f, 192);

    fun scaled(baseDp: Int): Int = (baseDp * multiplier).roundToInt()

    companion object {
        const val EXPANDED_FIELD = "nesland_expanded_image_size"
        const val BRIEF_FIELD = "nesland_brief_image_size"
        val keys = setOf(EXPANDED_FIELD, BRIEF_FIELD)
        val options = entries.map { it.wire }

        fun fromWire(value: String?): NativeImageSize {
            val key = value?.trim() ?: return STANDARD
            return entries.firstOrNull { it.wire.equals(key, ignoreCase = true) } ?: STANDARD
        }
    }
}
