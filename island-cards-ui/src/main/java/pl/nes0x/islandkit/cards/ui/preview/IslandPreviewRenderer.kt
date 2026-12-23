package pl.nes0x.islandkit.cards.ui.preview

import androidx.compose.runtime.Composable
import pl.nes0x.islandkit.cards.configuration.Gesture
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration

enum class IslandPreviewTarget(val labelResource: Int) {
    PILL(pl.nes0x.islandkit.cards.ui.R.string.preview_interaction_pill),
    LINE(pl.nes0x.islandkit.cards.ui.R.string.preview_interaction_line),
}

interface IslandPreviewRenderer {
    @Composable
    fun Component(
        mode: String,
        configuration: IslandConfiguration,
        includeSurface: Boolean,
        showCaption: Boolean,
        compact: Boolean,
        capsulePreview: Boolean,
        onCompactGesture: ((IslandPreviewTarget, Gesture) -> Unit)?,
        onAction: ((String, String, String, String) -> Unit)?,
    )

    @Composable
    fun Surface(
        key: String,
        kind: String,
        configuration: IslandConfiguration,
        onAction: ((String, String, String, String) -> Unit)?,
    )

    @Composable
    fun BriefCard(configuration: IslandConfiguration, compact: Boolean = false)
}