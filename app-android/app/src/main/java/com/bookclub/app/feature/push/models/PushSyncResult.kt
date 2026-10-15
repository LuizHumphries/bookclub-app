package com.bookclub.app.feature.push.models

/** A result is deliberately small: no installation identifier ever crosses this boundary. */
sealed interface PushSyncResult {
    data object NothingToDo : PushSyncResult
    data object Registered : PushSyncResult
    data object Removed : PushSyncResult
    data object PermissionRequired : PushSyncResult
    data object ConfigurationUnavailable : PushSyncResult
    data object RetryableFailure : PushSyncResult
}
