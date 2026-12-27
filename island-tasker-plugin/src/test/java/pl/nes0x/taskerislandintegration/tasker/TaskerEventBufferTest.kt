package pl.nes0x.taskerislandintegration.tasker

import org.junit.Assert.*
import org.junit.Test
import pl.nes0x.islandkit.cards.configuration.CardEventData

class TaskerEventBufferTest {
    @Test fun queriesAreNonConsumingAndExpireEvenIfCleanupHasNotRun() {
        var now = 100L
        val callbacks = mutableListOf<Runnable>()
        val pending = TaskerEventBuffer(2, { now }) { task, _ -> callbacks.add(task) }
        val fields = CardEventData("item", "desk", "button", "send", "yes", "payload").fields().toMutableMap()
        val first = pending.add(fields)
        fields.clear()
        val snapshot = requireNotNull(pending[first])
        for (field in listOf("gesture", "event_filter")) {
            assertTrue(mapOf(field to "button", "id" to "send").matchesEvent(snapshot, field))
            assertFalse(mapOf(field to "expire").matchesEvent(snapshot, field))
            assertEquals("payload", pending[first]?.get("data"))
        }
        now += 60_001
        assertNull(pending[first])
        val next = pending.add(mapOf("key" to "next"))
        callbacks.removeAt(0).run()
        assertEquals(1, pending.size)
        assertEquals("next", pending[next]?.get("key"))
        now += 60_001
        callbacks.single().run()
        assertEquals(0, pending.size)
    }

    @Test fun capacityOneNeedsOnlyOneCleanupAndSnapshotsInput() {
        var scheduled = 0
        val pending = TaskerEventBuffer(1, { 0L }) { _, _ -> scheduled++ }
        val first = pending.add(emptyMap())
        val second = pending.add(emptyMap())
        assertNull(pending[first])
        assertNotNull(pending[second])
        assertEquals(1, scheduled)
    }
}
