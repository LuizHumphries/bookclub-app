package com.bookclub.app.core.push

import android.content.Context
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeEmpty
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.CredentialStore
import com.google.firebase.FirebaseApp
import com.google.firebase.installations.FirebaseInstallations
import java.util.UUID
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** A result is deliberately small: no installation identifier ever crosses this boundary. */
sealed interface PushTokenSyncResult {
    data object NothingToDo : PushTokenSyncResult
    data object Registered : PushTokenSyncResult
    data object Removed : PushTokenSyncResult
    data object PermissionRequired : PushTokenSyncResult
    data object ConfigurationUnavailable : PushTokenSyncResult
    data object RetryableFailure : PushTokenSyncResult
}

interface InstallationIdProvider {
    val isConfigured: Boolean
    suspend fun installationId(): String
}

/** Firebase's FID, which is the identifier expected by PUT /v1/push-installations/current. */
class FirebaseInstallationIdProvider(context: Context) : InstallationIdProvider {
    private val appContext = context.applicationContext

    override val isConfigured: Boolean
        get() = FirebaseApp.getApps(appContext).isNotEmpty()

    override suspend fun installationId(): String = suspendCancellableCoroutine { continuation ->
        FirebaseInstallations.getInstance().id.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val id = task.result?.trim().orEmpty()
                if (id.isNotEmpty()) continuation.resume(id)
                else continuation.resumeWith(Result.failure(IllegalStateException("Firebase installation ID was empty")))
            } else {
                continuation.resumeWith(
                    Result.failure(task.exception ?: IllegalStateException("Firebase installation ID unavailable"))
                )
            }
        }
    }
}

/**
 * Owns consent, encrypted registration state, and the typed API boundary for one account.
 * FCM registration tokens are intentionally ignored: the API accepts Firebase installation
 * IDs (FIDs), and the FID is fetched only after the user has opted in.
 */
