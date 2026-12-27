package pl.nes0x.taskerislandintegration.tasker

import pl.nes0x.islandkit.cards.ui.R
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration

enum class TaskerXmlDefinition(val tag: String) {
    PROJECT("Project"), PROFILE("Profile"), TASK("Task"), SCENE("Scene"), METRIC("dmetric"),
}

/** Tasker stores both commands and queries as actions. State records use the condition prefix. */
enum class TaskerXmlRecord(
    val tag: String,
    val parent: TaskerXmlDefinition,
    private val prefix: String,
    private val offset: Long,
) {
    ACTION("Action", TaskerXmlDefinition.TASK, "A", 1_000L),
    EVENT("Event", TaskerXmlDefinition.PROFILE, "E", 10_000L),
    STATE("State", TaskerXmlDefinition.PROFILE, "C", 1_000L),
    ;

    fun pluginCode(packageName: String, editor: String): Int =
        (kotlin.math.abs("$prefix.$packageName.$editor".hashCode().toLong()) + offset)
            .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
}

enum class TaskerBlockType(val record: TaskerXmlRecord) {
    COMMAND(TaskerXmlRecord.ACTION),
    QUERY(TaskerXmlRecord.ACTION),
    EVENT(TaskerXmlRecord.EVENT),
    STATE(TaskerXmlRecord.STATE),
}

enum class TaskerBlock(val type: TaskerBlockType, val operation: String, val label: Int) {
    IslandAction(TaskerBlockType.COMMAND, "unified", R.string.plugin_island_action),
    IslandQuery(TaskerBlockType.QUERY, "unified_query", R.string.plugin_island_query),
    Json(TaskerBlockType.COMMAND, "json", R.string.plugin_json),
    AnyEvent(TaskerBlockType.EVENT, "any", R.string.plugin_anyevent),
    InstalledState(TaskerBlockType.STATE, "installed", R.string.plugin_installedstate),
    ConnectedState(TaskerBlockType.STATE, "connected", R.string.plugin_connectedstate),
    ForkState(TaskerBlockType.STATE, "isfork", R.string.plugin_forkstate),
    ActiveState(TaskerBlockType.STATE, "active", R.string.plugin_activestate),
    ;

    val activity get() = "pl.nes0x.taskerislandintergration.Edit$name"
}

// Names are persisted in query_type. Operations also determine Tasker output variables.
enum class IslandQueryType(val operation: String, val label: Int) {
    Installed("installed", R.string.query_installed),
    Connected("connected", R.string.query_connected),
    Version("version", R.string.query_version),
    Fork("isfork", R.string.query_fork),
    Active("active", R.string.query_active),
    Items("items", R.string.query_items),
    ;

    val output get() = if (this == Items) "items()" else operation
    val icon get() = if (this == Fork) "fork" else operation

    companion object {
        const val FIELD = "query_type"
        fun from(configuration: IslandConfiguration) =
            entries.firstOrNull { it.name == configuration[FIELD] }
    }
}

