package com.bookclub.app.feature.clubs.detail

import androidx.compose.runtime.*
import com.bookclub.app.core.auth.AuthService
import com.bookclub.app.core.copy.*
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.detail.models.*
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.feature.clubs.books.management.models.*
import com.bookclub.app.feature.clubs.lifecycle.*
import com.bookclub.app.feature.clubs.lifecycle.state.ClubLifecycleCoordinator
import com.bookclub.app.feature.clubs.lifecycle.models.*
import com.bookclub.app.feature.clubs.lifecycle.leave.*
import com.bookclub.app.feature.clubs.lifecycle.leave.models.*
import com.bookclub.app.feature.clubs.lifecycle.leave.state.ClubLeaveCoordinator
import com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.state.*
import com.bookclub.app.feature.library.store.*
import com.bookclub.app.feature.search.services.BookSearchService
import com.bookclub.app.feature.sharedreading.models.*
import com.bookclub.app.feature.clubs.vault.models.isRetryableShelfMutationError
import com.bookclub.app.ui.theme.BookclubToastCenter
import kotlinx.coroutines.*
import java.util.UUID

internal fun ClubDetailViewState.canReportMembership(membership: APIClubMembership): Boolean {
    val viewer = club?.viewerMembership?.id ?: return false
    if (membership.id == viewer || authService.currentUser?.id?.let { membership.user?.id == it } == true) return false
    return true
}
internal fun ClubDetailViewState.queueSafetyReport(target: SafetyReportTarget) { pendingSafetyReportTarget = target; selectedMembership = null }
internal suspend fun ClubDetailViewState.loadPastReadReviews() {
    val generation = ++pastReadReviewLoadGeneration; isLoadingPastReadReviews = true
    try {
        ensureCurrentSession(); val reviews = service.listPastReadReviews(clubID); ensureCurrentSession()
        if (!isCurrentSession() || pastReadReviewLoadGeneration != generation) return
        pastReadReviews = reviews; pastReadReviewErrorMessage = null
    } catch (_: CancellationException) { return }
    catch (error: Throwable) {
        if (!isCurrentSession() || pastReadReviewLoadGeneration != generation) return
        if (((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue == "NOT_FOUND") { handleDeletedClub(); return }
        pastReadReviewErrorMessage = localizedAPIErrorMessage(error, copy, copy.text("clubPastReadReviewError"))
    } finally { if (pastReadReviewLoadGeneration == generation) isLoadingPastReadReviews = false }
}
internal suspend fun ClubDetailViewState.resolvePastReadReview(review: APIPastReadReview, outcome: String) {
    if (resolvingPastReadReviewID != null) return
    val key = "$clubID:${review.clubBookId}:${review.membershipId}:$outcome"
    val mutationID = pastReadReviewMutationIDs.getOrPut(key) { UUID.randomUUID().toString() }; resolvingPastReadReviewID = review.id
    try {
        ensureCurrentSession(); val updated = service.resolvePastReadReview(clubID, review.clubBookId, outcome, mutationID); ensureCurrentSession()
        pastReadReviewMutationIDs.remove(key)
        pastReadReviews = if (pastReadReviews.any { it.id == updated.id }) pastReadReviews.map { if (it.id == updated.id) updated else it } else pastReadReviews + updated
        store.reload(); ensureCurrentSession(); loadPastReadReviews(); ensureCurrentSession(); toasts.show(copy.text("clubPastReadReviewResolved"))
    } catch (_: CancellationException) { return }
    catch (error: Throwable) {
        if (!isRetryableShelfMutationError(error)) pastReadReviewMutationIDs.remove(key)
        pastReadReviewErrorMessage = localizedAPIErrorMessage(error, copy, copy.text("clubPastReadReviewDecisionFailed"))
    } finally { resolvingPastReadReviewID = null }
}
internal suspend fun ClubDetailViewState.refreshClubDetail() = coroutineScope {
    val review = async { loadPastReadReviews() }; val detail = async { lifecycle.refresh() }
    val shared = if (isSharedReadingMode) async { loadSharedReadingOverview() } else null
    detail.await(); shared?.await(); review.await(); Unit
}
internal suspend fun ClubDetailViewState.resumeClubReading(reading: APIClubReading) {
    if (club?.readingMode == ClubReadingMode.SharedReading.rawValue || !surfaceCapabilities.allowsMutation(surfaceCapabilities.canStartClubReading) || reading.lifecycle != "suspended" || reading.outcome != null || resumingReadingID != null) return
    resumingReadingID = reading.id
    try {
        ensureCurrentSession(); val updated = service.command("activateClubReading:$clubID:${reading.id}") { service.contractService.activateClubReading(clubID, reading.id, UUID.randomUUID().toString()) }
        ensureCurrentSession(); if (updated.id != reading.id || updated.clubMembershipId != reading.clubMembershipId || updated.clubBookId != reading.clubBookId) throw ClubServiceError.unavailable
        projection.readings = listOf(updated) + projection.readings.filterNot { it.id == updated.id }
        store.reload(); ensureCurrentSession(); toasts.show(copy.text("clubReadingResumed"))
    } catch (_: CancellationException) { return }
    catch (error: Throwable) { toasts.show(localizedAPIErrorMessage(error, copy, copy.text("clubReadingResumeFailed")), true) }
    finally { resumingReadingID = null }
}
