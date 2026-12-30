package com.sameerasw.island.sdk

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.Bundle
import android.os.IBinder
import android.view.MotionEvent
import android.view.SurfaceControlViewHost

abstract class IslandProviderService : Service() {
    @Volatile
    protected var hostInfo: HostInfo? = null
        private set

    @Volatile
    protected var host: IslandHostHandle? = null
        private set

    /** Provider authors must explicitly opt in; debug or independently signed hosts are not admitted. */
    protected open val supportsNeslandHost: Boolean = false

    // This SDK exposes one attached host handle. Other granted hosts cannot control its session.
    @Volatile
    private var attachedHostPackage: String? = null

    protected open fun onHostGrantRequested(hostPackage: String): Boolean = true
    protected open fun onHostAttached(host: IslandHostHandle, info: HostInfo) {}
    protected open fun onHostDetached() {}
    protected open fun onHostInfoChanged(info: HostInfo) {}
    protected open fun onAction(itemKey: String, actionId: String) {}
    protected open fun onOptionChanged(key: String, checked: Boolean) {}
    protected open fun onRequestSurface(itemKey: String, request: SurfaceRequest, deliver: (SurfaceControlViewHost.SurfacePackage?) -> Unit) = deliver(null)
    protected open fun onResizeSurface(itemKey: String, widthPx: Int, heightPx: Int) {}
    protected open fun onReleaseSurface(itemKey: String) {}
    protected open fun onSurfaceTouch(itemKey: String, event: MotionEvent) = event.recycle()

    private val binder = object : IIslandProvider.Stub() {
        override fun getSchemaVersion(): Int = IslandSchema.VERSION

        override fun isHostAuthorized(): Boolean = isCallerAllowed()

        override fun grantHost(): Boolean {
            val hostPackage = callerHost() ?: return false
            if (!onHostGrantRequested(hostPackage)) return false
            val fingerprint = IslandIdentity.fingerprint(this@IslandProviderService, hostPackage) ?: return false
            if (hostPackage == IslandSchema.NESLAND_HOST_PACKAGE && !IslandSchema.isNeslandHost(hostPackage, fingerprint)) return false
            HostGrantStore(this@IslandProviderService).grant(hostPackage, fingerprint)
            return true
        }

        override fun revokeHost() {
            val hostPackage = callerHost() ?: return
            HostGrantStore(this@IslandProviderService).revoke(hostPackage)
            releaseHost(hostPackage)
        }

        override fun attach(host: IIslandHost, hostInfo: Bundle) {
            val hostPackage = authorizedHost() ?: return
            attachHost(hostPackage, IslandHostHandle(host), HostInfo.fromBundle(hostInfo))
        }

        override fun detach() {
            val hostPackage = authorizedHost() ?: return
            releaseHost(hostPackage)
        }

        override fun onHostInfoChanged(hostInfo: Bundle) {
            if (!isAttachedCaller()) return
            val info = HostInfo.fromBundle(hostInfo)
            this@IslandProviderService.hostInfo = info
            this@IslandProviderService.onHostInfoChanged(info)
        }

        override fun onAction(itemKey: String, actionId: String) {
            if (!isAttachedCaller()) return
            if (itemKey == IslandSchema.OPTION_ITEM) {
                val key = actionId.substringBefore('=', "")
                val value = actionId.substringAfter('=', "")
                if (key.isNotEmpty() && (value == "true" || value == "false")) {
                    this@IslandProviderService.onOptionChanged(key, value == "true")
                }
                return
            }
            this@IslandProviderService.onAction(itemKey, actionId)
        }

        override fun requestSurface(itemKey: String, request: Bundle, callback: ISurfaceCallback) {
            if (!isAttachedCaller()) return
            val parsed = SurfaceRequest.fromBundle(request)
            if (parsed == null) {
                callback.onSurface(Bundle())
                return
            }
            onRequestSurface(itemKey, parsed) { surface ->
                callback.onSurface(Bundle().apply { putParcelable(SurfaceRequest.RESULT_PACKAGE, surface) })
            }
        }

        override fun resizeSurface(itemKey: String, widthPx: Int, heightPx: Int) {
            if (!isAttachedCaller()) return
            onResizeSurface(itemKey, widthPx, heightPx)
        }

        override fun releaseSurface(itemKey: String) {
            if (!isAttachedCaller()) return
            onReleaseSurface(itemKey)
        }

        override fun onSurfaceTouch(itemKey: String, event: MotionEvent) {
            if (!isAttachedCaller()) {
                event.recycle()
                return
            }
            this@IslandProviderService.onSurfaceTouch(itemKey, event)
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onUnbind(intent: Intent?): Boolean {
        clearHost()
        return false
    }

    private fun acceptsHost(packageName: String): Boolean =
        IslandSchema.acceptsHost(
            packageName,
            if (supportsNeslandHost && packageName == IslandSchema.NESLAND_HOST_PACKAGE)
                IslandIdentity.fingerprint(this, packageName) else null,
            supportsNeslandHost,
        )

    private fun callerHost(): String? =
        packageManager.getPackagesForUid(Binder.getCallingUid())?.firstOrNull(::acceptsHost)

    private fun authorizedHost(): String? {
        val packages = packageManager.getPackagesForUid(Binder.getCallingUid()) ?: return null
        val grants = HostGrantStore(this)
        return packages.firstOrNull { acceptsHost(it) && grants.isAuthorized(it) }
    }

    private fun isCallerAllowed(): Boolean = authorizedHost() != null

    private fun isAttachedCaller(): Boolean =
        authorizedHost()?.let { !supportsNeslandHost || it == attachedHostPackage } == true

    @Synchronized
    private fun attachHost(packageName: String, handle: IslandHostHandle, info: HostInfo) {
        if (attachedHostPackage != null && attachedHostPackage != packageName) clearHost()
        attachedHostPackage = packageName
        host = handle
        hostInfo = info
        onHostAttached(handle, info)
    }

    @Synchronized
    private fun releaseHost(packageName: String) {
        if (attachedHostPackage == packageName) clearHost()
    }

    @Synchronized
    private fun clearHost() {
        val hadHost = attachedHostPackage != null
        attachedHostPackage = null
        host = null
        hostInfo = null
        if (hadHost || !supportsNeslandHost) onHostDetached()
    }
}
