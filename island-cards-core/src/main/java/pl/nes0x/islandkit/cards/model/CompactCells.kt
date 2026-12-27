package pl.nes0x.islandkit.cards.model

import pl.nes0x.islandkit.cards.configuration.ConfigurationJson

/** A cell that has actual text or a successfully resolved icon, not just an icon candidate. */
data class RenderableCompactCell<T>(val cell: PillCell, val icon: T?)

/** A null index identifies the standard icon, which the line may also inherit. */
fun <T> Pill.resolveCompactCells(
    resolveIcon: (icon: EntryIcon, customIndex: Int?) -> T?,
): List<RenderableCompactCell<T>> {
    fun resolve(candidates: List<PillCell>, custom: Boolean): List<RenderableCompactCell<T>> =
        candidates.asSequence()
            .mapIndexedNotNull { index, cell ->
                val icon = cell.icon
                    ?.takeIf { it.emoji.isNotBlank() || it.image.isNotBlank() }
                    ?.let { resolveIcon(it, index.takeIf { custom }) }
                if (icon == null && cell.text.isNullOrBlank()) null
                else RenderableCompactCell(cell, icon)
            }
            .take(ConfigurationJson.CELL_LIMIT)
            .toList()

    return resolve(cells, custom = true).ifEmpty { resolve(fallbackCells, custom = false) }
}
