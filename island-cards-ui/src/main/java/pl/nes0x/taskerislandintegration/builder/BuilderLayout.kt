package pl.nes0x.taskerislandintegration.builder

import pl.nes0x.taskerislandintegration.design.HostActionTarget
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.testTag
import pl.nes0x.taskerislandintegration.design.hostStringResource as stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pl.nes0x.islandkit.cards.ui.R
import pl.nes0x.taskerislandintegration.builder.feedback.BuilderFeedback
import pl.nes0x.taskerislandintegration.builder.feedback.BuilderFeedbackHighlight
import pl.nes0x.taskerislandintegration.design.FloatingNavigationMaxWidth
import pl.nes0x.taskerislandintegration.design.FloatingNavigationSurface
import pl.nes0x.taskerislandintegration.design.PluginScreenHeader

private val elementSteps = listOf(0, 1, 2)
private val commandSteps = listOf(0, 2)
private val stepLabels = listOf(R.string.builder_step_content, R.string.builder_step_options, R.string.builder_step_export)
internal val builderPanelShape = RoundedCornerShape(24.dp)

fun builderSteps(hasPreview: Boolean): List<Int> = if (hasPreview) elementSteps else commandSteps

/** Keep the parent list composed while navigating to nested option pages in either host. */
@Composable
fun rememberBuilderFormScroll(mode: String, step: Int, section: String?, subgroup: Int?): ScrollState {
    val form = key(step) { rememberScrollState() }
    val options = key(mode) { rememberScrollState() }
    val sectionScroll = section?.let { key(mode, it) { rememberScrollState() } }
    val subgroupScroll = subgroup?.let { key(mode, section, it) { rememberScrollState() } }
    return if (step == 1) subgroupScroll ?: sectionScroll ?: options else form
}

/** The host owns the draft, horizontal navigation, insets and preview renderer. */
@Composable
fun BuilderLayout(
    step: Int,
    hasPreview: Boolean,
    onStep: (Int) -> Unit,
    formScroll: ScrollState,
    expanded: Boolean,
    onExpand: (Boolean) -> Unit,
    feedback: BuilderFeedback,
    highlightEnabled: Boolean,
    onFeedback: () -> Unit,
    modifier: Modifier = Modifier,
    insets: WindowInsets = WindowInsets.safeDrawing,
    headerLeading: (@Composable () -> Unit)? = null,
    headerActions: (@Composable RowScope.() -> Unit)? = null,
    optionsModifier: Modifier = Modifier,
    previewModifier: Modifier = Modifier,
    formModifier: Modifier = Modifier,
    dock: @Composable () -> Unit,
    preview: @Composable (Modifier, Dp, ScrollState) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val previewScroll = rememberScrollState()
    val initialFocus = remember { FocusRequester() }
    val initialFormPosition = remember { formScroll.value }
    LaunchedEffect(Unit) {
        // Let the Android view finish initial focus placement before focusing the selected step.
        withFrameNanos { }
        if (initialFormPosition == 0) {
            initialFocus.requestFocus()
            // A fresh editor starts at the beginning even if the platform had already brought an input into view.
            formScroll.scrollTo(0)
        }
    }
    Scaffold(
        modifier = modifier.fillMaxSize().testTag("builder_screen"),
        contentWindowInsets = insets,
        bottomBar = dock,
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            // Reserve room for the form when the keyboard reduces the available height.
            val shortWindow = maxHeight < 400.dp
            val detailsMaxHeight = (maxHeight * if (shortWindow) 0.25f else 0.36f).coerceIn(0.dp, 240.dp)
            // A bounded toolbar keeps the form reachable even with the keyboard or in landscape.
            val toolbar = if (shortWindow) {
                Modifier.heightIn(max = maxHeight * 0.65f).verticalScroll(rememberScrollState())
            } else Modifier
            val compactHeaderActions = shortWindow && (headerLeading != null || headerActions != null)
            val inlineHeaderActions = compactHeaderActions && maxWidth >= 400.dp
            Column(Modifier.fillMaxSize()) {
                if (!shortWindow) PluginScreenHeader(
                    title = stringResource(R.string.builder_title), titleRes = R.string.builder_title,
                    modifier = Modifier.padding(horizontal = 4.dp),
                    leading = headerLeading,
                    actions = headerActions ?: {},
                )
                Box(
                    toolbar.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        Modifier.widthIn(max = FloatingNavigationMaxWidth).fillMaxWidth().testTag("builder_top_navigation"),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (compactHeaderActions && !inlineHeaderActions) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                headerLeading?.invoke()
                                Spacer(Modifier.weight(1f))
                                headerActions?.invoke(this)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (inlineHeaderActions) headerLeading?.invoke()
                            Box(Modifier.weight(1f)) {
                                BuilderStepTabs(builderSteps(hasPreview), step, optionsModifier, initialFocus, onStep)
                            }
                            if (inlineHeaderActions) headerActions?.invoke(this)
                        }
                        val swipe = when {
                            !hasPreview -> Modifier
                            expanded -> Modifier.builderExpandedPreviewSwipe(previewScroll) { onExpand(false) }
                            else -> Modifier.builderCollapsedPreviewSwipe { onExpand(true) }
                        }
                        preview(swipe.then(previewModifier), detailsMaxHeight, previewScroll)
                        BuilderFeedbackHighlight(feedback, enabled = highlightEnabled, onOpen = onFeedback)
                    }
                }
                Column(
                    Modifier.weight(1f).fillMaxWidth().testTag("builder_form")
                        .then(formModifier).verticalScroll(formScroll)
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(if (step == 2) 12.dp else 16.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun BuilderStepTabs(
    steps: List<Int>,
    current: Int,
    optionsModifier: Modifier,
    initialFocus: FocusRequester,
    onStep: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val progress = stringResource(
        R.string.inline_step_1_s_of_2_s_3_s_fcf6c614,
        steps.indexOf(current) + 1, steps.size, stringResource(stepLabels[current]),
    )
    FloatingNavigationSurface(Modifier.testTag("builder_step_navigation"), shape = builderPanelShape) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            steps.forEach { step ->
                val selected = current == step
                HostActionTarget(stepLabels[step], BuilderLinkDestination.forStep(step).key, Modifier.weight(1f)) { target ->
                    Box(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .then(if (step == 1) optionsModifier else Modifier)
                            .clip(CircleShape)
                            .background(if (selected) colors.primary else colors.surfaceContainerHigh)
                            .then(if (selected) Modifier.focusRequester(initialFocus).focusProperties { canFocus = true } else Modifier)
                            .selectable(selected = selected, role = Role.Tab) { if (!selected) onStep(step) }
                            .then(target)
                            .then(if (selected) Modifier.semantics { stateDescription = progress } else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.material3.Text(
                            text = stringResource(stepLabels[step]),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                            ),
                            color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
