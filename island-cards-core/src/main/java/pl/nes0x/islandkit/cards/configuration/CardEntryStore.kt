package pl.nes0x.islandkit.cards.configuration

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import pl.nes0x.islandkit.cards.core.R

/** One cache per host. A failed read is distinct from an explicitly saved empty list. */
class CardEntryStore(private val preferences: (Context) -> SharedPreferences) {
    private val cache = mutableMapOf<String, List<IslandConfiguration>?>()

    @Synchronized
    fun load(context: Context, kind: String): List<IslandConfiguration> {
        if (kind !in cache) {
            cache[kind] = try {
                ConfigurationJson.restore(preferences(context).getString("list_$kind", null) ?: "[]")
            } catch (_: Exception) {
                null
            }
        }
        return cache[kind].orEmpty()
    }

    @Synchronized
    fun unreadable(kind: String): Boolean = kind in cache && cache[kind] == null

    @Synchronized
    fun save(context: Context, lists: Map<String, List<IslandConfiguration>>) {
        // Check the whole batch before preparing the editor. Only a deliberate clear may
        // replace an unreadable list. A selective remove never submits an unchanged list.
        for ((kind, entries) in lists) {
            if (entries.isEmpty()) continue
            load(context, kind)
            if (unreadable(kind)) throw ConfigurationProblem(R.string.stored_list_unreadable)
        }
        val changed = lists.filter { (kind, entries) -> cache[kind] != entries }
        if (changed.isNotEmpty()) preferences(context).edit {
            changed.forEach { (kind, entries) -> putString("list_$kind", ConfigurationJson.stored(entries)) }
        }
        // Equal replacements still invalidate requests queued against the old entry instance.
        cache.putAll(lists)
    }
}
