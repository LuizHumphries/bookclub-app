package com.bookclub.app.core.auth.pendingmutations

import java.time.Instant

/** A journal entry exposed to one account for explicit recovery or reconciliation. */
data class PendingMutationRecovery(
    val accountID: String,
    val operation: String,
    val target: String,
    val payload: String? = null,
    val mutationID: String,
    val createdAt: Instant,
    val phase: PendingMutationPhase,
)
