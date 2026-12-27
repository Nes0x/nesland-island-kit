package pl.nes0x.islandkit.cards.model

import org.junit.Assert.*
import org.junit.Test

class CompactCellsTest {
    @Test
    fun invalidImageIsNotACellButKeepsTextAndAnExplicitDot() {
        val pill = Pill.Builder(mapOf("key" to "test", "icon_b64" to "invalid", "text" to "A", "text2" to "\u2022")).build()
        val cells = pill.resolveCompactCells<String> { _, _ -> null }
        assertEquals(listOf("A", "\u2022"), cells.map { it.cell.text })
        assertTrue(cells.all { it.icon == null })
    }

    @Test
    fun successfullyDecodedIconKeepsItsOwnSlot() {
        val pill = Pill.Builder(mapOf("key" to "test", "emoji" to "X", "text" to "A", "text2" to "B")).build()
        val cells = pill.resolveCompactCells { icon, _ -> icon.emoji.takeIf(String::isNotBlank) }
        assertEquals(listOf("test.icon", "test.text"), cells.map { it.cell.key })
        assertEquals("X", cells.first().icon)
    }

    @Test
    fun customCellsResolveBeforeTruncationAndFallbackOnlyWhenAllAreEmpty() {
        val fields = mapOf("key" to "test", "text" to "Fallback", "emoji" to "A")
        fun resolve(json: String) = Pill.Builder(fields + ("compact_cells" to json)).build()
            .resolveCompactCells { icon, index -> icon.emoji.takeIf { it.isNotBlank() }?.let { it to index } }
        val fallback = resolve("""[{"icon_b64":"invalid"},{"text":" "}]""")
        assertEquals("A" to null, fallback.first().icon)
        assertEquals("Fallback", fallback.last().cell.text)
        val custom = resolve("""[{"icon_b64":"invalid"},{"text":"Title","emoji":"B"}]""")
        assertEquals("B" to 1, custom.single().icon)
        assertEquals("Title", custom.single().cell.text)
    }

    @Test
    fun lineOnlyLeavesNoCompactPlaceholder() {
        val pill = Pill.Builder(mapOf("key" to "test", "line_start" to "Details")).build()
        assertTrue(pill.resolveCompactCells<String> { _, _ -> error("No icon requested") }.isEmpty())
        assertEquals("Details", pill.line?.start)
    }
}
