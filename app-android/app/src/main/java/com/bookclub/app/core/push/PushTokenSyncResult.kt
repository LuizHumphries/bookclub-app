package com.bookclub.app.core.push

/** A result is deliberately small: no installation identifier ever crosses this boundary. */
sealed interface PushTokenSyncResult {
    data object NothingToDo : PushTokenSyncResult
    data object Registered : PushTokenSyncResult
    data object Removed : PushTokenSyncResult
    data object PermissionRequired : PushTokenSyncResult
    data object ConfigurationUnavailable : PushTokenSyncResult
    data object RetryableFailure : PushTokenSyncResult
}

/**
 * Opaque session identity supplied by the session owner. The callback must only answer whether
 * this generation is still current; it must never expose a bearer or other credential here.
 */
data class PushSessionBinding(
    val accountId: String,
    val generation: Long,
    val isCurrent: () -> Boolean,
)