class PushTokenSynchronizer(
    private val credentials: CredentialStore,
    private val client: ApiClient? = null,
    private val installationIdProvider: InstallationIdProvider? = null,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    val isConfigured: Boolean
        get() = installationIdProvider?.isConfigured == true && client != null

    fun hasConsent(accountId: String): Boolean =
        credentials.read(CredentialKey.PushConsent) == "true" &&
            credentials.read(CredentialKey.PushConsentAccount) == accountId

    fun setConsent(accountId: String, enabled: Boolean) {
        if (enabled) {
            credentials.write(CredentialKey.PushConsent, "true")
            credentials.write(CredentialKey.PushConsentAccount, accountId)
        } else {
            credentials.write(CredentialKey.PushConsent, "false")
        }
    }

    fun tokenDidChange(@Suppress("UNUSED_PARAMETER") token: String) {
        // Firebase may rotate this token. It is not the API identifier and must never be
        // persisted or logged. Mark the FID registration stale; the next authorized
        // lifecycle pass fetches the current FID and sends only that value.
        if (credentials.read(CredentialKey.PushConsent) == "true") {
            markRegistrationPending(
                operation = RegistrationOperation.Upsert,
                accountId = credentials.read(CredentialKey.PushConsentAccount).orEmpty(),
            )
        }
    }

    fun markRegistrationPending() {
        if (credentials.read(CredentialKey.PushConsent) == "true") {
            markRegistrationPending(
                operation = RegistrationOperation.Upsert,
                accountId = credentials.read(CredentialKey.PushConsentAccount).orEmpty(),
            )
        }
    }

    suspend fun enable(accountId: String, permissionGranted: Boolean): PushTokenSyncResult {
        if (!permissionGranted) return PushTokenSyncResult.PermissionRequired
        setConsent(accountId, enabled = true)
        return synchronize(accountId, permissionGranted = true)
    }

    /**
     * Removes this account's installation before local sign-out when possible. If the
     * network is unavailable, the encrypted delete intent survives for the next launch.
     */
    suspend fun disable(accountId: String): PushTokenSyncResult {
        setConsent(accountId, enabled = false)
        return remove(accountId)
    }

    suspend fun synchronize(accountId: String, permissionGranted: Boolean): PushTokenSyncResult {
        if (!hasConsent(accountId)) {
            return if (pendingOperation(accountId) == RegistrationOperation.Delete) {
                remove(accountId)
            } else {
                PushTokenSyncResult.NothingToDo
            }
        }
        if (!permissionGranted) {
            remove(accountId)
            return PushTokenSyncResult.PermissionRequired
        }

        val provider = installationIdProvider
            ?: return PushTokenSyncResult.ConfigurationUnavailable
        if (!provider.isConfigured) return PushTokenSyncResult.ConfigurationUnavailable
        val api = client ?: return PushTokenSyncResult.ConfigurationUnavailable

        val installationId = try {
            provider.installationId()
        } catch (_: Throwable) {
            return PushTokenSyncResult.RetryableFailure
        }
        val previousId = credentials.read(CredentialKey.FirebaseInstallationId)
        val lastSynced = credentials.read(CredentialKey.PushRegistrationTimestamp)
            ?.toLongOrNull()
            ?: 0L
        val stale = nowMillis() - lastSynced >= RegistrationRefreshMillis
        val pending = pendingOperation(accountId) == RegistrationOperation.Upsert
        if (!pending && installationId == previousId && !stale) return PushTokenSyncResult.NothingToDo

        val mutationId = pendingMutation(accountId, RegistrationOperation.Upsert)
        return try {
            api.executeEmpty(
                operation = OperationId.UPSERT_PUSH_INSTALLATION,
                jsonBody = buildJsonObject {
                    put("platform", "android")
                    put("firebaseInstallationId", installationId)
                    put("clientMutationId", mutationId)
                }.toString(),
            )
            credentials.write(CredentialKey.FirebaseInstallationId, installationId)
            credentials.write(CredentialKey.PushRegistrationTimestamp, nowMillis().toString())
            clearRegistrationJournal()
            PushTokenSyncResult.Registered
        } catch (_: Throwable) {
            markRegistrationPending(RegistrationOperation.Upsert, accountId, mutationId)
            PushTokenSyncResult.RetryableFailure
        }
    }

    private suspend fun remove(accountId: String): PushTokenSyncResult {
        val api = client ?: return PushTokenSyncResult.ConfigurationUnavailable
        val mutationId = pendingMutation(accountId, RegistrationOperation.Delete)
        return try {
            api.executeEmpty(
                operation = OperationId.DELETE_PUSH_INSTALLATION,
                jsonBody = buildJsonObject { put("clientMutationId", mutationId) }.toString(),
            )
            credentials.delete(CredentialKey.FirebaseInstallationId)
            credentials.delete(CredentialKey.PushRegistrationTimestamp)
            clearRegistrationJournal()
            PushTokenSyncResult.Removed
        } catch (_: Throwable) {
            markRegistrationPending(RegistrationOperation.Delete, accountId, mutationId)
            PushTokenSyncResult.RetryableFailure
        }
    }

    private enum class RegistrationOperation { Upsert, Delete }

    private fun pendingOperation(accountId: String): RegistrationOperation? {
        if (credentials.read(CredentialKey.PushRegistrationAccount) != accountId) return null
        return when (credentials.read(CredentialKey.PushRegistrationPending)) {
            RegistrationOperation.Upsert.name -> RegistrationOperation.Upsert
            RegistrationOperation.Delete.name -> RegistrationOperation.Delete
            else -> null
        }
    }

    private fun pendingMutation(accountId: String, operation: RegistrationOperation): String {
        if (pendingOperation(accountId) == operation) {
            credentials.read(CredentialKey.PushRegistrationMutation)
                ?.takeIf(String::isNotBlank)
                ?.let { return it }
        }
        return UUID.randomUUID().toString()
    }

    private fun markRegistrationPending(
        operation: RegistrationOperation,
        accountId: String,
        mutationId: String = UUID.randomUUID().toString(),
    ) {
        credentials.write(CredentialKey.PushRegistrationPending, operation.name)
        credentials.write(CredentialKey.PushRegistrationAccount, accountId)
        credentials.write(CredentialKey.PushRegistrationMutation, mutationId)
    }

    private fun clearRegistrationJournal() {
        credentials.delete(CredentialKey.PushRegistrationPending)
        credentials.delete(CredentialKey.PushRegistrationAccount)
        credentials.delete(CredentialKey.PushRegistrationMutation)
    }

    private companion object {
        const val RegistrationRefreshMillis = 30L * 24L * 60L * 60L * 1_000L
    }
}
