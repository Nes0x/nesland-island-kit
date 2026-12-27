package pl.nes0x.taskerislandintegration.tasker

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.util.UUID
import pl.nes0x.islandkit.cards.configuration.CardEventData
import pl.nes0x.islandkit.cards.configuration.CardEventFilter
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.stringValue

/** A query never consumes an event. Multiple profiles may inspect the same nonce. */
class TaskerEventBuffer(
    private val capacity: Int,
    private val nowMs: () -> Long,
    private val schedule: (Runnable, Long) -> Unit,
) {
    init { require(capacity > 0) }

    private class Pending(val expiresAt: Long, val fields: IslandConfiguration)
    private val events = linkedMapOf<String, Pending>()
    private val cleanup = Runnable { prune() }
    val size get() = synchronized(this) { events.size }

    @Synchronized
    fun add(fields: IslandConfiguration): String {
        val nonce = UUID.randomUUID().toString()
        val startCleanup = events.isEmpty()
        if (events.size >= capacity) events.remove(events.keys.first())
        events[nonce] = Pending(nowMs() + LIFETIME_MS, fields.toMap())
        if (startCleanup) schedule(cleanup, LIFETIME_MS + 1)
        return nonce
    }

    @Synchronized
    operator fun get(nonce: String): IslandConfiguration? {
        val event = events[nonce] ?: return null
        // Handler delays use uptime. A query after deep sleep must check elapsed time too.
        return event.fields.takeIf { nowMs() <= event.expiresAt }
    }

    @Synchronized
    private fun prune() {
        val now = nowMs()
        val iterator = events.values.iterator()
        while (iterator.hasNext()) {
            val remaining = iterator.next().expiresAt - now
            if (remaining >= 0) {
                schedule(cleanup, remaining + 1)
                return
            }
            iterator.remove()
        }
    }

    companion object {
        private const val LIFETIME_MS = 60_000L

        fun onAndroid(capacity: Int): TaskerEventBuffer {
            val main = Handler(Looper.getMainLooper())
            return TaskerEventBuffer(capacity, SystemClock::elapsedRealtime) { task, delay -> main.postDelayed(task, delay) }
        }
    }
}

/** A saved filter may use a host-specific field for the gesture. Do not normalize away legacy criteria. */
fun IslandConfiguration.matchesEvent(event: IslandConfiguration, gestureField: String): Boolean =
    CardEventFilter(
        event = stringValue(gestureField),
        kind = stringValue(CardEventData.KIND),
        key = stringValue(CardEventData.KEY),
        identifier = stringValue(CardEventData.ID),
    ).matches(
        event.stringValue(CardEventData.KIND), event.stringValue(CardEventData.KEY),
        event.stringValue(CardEventData.GESTURE), event.stringValue(CardEventData.ID),
    )
