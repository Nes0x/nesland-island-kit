package pl.nes0x.taskerislandintegration.tasker

import org.junit.Assert.assertEquals
import org.junit.Test

class TaskerBlockContractTest {
    @Test fun componentActivitiesAndOperationNamesStayCompatible() {
        val activities = mapOf(
            TaskerBlock.IslandAction to "pl.nes0x.taskerislandintergration.EditIslandAction",
            TaskerBlock.IslandQuery to "pl.nes0x.taskerislandintergration.EditIslandQuery",
            TaskerBlock.Json to "pl.nes0x.taskerislandintergration.EditJson",
            TaskerBlock.AnyEvent to "pl.nes0x.taskerislandintergration.EditAnyEvent",
            TaskerBlock.InstalledState to "pl.nes0x.taskerislandintergration.EditInstalledState",
            TaskerBlock.ConnectedState to "pl.nes0x.taskerislandintergration.EditConnectedState",
            TaskerBlock.ForkState to "pl.nes0x.taskerislandintergration.EditForkState",
            TaskerBlock.ActiveState to "pl.nes0x.taskerislandintergration.EditActiveState",
        )

        activities.forEach { (block, activity) -> assertEquals(activity, block.activity) }
        assertEquals("unified", TaskerBlock.IslandAction.operation)
        assertEquals("unified_query", TaskerBlock.IslandQuery.operation)
        assertEquals("json", TaskerBlock.Json.operation)
    }
}