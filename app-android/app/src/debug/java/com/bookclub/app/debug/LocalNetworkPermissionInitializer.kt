package com.bookclub.app.debug

import android.app.Activity
import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.bookclub.app.BuildConfig
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Debug-only. Android 17 (API 37) blocks local-network addresses such as the emulator host alias
 * 10.0.2.2 until ACCESS_LOCAL_NETWORK is granted at runtime. This asks once per process, only when
 * the debug API base URL points at a local/private host. Release builds contain none of this.
 */
class LocalNetworkPermissionInitializer : ContentProvider() {
    override fun onCreate(): Boolean {
        val app = context?.applicationContext as? Application ?: return false
        if (Build.VERSION.SDK_INT >= 37 && isLocalHost(BuildConfig.API_BASE_URL)) {
            app.registerActivityLifecycleCallbacks(RequestOnce)
        }
        return true
    }

    /**
     * MainActivity requests POST_NOTIFICATIONS in onResume on first launch; two concurrent runtime
     * requests cancel each other. The notification dialog pauses the activity, so we ask only once the
     * activity has stayed resumed (no pause) for a settle delay after a resume.
     */
    private object RequestOnce : Application.ActivityLifecycleCallbacks {
        private val gate = LocalNetworkRequestGate()
        private val handler = Handler(Looper.getMainLooper())

        override fun onActivityPostResumed(activity: Activity) {
            gate.onResumed()
            handler.postDelayed({
                if (gate.shouldRequest()) {
                    activity.application.unregisterActivityLifecycleCallbacks(this)
                    if (activity.checkSelfPermission(PERMISSION) != PackageManager.PERMISSION_GRANTED) {
                        activity.requestPermissions(arrayOf(PERMISSION), REQUEST_CODE)
                    }
                }
            }, SETTLE_MS)
        }

        override fun onActivityPaused(activity: Activity) = gate.onPaused()

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityStopped(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }

    override fun query(u: Uri, p: Array<String>?, s: String?, a: Array<String>?, o: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int = 0

    companion object {
        const val PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"
        private const val REQUEST_CODE = 37
        private const val SETTLE_MS = 700L

        internal fun isLocalHost(baseUrl: String): Boolean {
            val host = baseUrl.toHttpUrlOrNull()?.host ?: return false
            if (host == "localhost" || host.endsWith(".local")) return true
            // Conservative: any IPv6 literal (incl. global addresses on the same Wi-Fi) may be local.
            if (host.contains(':')) return true
            val parts = host.split(".")
            val octets = parts.mapNotNull { it.toIntOrNull() }
            if (parts.size != 4 || octets.size != 4) return false
            return octets[0] == 10 || octets[0] == 127 ||
                (octets[0] == 192 && octets[1] == 168) ||
                (octets[0] == 172 && octets[1] in 16..31) ||
                (octets[0] == 169 && octets[1] == 254) ||
                (octets[0] == 100 && octets[1] in 64..127)
        }
    }
}

/** Allows the request only if the activity resumed and has not been paused since (no dialog on top). */
internal class LocalNetworkRequestGate {
    private var resumedWithoutPause = false
    fun onResumed() { resumedWithoutPause = true }
    fun onPaused() { resumedWithoutPause = false }
    fun shouldRequest(): Boolean = resumedWithoutPause
}
