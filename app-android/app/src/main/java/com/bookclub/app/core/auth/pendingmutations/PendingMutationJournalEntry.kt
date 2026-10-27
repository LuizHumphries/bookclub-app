package com.bookclub.app.core.auth.pendingmutations

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Persisted journal row, with the original JSON field names kept stable across the model move. */
@Serializable
data class PendingMutationJournalEntry(
    @SerialName("accountId") val accountID: String,
    val operation: String,
    val target: String,
    val payload: String? = null,
    @SerialName("mutationId") val mutationID: String,
    val createdAtEpochMillis: Long,
    val phase: PendingMutationPhase,
)
