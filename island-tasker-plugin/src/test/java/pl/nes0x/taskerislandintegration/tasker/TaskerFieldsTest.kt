package pl.nes0x.taskerislandintegration.tasker

import android.os.Bundle
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TaskerFieldsTest {
    @Test fun aBlankReplacementCannotBroadenACommandOrEraseItsTarget() {
        for (field in listOf("key", "kind", "action")) {
            val bundle = Bundle()
            TaskerFields.write(bundle, mapOf(field to "%variable"))
            bundle.putString("ti_field_$field", "  ")
            assertTrue(runCatching { TaskerFields.read(bundle) }.isFailure)
        }
        val explicit = Bundle()
        TaskerFields.write(explicit, mapOf("kind" to "", "text" to "%message"))
        explicit.putString("ti_field_text", "")
        assertEquals(mapOf("kind" to "", "text" to ""), TaskerFields.read(explicit))
    }

    @Test fun nestedTargetsStayRequiredButOpaqueDataAndDisplayTextCanBeCleared() {
        val bundle = Bundle()
        val fields = TaskerFields.write(bundle, mapOf("json" to
            """{"action":"batch","entries":[{"key":"%entry","data":{"key":"%data"},"text":"%title"}]}"""))
        fun replace(variable: String, value: String) {
            bundle.putString(fields.single { bundle.getString(it) == variable }, value)
        }
        replace("%data", "")
        replace("%title", "")
        val item = JSONObject(TaskerFields.read(bundle).getValue("json")).getJSONArray("entries").getJSONObject(0)
        assertEquals("", item.getString("text"))
        assertEquals("", item.getJSONObject("data").getString("key"))
        replace("%entry", "")
        assertTrue(runCatching { TaskerFields.read(bundle) }.isFailure)
    }

    @Test fun nestedTaskerVariablesAreSubstitutedWithoutExposingTokensAsReplaceableFields() {
        val configuration: IslandConfiguration = mapOf(
            "token" to "secret",
            "text" to "%BATT",
            "json" to """{"kind":"item","key":"%ITEM","text":"%TEXT"}""",
            "exp_pages" to """[{"title":"%PAGE"}]""",
        )
        val bundle = Bundle()
        val replacements = TaskerFields.write(bundle, configuration).toSet()

        assertTrue(TaskerFields.isVersioned(bundle))
        assertTrue("ti_field_text" in replacements)
        assertTrue("ti_part_json_0" in replacements)
        assertTrue("ti_part_json_2" in replacements)
        assertTrue("ti_part_exp_pages_0_0" in replacements)
        assertFalse(replacements.any { "token" in it })

        bundle.putString("ti_field_text", "82%")
        bundle.putString("ti_part_json_0", "battery")
        bundle.putString("ti_part_json_2", "Ready")
        bundle.putString("ti_part_exp_pages_0_0", "Overview")
        val restored = TaskerFields.read(bundle)

        assertEquals("secret", restored["token"])
        assertEquals("82%", restored["text"])
        assertEquals("battery", JSONObject(restored.getValue("json")).getString("key"))
        assertEquals("Ready", JSONObject(restored.getValue("json")).getString("text"))
        assertEquals("Overview", JSONArray(restored.getValue("exp_pages")).getJSONObject(0).getString("title"))
    }

    @Test fun nativeCardImageSizeVariablesSurviveBatchBundleSubstitution() {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val bundle = Bundle()
        val replacements = TaskerFields.write(bundle, mapOf("action" to "batch", "entries" to
            """[{"kind":"brief","key":"card","page":true,"nesland_brief_image_size":"%brief","nesland_expanded_image_size":"%expanded"}]"""))
        bundle.putString(replacements.single { bundle.getString(it) == "%brief" }, "large")
        bundle.putString(replacements.single { bundle.getString(it) == "%expanded" }, "extra_large")
        val resolved = TaskerFields.resolvedAction(context, TaskerFields.read(bundle), nativePresentationEnabled = true)
        val entry = JSONArray(resolved.getValue("entries")).getJSONObject(0)
        assertEquals("large", entry.getString("nesland_brief_image_size"))
        assertEquals("extra_large", entry.getString("nesland_expanded_image_size"))
        assertTrue(pl.nes0x.islandkit.cards.configuration.validation.BuilderRules("action", resolved, true).errors(context, runtime = true).isEmpty())
    }

    @Test fun unversionedProfilesRetainRawJsonSubstitutionBehavior() {
        val bundle = Bundle().apply {
            putString("ti_field_json", """{"kind":"item","text":"%BATT"}""")
        }

        assertFalse(TaskerFields.isVersioned(bundle))
        val restored = TaskerFields.read(bundle)
        assertEquals("%BATT", JSONObject(restored.getValue("json")).getString("text"))
    }
}
