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

    private object RequestOnce : Application.ActivityLifecycleCallbacks {
        private var requested = false

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
            if (requested) return
            requested = true
            activity.application.unregisterActivityLifecycleCallbacks(this)
            if (activity.checkSelfPermission(PERMISSION) != PackageManager.PERMISSION_GRANTED) {
                activity.requestPermissions(arrayOf(PERMISSION), REQUEST_CODE)
            }
        }

        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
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

        internal fun isLocalHost(baseUrl: String): Boolean {
            val host = baseUrl.toHttpUrlOrNull()?.host ?: return false
            if (host == "localhost" || host.endsWith(".local")) return true
            if (host.contains(':')) {
                // OkHttp yields IPv6 literals without brackets; getByName does no DNS for literals.
                val b = runCatching { java.net.InetAddress.getByName(host).address }.getOrNull()
                    ?: return false
                if (b.size != 16) return false
                val first = b[0].toInt() and 0xff
                val second = b[1].toInt() and 0xff
                val loopback = b.take(15).all { it.toInt() == 0 } && b[15].toInt() == 1
                return loopback ||
                    (first and 0xfe) == 0xfc || // fc00::/7 unique local
                    (first == 0xfe && (second and 0xc0) == 0x80) // fe80::/10 link-local
            }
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
