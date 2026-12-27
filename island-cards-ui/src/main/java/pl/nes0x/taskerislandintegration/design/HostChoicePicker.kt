package pl.nes0x.taskerislandintegration.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

/** Optional presentation adapter: clients own categories, navigation and visual styling. */
enum class HostChoiceScope { BUILDER_MODE, BUILDER_COMMAND, ISLAND_EVENT, ISLAND_QUERY }

data class HostChoiceOption(val value: String, val label: String, val description: String? = null)

data class HostChoiceRequest(
    val scope: HostChoiceScope,
    val title: String,
    val selected: String,
    val choices: List<HostChoiceOption>,
    val onSelected: (String) -> Unit,
)

/** Null retains the companion's original picker and all existing selection behavior. */
val LocalHostChoicePicker = compositionLocalOf<(@Composable (HostChoiceRequest) -> Unit)?> { null }
