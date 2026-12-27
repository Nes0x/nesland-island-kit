package pl.nes0x.taskerislandintegration.builder

import org.junit.Assert.assertEquals
import org.junit.Test

class BuilderBackActionTest {
    @Test fun commandsSkipOptionsAndIgnoreAnOpenPreviewFromThePreviousMode() {
        assertEquals(listOf(0, 2), builderSteps(hasPreview = false))
        assertEquals(BuilderBackAction.PreviousStep, builderBackAction(null, null, false, true, 0))
        assertEquals(BuilderBackAction.Exit, builderBackAction(null, null, false, true, null))
    }

    @Test fun optionNavigationPrecedesPreviewCollapseAndStepNavigation() {
        assertEquals(listOf(0, 1, 2), builderSteps(hasPreview = true))
        assertEquals(BuilderBackAction.OptionSubgroup, builderBackAction("group", 1, true, true, 0))
        assertEquals(BuilderBackAction.OptionList, builderBackAction("group", null, true, true, 0))
        assertEquals(BuilderBackAction.CollapsePreview, builderBackAction(null, null, true, true, 0))
        assertEquals(BuilderBackAction.PreviousStep, builderBackAction(null, null, true, false, 0))
    }
}
