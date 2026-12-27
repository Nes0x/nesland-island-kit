package pl.nes0x.islandkit.cards.configuration

import android.content.Context
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CardEntryStoreTest {
    @Test fun failedReadBlocksEveryWriteInTheBatchUntilExplicitClear() {
        val context = RuntimeEnvironment.getApplication()
        val prefs = context.getSharedPreferences("entry_test", Context.MODE_PRIVATE)
        val broken = """[{"key":"a","key":"b"}]"""
        prefs.edit().putString("list_item", broken).apply()
        val store = CardEntryStore { prefs }
        val update = listOf(mapOf("key" to "new"))
        assertThrows(ConfigurationProblem::class.java) {
            store.save(context, mapOf("brief" to update, "item" to update))
        }
        assertEquals(broken, prefs.getString("list_item", null))
        assertFalse(prefs.contains("list_brief"))
        assertTrue(store.unreadable("item"))
        store.save(context, mapOf("item" to emptyList()))
        assertEquals("[]", prefs.getString("list_item", null))
        assertFalse(store.unreadable("item"))
        store.save(context, mapOf("item" to update))
        val replacement = update.single().toMutableMap()
        store.save(context, mapOf("item" to listOf(replacement)))
        assertSame(replacement, store.load(context, "item").single())
    }
}
