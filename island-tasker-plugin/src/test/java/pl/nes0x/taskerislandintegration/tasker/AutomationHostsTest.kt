package pl.nes0x.taskerislandintegration.tasker

import org.junit.Assert.*
import org.junit.Test

class AutomationHostsTest {
    @Test fun onlyExplicitEditorCallersAreEligible() {
        assertEquals(listOf("net.dinglisch.android.taskerm", "com.arlosoft.macrodroid", "com.llamalab.automate"), AutomationHosts.packages)
        AutomationHosts.packages.forEach { assertTrue(AutomationHosts.accepts(it)) }
        listOf(null, "", "com.twofortyfouram.locale", "com.llamalab.automate.fake").forEach {
            assertFalse(AutomationHosts.accepts(it))
        }
    }

    @Test fun aRestrictedHostCannotBlockOtherEditors() {
        val sent = mutableListOf<String>()
        AutomationHosts.forEachQueryHost { if (it == AutomationHosts.MACRODROID) throw SecurityException() else sent += it }
        assertEquals(listOf(AutomationHosts.TASKER, AutomationHosts.AUTOMATE), sent)
    }
}
