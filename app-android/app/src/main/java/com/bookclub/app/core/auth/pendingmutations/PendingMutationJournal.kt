package com.bookclub.app.core.auth.pendingmutations

import java.time.Instant

/** Account-scoped persistence contract shared by mutation owners. */
interface PendingMutationJournal {
    fun mutationID(intent: PendingMutationIntentDescriptor, accountID: String): String?

    fun latest(
        intent: PendingMutationIntentDescriptor,
        accountID: String,
    ): PendingMutationRecovery?

    fun save(
        mutationID: String,
        intent: PendingMutationIntentDescriptor,
        accountID: String,
        createdAt: Instant,
    )

    fun mark(
        mutationID: String,
        intent: PendingMutationIntentDescriptor,
        accountID: String,
        phase: PendingMutationPhase,
    )

    fun isExpired(intent: PendingMutationIntentDescriptor, accountID: String): Boolean

    fun reconcileExpired(
        intent: PendingMutationIntentDescriptor,
        accountID: String,
        newMutationID: String,
        createdAt: Instant,
    )

    fun retireExpired(intent: PendingMutationIntentDescriptor, accountID: String)

    fun expiredIntents(accountID: String): List<PendingMutationRecovery>

    fun recoverableIntents(accountID: String): List<PendingMutationRecovery>

    fun allIntents(accountID: String): List<PendingMutationRecovery>

    fun clear(accountID: String)
}
