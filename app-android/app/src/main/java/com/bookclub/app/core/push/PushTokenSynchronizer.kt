package com.bookclub.app.core.push

import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.CredentialStore

sealed interface PushTokenSyncResult {
    data object NothingToDo : PushTokenSyncResult
    data object BlockedByMissingContract : PushTokenSyncResult
}

/**
 * The local half of registration. There is intentionally no PushRegistrationApi yet: OpenAPI has
 * no operation to implement. This seam keeps token rotation secure without inventing transport.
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
        return PushTokenSyncResult.BlockedByMissingContract
    }
}
