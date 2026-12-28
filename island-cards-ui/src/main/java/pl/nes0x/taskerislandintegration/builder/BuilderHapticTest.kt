package pl.nes0x.taskerislandintegration.builder

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

/** Optional host control for previewing a vibration without delivering an Island item. */
data class BuilderHapticTestRequest(
    val key: String,
    val value: String,
    val inheritedButtonVibration: String = "",
)

val LocalBuilderHapticTest = compositionLocalOf<(@Composable (BuilderHapticTestRequest) -> Unit)?> { null }

/** Reuse the host's numeric entry, range validation and context menu when supplied. */
val LocalBuilderIntensity = compositionLocalOf<(@Composable (String?, Boolean, Int, (Int) -> Unit) -> Unit)?> { null }

/** A host capability that blocks editing; companion clients opt out by leaving it null. */
data class BuilderDependencyBlock(
    val explain: () -> Unit,
    val warning: @Composable () -> Unit,
)

val LocalBuilderHapticBlock = compositionLocalOf<BuilderDependencyBlock?> { null }

/** Host-only presentation gates. Saved values and payloads are intentionally unchanged. */
data class BuilderPresentationBlocks(
    val line: BuilderDependencyBlock? = null,
    val longPress: BuilderDependencyBlock? = null,
)

val LocalBuilderPresentationBlocks = compositionLocalOf { BuilderPresentationBlocks() }

internal fun String.isLinePresentationField(): Boolean =
    startsWith("line_") || this in setOf("peek", "peek_ms")

/** An enclosing dependency surface owns the warning for all its disabled fields. */
internal val LocalBuilderHapticWarningShown = compositionLocalOf { false }
