package pl.nes0x.taskerislandintegration.builder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BuilderStateTest {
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