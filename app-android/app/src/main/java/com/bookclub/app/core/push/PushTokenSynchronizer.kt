package com.bookclub.app.core.push

import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.CredentialStore

sealed interface PushTokenSyncResult {
    data object NothingToDo : PushTokenSyncResult
    data object ProductActivationDeferred : PushTokenSyncResult
}

/**
 * The local half of registration. Transport operations now exist, but product activation,
 * permission timing, and server synchronization remain intentionally deferred. This seam keeps
 * token rotation secure without uploading a token before that decision is enabled.
 */
class PushTokenSynchronizer(
    private val credentials: CredentialStore,
) {
    fun tokenDidChange(token: String) {
        if (token.isBlank()) return
        credentials.write(CredentialKey.FcmRegistrationToken, token)
        credentials.write(CredentialKey.FcmRegistrationPending, "true")
    }

    fun synchronize(): PushTokenSyncResult {
        val pending = credentials.read(CredentialKey.FcmRegistrationPending) == "true"
        val token = credentials.read(CredentialKey.FcmRegistrationToken)
        if (!pending || token.isNullOrBlank()) return PushTokenSyncResult.NothingToDo
        return PushTokenSyncResult.ProductActivationDeferred
    }
}
