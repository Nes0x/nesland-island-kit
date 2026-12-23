package pl.nes0x.taskerislandintegration.builder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BuilderSwipeTargetTest {
    @Test fun onlyLongDominantHorizontalSwipesChangeSteps() {
        assertNull(builderSwipeTarget(-63f, 0f, 64f, 0, 2, rtl = false))
        assertNull(builderSwipeTarget(-100f, 70f, 64f, 0, 2, rtl = false))
        assertNull(builderSwipeTarget(0f, 200f, 64f, 0, 2, rtl = false))
        assertEquals(2, builderSwipeTarget(-100f, 20f, 64f, 0, 2, rtl = false))
        assertEquals(0, builderSwipeTarget(100f, 20f, 64f, 0, 2, rtl = false))
    }

    @Test fun previewRequiresAVerticalSwipeInTheDirectionThatChangesItsState() {
        assertTrue(changesBuilderPreview(8f, 64f, 48f, expanded = false))
        assertTrue(changesBuilderPreview(8f, -64f, 48f, expanded = true))
        assertTrue(!changesBuilderPreview(0f, 47f, 48f, expanded = false))
        assertTrue(!changesBuilderPreview(50f, 64f, 48f, expanded = false))
        assertTrue(!changesBuilderPreview(0f, 64f, 48f, expanded = true))
        assertTrue(!changesBuilderPreview(0f, -64f, 48f, expanded = false))
    }

    @Test fun swipesFollowReadingDirectionAndNeverWrap() {
        assertEquals(2, builderSwipeTarget(100f, 0f, 64f, 0, 2, rtl = true))
        assertEquals(0, builderSwipeTarget(-100f, 0f, 64f, 0, 2, rtl = true))
        assertNull(builderSwipeTarget(100f, 0f, 64f, null, 2, rtl = false))
        assertNull(builderSwipeTarget(-100f, 0f, 64f, 0, null, rtl = false))
        assertNull(builderSwipeTarget(100f, 0f, 64f, 0, null, rtl = true))
    }
}