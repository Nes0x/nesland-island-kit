package pl.nes0x.taskerislandintegration.builder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.robolectric.RuntimeEnvironment
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BuilderStateTest {
    @Test fun legacyDialogIdsRoundTripAndUnknownModesCannotResetTheDraft() {
        val state = BuilderState()
        state.dialog = "mode/brief"
        assertEquals(BuilderDialog.ChangeMode("brief"), state.activeDialog)
        state.activeDialog = BuilderDialog.Feedback
        assertEquals("feedback", state.dialog)
        state.dialog = "mode/removed"
        assertEquals(BuilderDialog.Closed, state.activeDialog)
    }

    @Test fun nativeBatchImportValidatesPlacementAndTapWithoutChangingProviderFields() {
        val context = RuntimeEnvironment.getApplication()
        val source = """{"action":"batch","entries":[{"key":"a","nesland_capsule":"1","nesland_bubble":"off"},{"kind":"brief","page":false,"tap":"callback"}]}"""
        val native = BuilderState().apply { nativePresentationEnabled = true }
        native.importJson(context, source)
        assertTrue(native.errors(context).isEmpty())
        val entries = native.json().getJSONArray("entries")
        assertEquals("1", entries.getJSONObject(0).getString("nesland_capsule"))
        assertEquals("off", entries.getJSONObject(0).getString("nesland_bubble"))
        assertEquals("callback", entries.getJSONObject(1).getString("brief_tap"))
        assertTrue(runCatching { DraftImport.parse(context, source) }.exceptionOrNull() is UnknownDraftFields)
        val invalid = DraftImport.parse(context, source.replace("off", "bad"), nativePresentationEnabled = true)
        assertTrue(runCatching { invalid.validate(context, true) }.isFailure)
    }

    @Test fun nativeImageSizesSurviveBatchImportExportAndRemainInvalidForCompanion() {
        val context = RuntimeEnvironment.getApplication()
        val source = """{"action":"batch","entries":[{"key":"a","expanded":true,"nesland_expanded_image_size":"extra_large"},{"kind":"brief","key":"b","page":true,"nesland_brief_image_size":"large","nesland_expanded_image_size":"%size"}]}"""
        val native = BuilderState().apply { nativePresentationEnabled = true }
        native.importJson(context, source)
        assertTrue(native.errors(context).isEmpty())
        val entries = native.json().getJSONArray("entries")
        assertEquals("extra_large", entries.getJSONObject(0).getString("nesland_expanded_image_size"))
        assertEquals("large", entries.getJSONObject(1).getString("nesland_brief_image_size"))
        assertEquals("%size", entries.getJSONObject(1).getString("nesland_expanded_image_size"))
        assertTrue(runCatching { DraftImport.parse(context, source) }.exceptionOrNull() is UnknownDraftFields)
        val invalid = DraftImport.parse(context, source.replace("extra_large", "unbounded"), nativePresentationEnabled = true)
        assertTrue(runCatching { invalid.validate(context, true) }.isFailure)
    }

    @Test fun badShorthandAndNullLabelsLeaveAnExistingDraftUntouched() {
        val context = RuntimeEnvironment.getApplication()
        val state = BuilderState().apply { setField("key", "keep") }
        for (bad in listOf("""{"exp_rows":"=2"}""", """{"exp_buttons":"OK=ok;=lost"}""",
            """{"exp_buttons":[{"label":null}]}""")) {
            assertTrue(bad, runCatching { state.importJson(context, bad) }.isFailure)
            assertEquals("keep", state.values["key"])
        }
    }

    @Test fun exportedDraftKeepsTaskerVariablesAndMutuallyExclusiveChoices() {
        val state = BuilderState()
        state.setField("key", "weather")
        state.setField("text", "%TEMP")
        state.setField("expanded", "true")
        state.setField("peek", "true")
        state.setField("expand", "true")

        val exported = state.json()

        assertEquals("weather", exported.getString("key"))
        assertEquals("%TEMP", exported.getString("text"))
        assertEquals("true", exported.getString("expand"))
        assertEquals("false", state.values["peek"])
        assertFalse(exported.has("peek"))
        assertFalse(exported.has("token"))
    }
}
