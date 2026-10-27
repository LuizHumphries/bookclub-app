package com.bookclub.app.app

import com.bookclub.app.core.auth.pendingmutations.AndroidPendingMutationJournal
import com.bookclub.app.core.auth.pendingmutations.CredentialStorePendingMutationDataStore
import com.bookclub.app.core.auth.pendingmutations.PendingMutationAccountScope
import com.bookclub.app.core.auth.pendingmutations.PendingMutationExpiredError
import com.bookclub.app.core.auth.pendingmutations.PendingMutationFieldClassification
import com.bookclub.app.core.auth.pendingmutations.PendingMutationIntentDescriptor
import com.bookclub.app.core.auth.pendingmutations.PendingMutationJournal
import com.bookclub.app.core.auth.pendingmutations.PendingMutationPhase
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.security.CredentialStore
import kotlinx.coroutines.CancellationException
import java.time.Instant

// Transitional source aliases for legacy mutation callers. Persistence and account scoping
// live in core.auth.pendingmutations; these aliases do not define a second journal model.
typealias MutationFieldClassification = PendingMutationFieldClassification
typealias MutationIntent = PendingMutationIntentDescriptor
typealias MutationPhase = PendingMutationPhase
typealias MutationIntentExpiredException = PendingMutationExpiredError
typealias PendingMutationRecovery = com.bookclub.app.core.auth.pendingmutations.PendingMutationRecovery

/**
 * Adapts older controller call sites to the shared PendingMutationJournal contract. It keeps
 * only launch-local request IDs; the protected, account-scoped history has one owner in
 * [AndroidPendingMutationJournal]. New feature stores should depend on PendingMutationJournal
 * directly.
 */
