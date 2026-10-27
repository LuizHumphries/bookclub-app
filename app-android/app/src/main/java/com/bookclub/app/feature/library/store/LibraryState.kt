package com.bookclub.app.feature.library.store

import com.bookclub.app.feature.clubs.models.ClubJoinFeedback
import com.bookclub.app.feature.clubs.models.ClubSummary
import com.bookclub.app.feature.library.models.LibraryBook

/** Immutable Compose observation snapshot of the session-owned LibraryStore projection. */
data class LibraryState(
    val books: List<LibraryBook> = emptyList(),
    val clubs: List<ClubSummary> = emptyList(),
    val clubJoinFeedback: ClubJoinFeedback? = null,
    val isLoading: Boolean = false,
    val loadFailed: Boolean = false,
    val mutationReconciliationRequired: Boolean = false,
    val clubDataRevision: Long = 0L,
    val clubDataRefreshClubIDs: Set<String> = emptySet(),
    val clubDataRefreshFailures: Set<String> = emptySet(),
    val clubDataRefreshRevisions: Map<String, Long> = emptyMap(),
    val clubDataRefreshFailureStates: Map<String, Boolean> = emptyMap(),
    val isInitialLoad: Boolean = true,
)
