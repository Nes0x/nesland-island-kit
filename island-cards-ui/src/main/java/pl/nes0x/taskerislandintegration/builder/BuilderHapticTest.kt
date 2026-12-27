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

/** A host capability that blocks editing; companion clients opt out by leaving it null. */
data class BuilderDependencyBlock(
    val explain: () -> Unit,
    val warning: @Composable () -> Unit,
)

val LocalBuilderHapticBlock = compositionLocalOf<BuilderDependencyBlock?> { null }

/** An enclosing dependency surface owns the warning for all its disabled fields. */
internal val LocalBuilderHapticWarningShown = compositionLocalOf { false }
