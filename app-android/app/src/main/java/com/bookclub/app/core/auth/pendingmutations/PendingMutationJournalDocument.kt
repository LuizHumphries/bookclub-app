package com.bookclub.app.core.auth.pendingmutations

import kotlinx.serialization.Serializable

@Serializable
data class PendingMutationJournalDocument(
    val version: Int,
    val entries: List<PendingMutationJournalEntry>,
)