class MutationIntentStore(
    private val idProvider: () -> String = ProductRepository::mutationId,
    credentialStore: CredentialStore? = null,
    private val nowEpochMillis: () -> Long = System::currentTimeMillis,
    maxEntries: Int = DEFAULT_MAX_ENTRIES,
    journal: PendingMutationJournal? = null,
    accountScope: PendingMutationAccountScope? = null,
) {
    internal val pendingMutationJournal: PendingMutationJournal = journal ?: AndroidPendingMutationJournal(
        dataStore = credentialStore?.let(::CredentialStorePendingMutationDataStore),
        nowEpochMillis = nowEpochMillis,
        maxEntries = maxEntries,
    )
    internal val pendingMutationAccountScope: PendingMutationAccountScope = accountScope
        ?: PendingMutationAccountScope(journal = pendingMutationJournal)
    private val pendingIDs = mutableMapOf<String, String>()

    var onExpired: ((PendingMutationIntentDescriptor) -> Unit)? = null

    fun setAccount(accountID: String?) {
        val previous = pendingMutationAccountScope.accountID
        pendingMutationAccountScope.bind(accountID)
        if (previous != pendingMutationAccountScope.accountID) pendingIDs.clear()
    }

    /** Legacy/unclassified intents remain launch-memory-only by design. */
    fun idFor(intent: String): String = pendingIDs.getOrPut(intent, idProvider)

    fun idFor(intent: PendingMutationIntentDescriptor): String {
        pendingIDs[intent.key]?.let { currentID ->
            if (isExpired(intent)) {
                onExpired?.invoke(intent)
                throw PendingMutationExpiredError(intent.operation, intent.target)
            }
            return currentID
        }

        val accountID = pendingMutationAccountScope.accountID
        if (intent.classification != PendingMutationFieldClassification.Safe || accountID == null) {
            return idProvider().also { pendingIDs[intent.key] = it }
        }
        if (pendingMutationJournal.isExpired(intent, accountID)) {
            onExpired?.invoke(intent)
            throw PendingMutationExpiredError(intent.operation, intent.target)
        }
        val mutationID = pendingMutationJournal.mutationID(intent, accountID) ?: idProvider()
        pendingMutationJournal.save(mutationID, intent, accountID, Instant.ofEpochMilli(nowEpochMillis()))
        pendingIDs[intent.key] = mutationID
        return mutationID
    }

    fun complete(intent: String) {
        pendingIDs.remove(intent)
    }

    fun complete(intent: PendingMutationIntentDescriptor) {
        val mutationID = pendingIDs.remove(intent.key) ?: return
        val accountID = pendingMutationAccountScope.accountID ?: return
        pendingMutationJournal.mark(
            mutationID = mutationID,
            intent = intent,
            accountID = accountID,
            phase = PendingMutationPhase.Completed,
        )
    }

    fun fail(intent: String, error: Throwable) {
        if (!error.hasAmbiguousOutcome()) complete(intent)
    }

    fun fail(intent: PendingMutationIntentDescriptor, error: Throwable) {
        if (error is PendingMutationExpiredError) return
        val mutationID = pendingIDs[intent.key] ?: return
        val accountID = pendingMutationAccountScope.accountID
        if (error.hasAmbiguousOutcome()) {
            if (intent.classification == PendingMutationFieldClassification.Safe && accountID != null) {
                pendingMutationJournal.mark(
                    mutationID = mutationID,
                    intent = intent,
                    accountID = accountID,
                    phase = PendingMutationPhase.Retryable,
                )
            }
        } else {
            complete(intent)
        }
    }

    /** Keeps a safe intent available for an explicit retry after a deterministic response. */
    internal fun retainForExplicitRetry(intent: PendingMutationIntentDescriptor) {
        if (intent.classification != PendingMutationFieldClassification.Safe) return
        val mutationID = pendingIDs[intent.key] ?: return
        val accountID = pendingMutationAccountScope.accountID ?: return
        pendingMutationJournal.mark(
            mutationID = mutationID,
            intent = intent,
            accountID = accountID,
            phase = PendingMutationPhase.Retryable,
        )
    }

    fun abandon(intent: String) {
        pendingIDs.remove(intent)
    }

    fun abandon(intent: PendingMutationIntentDescriptor) {
        val mutationID = pendingIDs.remove(intent.key) ?: return
        val accountID = pendingMutationAccountScope.accountID ?: return
        pendingMutationJournal.mark(
            mutationID = mutationID,
            intent = intent,
            accountID = accountID,
            phase = PendingMutationPhase.Abandoned,
        )
    }

    fun clear() {
        pendingIDs.clear()
        pendingMutationAccountScope.bind(null)
    }

    internal fun pendingId(intent: String): String? = pendingIDs[intent]

    internal fun latest(intent: PendingMutationIntentDescriptor): PendingMutationRecovery? {
        if (intent.classification != PendingMutationFieldClassification.Safe) return null
        val accountID = pendingMutationAccountScope.accountID ?: return null
        return pendingMutationJournal.latest(intent, accountID)
    }

    fun recoverableIntents(): List<PendingMutationRecovery> {
        val accountID = pendingMutationAccountScope.accountID ?: return emptyList()
        return pendingMutationJournal.recoverableIntents(accountID)
    }

    fun isExpired(intent: PendingMutationIntentDescriptor): Boolean {
        if (intent.classification != PendingMutationFieldClassification.Safe) return false
        val accountID = pendingMutationAccountScope.accountID ?: return false
        return pendingMutationJournal.isExpired(intent, accountID)
    }

    fun expiredIntents(): List<PendingMutationRecovery> {
        val accountID = pendingMutationAccountScope.accountID ?: return emptyList()
        return pendingMutationJournal.expiredIntents(accountID)
    }

    internal fun allIntents(): List<PendingMutationRecovery> {
        val accountID = pendingMutationAccountScope.accountID ?: return emptyList()
        return pendingMutationJournal.allIntents(accountID)
    }

    internal fun mark(recovery: PendingMutationRecovery, phase: PendingMutationPhase) {
        val accountID = pendingMutationAccountScope.accountID ?: return
        if (recovery.accountID != accountID) return
        pendingMutationJournal.mark(
            mutationID = recovery.mutationID,
            intent = PendingMutationIntentDescriptor.safe(recovery.operation, recovery.target, recovery.payload),
            accountID = accountID,
            phase = phase,
        )
        pendingIDs.remove(
            PendingMutationIntentDescriptor.safe(recovery.operation, recovery.target, recovery.payload).key,
        )
    }

    fun reconcileExpired(intent: PendingMutationIntentDescriptor): String {
        check(intent.classification == PendingMutationFieldClassification.Safe) {
            "Sensitive mutation intents are memory-only and do not need reconciliation"
        }
        check(isExpired(intent)) { "Mutation intent is not expired" }
        val accountID = pendingMutationAccountScope.accountID
            ?: error("An account is required to reconcile a mutation")
        val mutationID = idProvider()
        pendingMutationJournal.reconcileExpired(intent, accountID, mutationID, Instant.ofEpochMilli(nowEpochMillis()))
        pendingIDs[intent.key] = mutationID
        return mutationID
    }

    fun retireExpired(intent: PendingMutationIntentDescriptor): Boolean {
        if (intent.classification != PendingMutationFieldClassification.Safe) return false
        val accountID = pendingMutationAccountScope.accountID ?: return false
        if (!pendingMutationJournal.isExpired(intent, accountID)) return false
        pendingMutationJournal.retireExpired(intent, accountID)
        pendingIDs.remove(intent.key)
        return true
    }

    internal fun hasAmbiguousOutcome(error: Throwable): Boolean = error.hasAmbiguousOutcome()

    private companion object {
        const val DEFAULT_MAX_ENTRIES = 64
    }
}

private fun Throwable.hasAmbiguousOutcome(): Boolean =
    this is CancellationException ||
        (this as? ApiCallException)?.failure is ApiFailure.Transport
