package com.bookclub.app.ui

import com.bookclub.app.app.PastReadReviewsLoadState
import com.bookclub.app.core.product.catalog.CatalogBook
import com.bookclub.app.core.product.clubs.PastReadReview
import com.bookclub.app.feature.clubs.models.hasPendingPastReadReview
import com.bookclub.app.feature.clubs.models.isPastReadReviewsLoading
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PastReadReviewFlowTest {
    @Test
    fun newMemberPendingReviewShowsTheNotice() {
        assertTrue(hasPendingPastReadReview(listOf(review(pending = true))))
    }

    @Test
    fun resolvedExistingHistoryDoesNotShowTheNotice() {
        assertFalse(hasPendingPastReadReview(listOf(review(pending = false))))
    }

    @Test
    fun loadingStateStaysVisibleAcrossInitialAndRefreshLoads() {
        assertTrue(isPastReadReviewsLoading(PastReadReviewsLoadState.Loading))
        assertTrue(isPastReadReviewsLoading(PastReadReviewsLoadState.Refreshing))
        assertFalse(isPastReadReviewsLoading(PastReadReviewsLoadState.Failed))
    }

    private fun review(pending: Boolean) = PastReadReview(
        clubBookId = "club-book-1",
        membershipId = "membership-1",
        outcome = "read",
        pendingReview = pending,
        readingRecordId = "record-1",
        pastReadAt = "2026-08-16T00:00:00Z",
        book = CatalogBook(id = "book-1", title = "A book"),
    )
}
