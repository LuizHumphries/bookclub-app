package com.bookclub.app.feature.push.services

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine

/** Activity permission delivery adapter. It retains neither an Activity nor account identity. */
class AndroidNotificationPermissionRuntime(context: Context) : NotificationPermissionRuntime {
    private val context = context.applicationContext
    private var requester: (() -> Unit)? = null
    private var pending: CancellableContinuation<Boolean>? = null

    fun bindRequest(request: () -> Unit): () -> Unit {
        requester = request
        return { if (requester === request) requester = null }
    }
    fun completeRequest(permissionGranted: Boolean) {
        pending?.takeIf { it.isActive }?.resume(permissionGranted && granted())
        pending = null
    }
    override suspend fun refreshAuthorizationStatus(): Boolean = granted()
    override suspend fun requestAuthorization(): Boolean {
        if (granted()) return true
        val request = requester ?: return false
        if (pending != null) return false
        return suspendCancellableCoroutine { continuation ->
            pending = continuation
            continuation.invokeOnCancellation { if (pending === continuation) pending = null }
            request()
        }
    }
    private fun granted(): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
}
