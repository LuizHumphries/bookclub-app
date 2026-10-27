package com.bookclub.app.feature.push.services

/** Native permission is independent from account/device registration and may be requested while signed out. */
interface NotificationPermissionRuntime {
    suspend fun refreshAuthorizationStatus(): Boolean
    suspend fun requestAuthorization(): Boolean
}
