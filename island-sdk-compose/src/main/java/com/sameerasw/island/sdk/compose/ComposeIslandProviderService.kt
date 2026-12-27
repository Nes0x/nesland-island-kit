package com.sameerasw.island.sdk.compose

import android.os.Handler
import android.os.Looper
import android.os.RemoteException
import android.view.MotionEvent
import android.view.SurfaceControlViewHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import com.sameerasw.island.sdk.HostInfo
import com.sameerasw.island.sdk.IslandHostHandle
import com.sameerasw.island.sdk.IslandProviderService
import com.sameerasw.island.sdk.SurfaceRequest

abstract class ComposeIslandProviderService : IslandProviderService() {
    private val main = Handler(Looper.getMainLooper())
    private val surfaces = HashMap<String, IslandSurface>()
    private var surfaceOwner: IslandHostHandle? = null
    private var destroyed = false

    protected val hostInfoState = mutableStateOf<HostInfo?>(null)

    @Composable
    protected abstract fun ExpandedContent(itemKey: String)

    protected open fun onAttached(host: IslandHostHandle, info: HostInfo) {}
    protected open fun onInfoChanged(info: HostInfo) {}

    final override fun onHostAttached(host: IslandHostHandle, info: HostInfo) {
        main.post {
            if (destroyed || this.host !== host) return@post
            if (surfaceOwner !== host) releaseSurfaces()
            surfaceOwner = host
            hostInfoState.value = info
        }
        onAttached(host, info)
    }

    final override fun onHostInfoChanged(info: HostInfo) {
        val owner = host
        main.post { if (isCurrent(owner)) hostInfoState.value = info }
        onInfoChanged(info)
    }

    protected open fun hasExpandedContent(itemKey: String): Boolean = true

    override fun onRequestSurface(
        itemKey: String,
        request: SurfaceRequest,
        deliver: (SurfaceControlViewHost.SurfacePackage?) -> Unit,
    ) {
        val owner = host
        main.post {
            if (!isCurrent(owner)) {
                deliverSafely(null, deliver)
                return@post
            }
            surfaces.remove(itemKey)?.release()
            if (!hasExpandedContent(itemKey) || request.widthPx <= 0 || request.heightPx <= 0) {
                deliverSafely(null, deliver)
                return@post
            }
            val surface = IslandSurface(this, request) { ExpandedContent(itemKey) }
            val result = surface.surfacePackage.takeIf { isCurrent(owner) }
            val delivered = deliverSafely(result, deliver)
            if (result != null && delivered && isCurrent(owner)) surfaces[itemKey] = surface
            else surface.release()
        }
    }

    private fun isCurrent(owner: IslandHostHandle?) =
        !destroyed && owner != null && host === owner && surfaceOwner === owner

    private fun deliverSafely(
        result: SurfaceControlViewHost.SurfacePackage?,
        deliver: (SurfaceControlViewHost.SurfacePackage?) -> Unit,
    ): Boolean = try {
        deliver(result)
        true
    } catch (_: RemoteException) {
        // The requesting process can disappear while the surface is being created.
        false
    }

    override fun onResizeSurface(itemKey: String, widthPx: Int, heightPx: Int) {
        val owner = host
        main.post {
            if (isCurrent(owner) && widthPx > 0 && heightPx > 0) surfaces[itemKey]?.resize(widthPx, heightPx)
        }
    }

    override fun onReleaseSurface(itemKey: String) {
        val owner = host
        main.post { if (isCurrent(owner)) surfaces.remove(itemKey)?.release() }
    }

    override fun onSurfaceTouch(itemKey: String, event: MotionEvent) {
        val owner = host
        val accepted = main.post {
            try {
                if (isCurrent(owner)) surfaces[itemKey]?.dispatchTouch(event)
            } finally {
                event.recycle()
            }
        }
        if (!accepted) event.recycle()
    }

    private fun releaseSurfaces() {
        surfaceOwner = null
        surfaces.values.forEach { it.release() }
        surfaces.clear()
        hostInfoState.value = null
    }

    override fun onHostDetached() {
        main.post { if (host == null) releaseSurfaces() }
    }

    override fun onDestroy() {
        destroyed = true
        releaseSurfaces()
        super.onDestroy()
    }
}
