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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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

/**
 * Opaque session identity supplied by the session owner. The callback must only answer whether
 * this generation is still current; it must never expose a bearer or other credential here.
 */
data class PushSessionBinding(
    val accountId: String,
    val generation: Long,
    val isCurrent: () -> Boolean,
)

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
 *
 * The API mutation is serialized because lifecycle callbacks, settings actions, and Firebase
 * callbacks can all arrive concurrently. The revision counter covers the one callback that
 * cannot suspend ([tokenDidChange]): an older in-flight request must not clear a journal entry
 * created after that request started.
 */
class PushTokenSynchronizer(
    private val credentials: CredentialStore,
    private val client: ApiClient? = null,
    private val installationIdProvider: InstallationIdProvider? = null,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    private val operationMutex = Mutex()
    private val stateLock = Any()

    /** Incremented by non-suspending callers when they change the push state. */
    @Volatile
    private var stateRevision = 0L

    private var lastAttemptedSessionAccount: String? = null
    private var lastAttemptedSessionGeneration: Long? = null

    val isConfigured: Boolean
        get() = installationIdProvider?.isConfigured == true && client != null

    fun hasConsent(accountId: String): Boolean = synchronized(stateLock) {
        hasConsentLocked(accountId)
    }

    fun setConsent(accountId: String, enabled: Boolean) = synchronized(stateLock) {
        if (enabled) {
            val previousSyncedAccount = credentials.read(CredentialKey.PushRegistrationSyncedAccount)
            if (previousSyncedAccount != accountId) {
                // A cached registration for another account must never suppress this account's
                // first upsert. Keep any pending delete journal intact for its original account.
                clearSyncedRegistrationLocked()
            }
            credentials.write(CredentialKey.PushConsent, "true")
            credentials.write(CredentialKey.PushConsentAccount, accountId)
        } else {
            credentials.write(CredentialKey.PushConsent, "false")
            credentials.delete(CredentialKey.PushConsentAccount)
            // The server-side delete is journaled by disable/remove. Clearing the local cache
            // immediately prevents a later account from inheriting this account's registration.
            clearSyncedRegistrationLocked()
        }
        stateRevision += 1
    }

    fun tokenDidChange(@Suppress("UNUSED_PARAMETER") token: String) {
        // Firebase may rotate this token. It is not the API identifier and must never be
        // persisted or logged. Mark the FID registration stale; the next authorized
        // lifecycle pass fetches the current FID and sends only that value.
        synchronized(stateLock) {
            val accountId = consentAccountLocked() ?: return
            val mutationId = reusablePendingMutationLocked(accountId, RegistrationOperation.Upsert)
                ?: UUID.randomUUID().toString()
            val pendingInstallationId = if (
                pendingOperationLocked(accountId) == RegistrationOperation.Upsert
            ) {
                credentials.read(CredentialKey.PushRegistrationInstallationId)
            } else {
                null
            }
            markRegistrationPendingLocked(
                operation = RegistrationOperation.Upsert,
                accountId = accountId,
                mutationId = mutationId,
                installationId = pendingInstallationId,
            )
            stateRevision += 1
        }
    }

    fun markRegistrationPending() {
        synchronized(stateLock) {
            val accountId = consentAccountLocked() ?: return
            val mutationId = reusablePendingMutationLocked(accountId, RegistrationOperation.Upsert)
                ?: UUID.randomUUID().toString()
            val pendingInstallationId = if (
                pendingOperationLocked(accountId) == RegistrationOperation.Upsert
            ) {
                credentials.read(CredentialKey.PushRegistrationInstallationId)
            } else {
                null
            }
            markRegistrationPendingLocked(
                operation = RegistrationOperation.Upsert,
                accountId = accountId,
                mutationId = mutationId,
                installationId = pendingInstallationId,
            )
            stateRevision += 1
        }
    }

    suspend fun enable(
        accountId: String,
        permissionGranted: Boolean,
        sessionBinding: PushSessionBinding,
    ): PushTokenSyncResult {
        if (!permissionGranted) return PushTokenSyncResult.PermissionRequired
        return operationMutex.withLock {
            if (!sessionIsCurrent(accountId, sessionBinding)) return@withLock PushTokenSyncResult.NothingToDo
            setConsent(accountId, enabled = true)
            synchronizeLocked(accountId, permissionGranted = true, sessionBinding = sessionBinding)
        }
    }

    /**
     * Removes this account's installation before local sign-out when possible. If the
     * network is unavailable, the encrypted delete intent survives for the next launch.
     */
    suspend fun disable(
        accountId: String,
        sessionBinding: PushSessionBinding,
    ): PushTokenSyncResult = operationMutex.withLock {
        if (!sessionIsCurrent(accountId, sessionBinding)) return@withLock PushTokenSyncResult.NothingToDo
        setConsent(accountId, enabled = false)
        removeLocked(accountId, sessionBinding)
    }

    suspend fun synchronize(
        accountId: String,
        permissionGranted: Boolean,
        sessionBinding: PushSessionBinding,
    ): PushTokenSyncResult =
        operationMutex.withLock {
            synchronizeLocked(accountId, permissionGranted, sessionBinding)
        }

    private suspend fun synchronizeLocked(
        accountId: String,
        permissionGranted: Boolean,
        sessionBinding: PushSessionBinding,
    ): PushTokenSyncResult {
        if (!sessionIsCurrent(accountId, sessionBinding)) return PushTokenSyncResult.NothingToDo
        val hasConsent = synchronized(stateLock) { hasConsentLocked(accountId) }
        if (!hasConsent) {
            val deletePending = synchronized(stateLock) {
                pendingOperationLocked(accountId) == RegistrationOperation.Delete
            }
            return if (deletePending) removeLocked(accountId, sessionBinding) else PushTokenSyncResult.NothingToDo
        }
        if (!permissionGranted) {
            removeLocked(accountId, sessionBinding)
            return PushTokenSyncResult.PermissionRequired
        }

        val provider = installationIdProvider
            ?: return PushTokenSyncResult.ConfigurationUnavailable
        if (!provider.isConfigured) return PushTokenSyncResult.ConfigurationUnavailable
        val api = client
            ?: return PushTokenSyncResult.ConfigurationUnavailable

        val installationId = try {
            provider.installationId()
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            return PushTokenSyncResult.RetryableFailure
        }

        if (!sessionIsCurrent(accountId, sessionBinding)) return PushTokenSyncResult.NothingToDo

        val attempt = synchronized(stateLock) {
            if (!hasConsentLocked(accountId) || !sessionBindingMatches(accountId, sessionBinding)) {
                return@synchronized null
            }

            val syncedAccount = credentials.read(CredentialKey.PushRegistrationSyncedAccount)
            val previousId = if (syncedAccount == accountId) {
                credentials.read(CredentialKey.FirebaseInstallationId)
            } else {
                null
            }
            val lastSynced = if (syncedAccount == accountId) {
                credentials.read(CredentialKey.PushRegistrationTimestamp)?.toLongOrNull() ?: 0L
            } else {
                0L
            }
            val stale = nowMillis() - lastSynced >= RegistrationRefreshMillis
            val pending = pendingOperationLocked(accountId) == RegistrationOperation.Upsert
            val forceForSession = sessionBinding.let {
                it.accountId != lastAttemptedSessionAccount ||
                    it.generation != lastAttemptedSessionGeneration
            }
            if (!forceForSession && !pending && installationId == previousId && !stale) {
                return@synchronized null
            }

            // Persist the attempted FID before the network call. A retry may reuse its
            // mutation ID only when the newly fetched FID exactly matches this value.
            val mutationId = pendingMutationLocked(
                accountId = accountId,
                operation = RegistrationOperation.Upsert,
                installationId = installationId,
                forceNewMutation = forceForSession,
            )
            markRegistrationPendingLocked(
                operation = RegistrationOperation.Upsert,
                accountId = accountId,
                mutationId = mutationId,
                installationId = installationId,
            )
            sessionBinding.let {
                lastAttemptedSessionAccount = it.accountId
                lastAttemptedSessionGeneration = it.generation
            }
            UpsertAttempt(mutationId = mutationId, revision = stateRevision)
        } ?: return PushTokenSyncResult.NothingToDo

        if (!sessionIsCurrent(accountId, sessionBinding)) return PushTokenSyncResult.NothingToDo

        return try {
            api.executeEmpty(
                operation = OperationId.UPSERT_PUSH_INSTALLATION,
                jsonBody = buildJsonObject {
                    put("platform", "android")
                    put("firebaseInstallationId", installationId)
                    put("clientMutationId", attempt.mutationId)
                }.toString(),
            )
            if (!sessionIsCurrent(accountId, sessionBinding)) {
                PushTokenSyncResult.NothingToDo
            } else {
                synchronized(stateLock) {
                    if (stateRevision != attempt.revision || !hasConsentLocked(accountId)) {
                        // A newer consent/token callback owns the journal now. Do not let an older
                        // request clear its pending work or cache the wrong account/FID.
                        PushTokenSyncResult.NothingToDo
                    } else {
                        credentials.write(CredentialKey.FirebaseInstallationId, installationId)
                        credentials.write(CredentialKey.PushRegistrationSyncedAccount, accountId)
                        credentials.write(CredentialKey.PushRegistrationTimestamp, nowMillis().toString())
                        clearRegistrationJournalLocked()
                        PushTokenSyncResult.Registered
                    }
                }
            }
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            // The attempted FID and mutation ID are already journaled. Keep them for a retry
            // unless a newer callback has replaced the journal while the request was in flight.
            PushTokenSyncResult.RetryableFailure
        }
    }

    private suspend fun removeLocked(
        accountId: String,
        sessionBinding: PushSessionBinding,
    ): PushTokenSyncResult {
        val attempt = synchronized(stateLock) {
            val mutationId = pendingMutationLocked(
                accountId = accountId,
                operation = RegistrationOperation.Delete,
                installationId = null,
            )
            markRegistrationPendingLocked(
                operation = RegistrationOperation.Delete,
                accountId = accountId,
                mutationId = mutationId,
                installationId = null,
            )
            DeleteAttempt(mutationId = mutationId, revision = stateRevision)
        }
        val api = client ?: return PushTokenSyncResult.ConfigurationUnavailable

        if (!sessionIsCurrent(accountId, sessionBinding)) return PushTokenSyncResult.NothingToDo

        return try {
            api.executeEmpty(
                operation = OperationId.DELETE_PUSH_INSTALLATION,
                jsonBody = buildJsonObject { put("clientMutationId", attempt.mutationId) }.toString(),
            )
            if (!sessionIsCurrent(accountId, sessionBinding)) {
                PushTokenSyncResult.NothingToDo
            } else {
                synchronized(stateLock) {
                    if (stateRevision != attempt.revision) {
                        PushTokenSyncResult.NothingToDo
                    } else {
                        clearSyncedRegistrationLocked()
                        clearRegistrationJournalLocked()
                        if (sessionBinding.accountId == accountId) {
                            lastAttemptedSessionAccount = null
                            lastAttemptedSessionGeneration = null
                        }
                        PushTokenSyncResult.Removed
                    }
                }
            }
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            PushTokenSyncResult.RetryableFailure
        }
    }

    private enum class RegistrationOperation { Upsert, Delete }

    private data class UpsertAttempt(val mutationId: String, val revision: Long)

    private data class DeleteAttempt(val mutationId: String, val revision: Long)

    private fun hasConsentLocked(accountId: String): Boolean =
        credentials.read(CredentialKey.PushConsent) == "true" &&
            credentials.read(CredentialKey.PushConsentAccount) == accountId

    private fun consentAccountLocked(): String? =
        if (credentials.read(CredentialKey.PushConsent) == "true") {
            credentials.read(CredentialKey.PushConsentAccount)?.takeIf(String::isNotBlank)
        } else {
            null
        }

    private fun pendingOperationLocked(accountId: String): RegistrationOperation? {
        if (credentials.read(CredentialKey.PushRegistrationAccount) != accountId) return null
        return when (credentials.read(CredentialKey.PushRegistrationPending)) {
            RegistrationOperation.Upsert.name -> RegistrationOperation.Upsert
            RegistrationOperation.Delete.name -> RegistrationOperation.Delete
            else -> null
        }
    }

    private fun existingPendingMutationLocked(
        accountId: String,
        operation: RegistrationOperation,
    ): String? = if (pendingOperationLocked(accountId) == operation) {
        credentials.read(CredentialKey.PushRegistrationMutation)
            ?.takeIf(String::isNotBlank)
    } else {
        null
    }

    private fun reusablePendingMutationLocked(
        accountId: String,
        operation: RegistrationOperation,
    ): String? {
        val mutationId = existingPendingMutationLocked(accountId, operation) ?: return null
        val createdAt = credentials.read(CredentialKey.PushRegistrationMutationTimestamp)
            ?.toLongOrNull()
            ?: return null
        val age = nowMillis() - createdAt
        return mutationId.takeIf { age in 0 until MutationReuseMillis }
    }

    private fun pendingMutationLocked(
        accountId: String,
        operation: RegistrationOperation,
        installationId: String?,
        forceNewMutation: Boolean = false,
    ): String {
        if (forceNewMutation) return UUID.randomUUID().toString()
        val existing = reusablePendingMutationLocked(accountId, operation)
            ?: return UUID.randomUUID().toString()
        if (operation != RegistrationOperation.Upsert) return existing
        val pendingInstallationId = credentials.read(CredentialKey.PushRegistrationInstallationId)
        return existing.takeIf { pendingInstallationId == installationId } ?: UUID.randomUUID().toString()
    }

    private fun markRegistrationPendingLocked(
        operation: RegistrationOperation,
        accountId: String,
        mutationId: String,
        installationId: String?,
    ) {
        val previousMutation = credentials.read(CredentialKey.PushRegistrationMutation)
        val previousTimestamp = credentials.read(CredentialKey.PushRegistrationMutationTimestamp)
        credentials.write(CredentialKey.PushRegistrationPending, operation.name)
        credentials.write(CredentialKey.PushRegistrationAccount, accountId)
        credentials.write(CredentialKey.PushRegistrationMutation, mutationId)
        if (previousMutation != mutationId || previousTimestamp == null) {
            credentials.write(CredentialKey.PushRegistrationMutationTimestamp, nowMillis().toString())
        }
        if (operation == RegistrationOperation.Upsert && installationId != null) {
            credentials.write(CredentialKey.PushRegistrationInstallationId, installationId)
        } else {
            credentials.delete(CredentialKey.PushRegistrationInstallationId)
        }
    }

    private fun clearRegistrationJournalLocked() {
        credentials.delete(CredentialKey.PushRegistrationPending)
        credentials.delete(CredentialKey.PushRegistrationAccount)
        credentials.delete(CredentialKey.PushRegistrationMutation)
        credentials.delete(CredentialKey.PushRegistrationInstallationId)
        credentials.delete(CredentialKey.PushRegistrationMutationTimestamp)
    }

    private fun clearSyncedRegistrationLocked() {
        credentials.delete(CredentialKey.FirebaseInstallationId)
        credentials.delete(CredentialKey.PushRegistrationSyncedAccount)
        credentials.delete(CredentialKey.PushRegistrationTimestamp)
    }

    private fun sessionIsCurrent(accountId: String, binding: PushSessionBinding): Boolean =
        sessionBindingMatches(accountId, binding)

    private fun sessionBindingMatches(accountId: String, binding: PushSessionBinding): Boolean =
        binding.accountId == accountId && binding.isCurrent()

    private companion object {
        const val RegistrationRefreshMillis = 24L * 60L * 60L * 1_000L
        const val MutationReuseMillis = 3L * 24L * 60L * 60L * 1_000L
    }
}
