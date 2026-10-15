package com.bookclub.app.feature.clubs.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.PastReadReviewsLoadState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.app.SessionState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.sharedreading.SharedReadingRound
import com.bookclub.app.feature.clubs.detail.ClubMembersSection
import com.bookclub.app.feature.clubs.detail.ClubReadingsSection
import com.bookclub.app.feature.clubs.detail.models.clubCapabilities
import com.bookclub.app.feature.clubs.models.hasPendingPastReadReview
import com.bookclub.app.feature.clubs.models.isPastReadReviewsLoading
import com.bookclub.app.feature.sharedreading.models.currentSharedReadingRound
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.PageBackdrop

@Composable
fun ClubDetailScreen(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val clubsState = state.product.clubs
    val snapshot = clubsState.snapshots[clubId]
    val isLoading = clubId in clubsState.loadingClubIds
    val pastReadReviewLoadState = clubsState.pastReadReviewStates[clubId]
        ?: PastReadReviewsLoadState.Idle
    val isPastReadReviewLoading = isPastReadReviewsLoading(pastReadReviewLoadState)
    LaunchedEffect(clubId) {
        actions.loadClub(clubId, false)
        actions.loadPastReadReviews(clubId, false)
    }

    if (snapshot == null) {
        ClubDetailMissingState(clubId, clubsState, isLoading, copy, language, actions)
        return
    }

    val capabilities = clubCapabilities(snapshot)
    val sharedReadingRounds = clubsState.sharedReadingRounds[clubId].orEmpty()
    val sharedReadingPolls = clubsState.sharedReadingPolls[clubId].orEmpty()
    val retainedSharedBookIds = sharedReadingRounds.mapTo(mutableSetOf(), SharedReadingRound::clubBookId)
    val eligibleSharedBooks = snapshot.books.filter {
        it.state == "available" && it.id !in retainedSharedBookIds
    }
    val sharedReadingSetup = rememberClubDetailSharedReadingSetup(clubId)
    ClubDetailSharedReadingSetupEffects(
        sharedReadingSetup,
        sharedReadingRounds,
        sharedReadingPolls,
        clubsState.isMutating,
        snapshot.club.viewerMembership?.id,
    )

    LaunchedEffect(clubId, snapshot.club.readingMode) {
        if (snapshot.club.readingMode == "shared_reading") {
            actions.loadSharedReadingRounds(clubId)
        }
    }

    Box(Modifier.fillMaxSize()) {
        BookclubPage(
            flow = BookclubPageFlow.Page,
            backdrop = PageBackdrop.ClubDetail,
            isRefreshing = isLoading,
            onRefresh = {
                actions.loadClub(clubId, true)
                actions.loadPastReadReviews(clubId, true)
                if (snapshot.club.readingMode == "shared_reading") {
                    actions.loadSharedReadingRounds(clubId)
                }
            },
            bottomPadding = BookclubSpace.s1,
        ) {
            ClubDetailTopBar(
                snapshot, capabilities, state, copy, actions,
                showBookCollection = if (snapshot.club.readingMode == "shared_reading") {
                    currentSharedReadingRound(sharedReadingRounds) == null
                } else {
                    snapshot.books.count { it.state != "past_read" } <= 1
                },
            )
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg)) {
                ClubDetailHeader(
                    snapshot, copy, language,
                    hasPendingPastReadReviews = hasPendingPastReadReview(clubsState.pastReadReviews[clubId].orEmpty()),
                    pastReadReviewError = clubsState.pastReadReviewErrors[clubId],
                    isLoadingPastReadReviews = isPastReadReviewLoading,
                    mutationMessage = clubsState.mutationMessage,
                    mutationFailed = clubsState.mutationFailed,
                    onReviewPastReads = { actions.showSheet(ProductSheet.PastReadReviews(clubId)) },
                    onRetryPastReadReviews = { actions.loadPastReadReviews(clubId, true) },
                    onOpenMembers = { actions.openDetail(AppRoute.ClubMembers(clubId)) },
                    onOpenBooks = { actions.showSheet(ProductSheet.ClubBooks(clubId)) },
                    status = { ClubLifecycleStatus(clubId, clubsState, isLoading, copy, language, actions) },
                )

                ClubDetailBooksSection(
                    clubId, snapshot, capabilities, state, isLoading, sharedReadingSetup, copy, language, actions,
                )

                ClubDetailSection(copy.text("clubCompetitionTitle", language)) {
                    ClubCompetition(snapshot, copy, language)
                }

                ClubDetailSection(copy.text("clubMembersTitle", language)) {
                    ClubMembersSection(
                        snapshot,
                        capabilities,
                        copy,
                        language,
                        (state.session as? SessionState.Authenticated)?.user?.id,
                        actions,
                    )
                }

                if (snapshot.club.viewerMembership?.role in setOf("owner", "admin")) {
                    ClubDetailSection(
                        title = copy.text("clubReadingsTitle", language),
                        count = snapshot.readings.size,
                    ) {
                        ClubReadingsSection(snapshot, copy, language)
                    }
                }
            }
            Spacer(Modifier.height(BookclubSpace.bottomContentInset))
        }

        ClubDetailFloatingActions(
            clubId, capabilities, copy, language, actions,
            modifier = Modifier.align(Alignment.BottomEnd),
        )
    }

    ClubSharedReadingSheets(
        clubId, snapshot, clubsState, state.product.library.entries,
        sharedReadingSetup, eligibleSharedBooks, copy, language, actions,
    )
}
