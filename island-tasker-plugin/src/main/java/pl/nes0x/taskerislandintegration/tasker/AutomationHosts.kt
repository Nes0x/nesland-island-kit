package pl.nes0x.taskerislandintegration.tasker

import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.joaomgcd.taskerpluginlibrary.TaskerPluginConstants
import net.dinglisch.android.tasker.TaskerPlugin

/** Explicit Tasker/Locale plugin hosts. Clients still own their credentials and raw broadcasts. */
object AutomationHosts {
    const val TASKER = "net.dinglisch.android.taskerm"
    const val MACRODROID = "com.arlosoft.macrodroid"
    const val AUTOMATE = "com.llamalab.automate"

    val packages = listOf(TASKER, MACRODROID, AUTOMATE)

    fun accepts(caller: String?): Boolean = caller != null && caller in packages

    fun forEachQueryHost(send: (String) -> Unit) {
        for (host in packages) {
            try {
                send(host)
            } catch (_: SecurityException) {
                // A restricted recipient must not prevent delivery to the others.
            }
        }
    }
}

/** State refreshes carry no data. Events carry only a lookup key for the authorized query. */
fun requestPluginQuery(context: Context, activity: String, nonceKey: String, nonce: String?) {
    AutomationHosts.forEachQueryHost { host ->
        val request = Intent(TaskerPluginConstants.ACTION_REQUEST_QUERY).setPackage(host)
            .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            .putExtra(TaskerPluginConstants.EXTRA_ACTIVITY, activity)
        if (nonce != null) {
            TaskerPlugin.Event.addPassThroughMessageID(request)
            TaskerPlugin.Event.addPassThroughData(request, Bundle().apply { putString(nonceKey, nonce) })
        }
        context.sendBroadcast(request)
    }
}
