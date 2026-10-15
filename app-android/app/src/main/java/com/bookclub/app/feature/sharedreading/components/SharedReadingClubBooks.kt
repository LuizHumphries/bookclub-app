package com.bookclub.app.feature.sharedreading.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.runtime.Composable
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.core.product.sharedreading.SharedReadingPoll
import com.bookclub.app.core.product.sharedreading.SharedReadingRound
import com.bookclub.app.feature.sharedreading.models.SharedReadingClubBooksPresentation
import com.bookclub.app.feature.sharedreading.models.currentSharedReadingRound
import com.bookclub.app.feature.sharedreading.models.openSharedReadingPoll
import com.bookclub.app.feature.sharedreading.models.sharedReadingClubBooksPresentation
import com.bookclub.app.feature.sharedreading.models.sharedReadingRoundNeedsParticipantSelection
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun SharedReadingClubBooks(
    snapshot: ClubSnapshot,
    rounds: List<SharedReadingRound>,
    polls: List<SharedReadingPoll>,
    hasLoaded: Boolean,
    isLoading: Boolean,
    error: String?,
    canManage: Boolean,
    canVote: Boolean,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    canAddBook: Boolean,
    onAddBook: () -> Unit,
    onChooseManual: () -> Unit,
    onChooseRandom: () -> Unit,
    onStartPoll: () -> Unit,
    onOpenPendingParticipantSelection: (SharedReadingRound) -> Unit,
) {
    val currentRound = currentSharedReadingRound(rounds)
    val openPoll = openSharedReadingPoll(polls)
    val retainedBookIds = rounds.mapTo(mutableSetOf(), SharedReadingRound::clubBookId)
    val eligibleBookCount = snapshot.books.count {
        it.state == "available" && it.id !in retainedBookIds
    }
    val presentation = sharedReadingClubBooksPresentation(
        rounds = rounds,
        polls = polls,
        canManage = canManage,
        hasLoaded = hasLoaded,
        isLoading = isLoading,
        hasError = error != null,
    )

    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        if (error != null && presentation != SharedReadingClubBooksPresentation.Unavailable) {
            BookclubNotice(error, true)
        }

        when (presentation) {
            SharedReadingClubBooksPresentation.Loading ->
                SharedReadingBooksLoadingCard(copy.text("sharedReadingLoading", language))

            is SharedReadingClubBooksPresentation.Selected -> {
                val round = currentRound?.takeIf { it.id == presentation.roundId }
                if (round == null) {
                    SharedReadingUnavailableState(error, copy, language) {
                        actions.loadSharedReadingRounds(snapshot.club.id)
                    }
                } else {
                    SharedReadingSelectedBookCard(
                        snapshot = snapshot,
                        round = round,
                        copy = copy,
                        language = language,
                        onOpenDetails = {
                            if (canVote &&
                                sharedReadingRoundNeedsParticipantSelection(
                                    round,
                                    snapshot.club.viewerMembership?.id,
                                )
                            ) {
                                onOpenPendingParticipantSelection(round)
                            } else {
                                actions.openDetail(AppRoute.ClubBook(snapshot.club.id, round.clubBookId))
                            }
                        },
                        onViewBooks = {
                            actions.showSheet(ProductSheet.ClubBooks(snapshot.club.id))
                        },
                    )
                    if (canManage && round.state in setOf("active", "scheduled")) {
                        BookclubButton(
                            label = copy.text("sharedReadingManage", language),
                            onClick = { actions.openDetail(AppRoute.SharedReading(snapshot.club.id)) },
                            variant = BookclubButtonVariant.Ghost,
                            size = BookclubButtonSize.Medium,
                            leadingIcon = Icons.Outlined.AutoStories,
                        )
                    }
                    openPoll?.let { poll ->
                        SharedReadingPollCard(
                            poll = poll,
                            books = snapshot.books,
                            canManage = canManage,
                            canVote = canVote,
                            isMutating = isMutating,
                            copy = copy,
                            language = language,
                            onChooseManual = onChooseManual,
                            onVote = { bookId ->
                                actions.castSharedReadingPollVote(snapshot.club.id, poll.id, bookId)
                            },
                            onCancel = {
                                actions.cancelSharedReadingPoll(snapshot.club.id, poll.id)
                            },
                        )
                    }
                }
            }

            is SharedReadingClubBooksPresentation.Voting -> {
                val poll = openPoll?.takeIf { it.id == presentation.pollId }
                if (poll == null) {
                    SharedReadingUnavailableState(error, copy, language) {
                        actions.loadSharedReadingRounds(snapshot.club.id)
                    }
                } else {
                    SharedReadingPollCard(
                        poll = poll,
                        books = snapshot.books,
                        canManage = canManage,
                        canVote = canVote,
                        isMutating = isMutating,
                        copy = copy,
                        language = language,
                        onChooseManual = onChooseManual,
                        onVote = { bookId ->
                            actions.castSharedReadingPollVote(snapshot.club.id, poll.id, bookId)
                        },
                        onCancel = {
                            actions.cancelSharedReadingPoll(snapshot.club.id, poll.id)
                        },
                    )
                }
            }

            SharedReadingClubBooksPresentation.ManagerSelection ->
                if (eligibleBookCount == 0) {
                    SharedReadingSelectBookCard(
                        canAddBook = canAddBook,
                        isMutating = isMutating,
                        copy = copy,
                        language = language,
                        onAddBook = onAddBook,
                    )
                } else {
                    SharedReadingManagerSelectionCard(
                        eligibleBookCount = eligibleBookCount,
                        isMutating = isMutating,
                        copy = copy,
                        language = language,
                        onChooseManual = onChooseManual,
                        onChooseRandom = onChooseRandom,
                        onStartPoll = onStartPoll,
                    )
                }

            SharedReadingClubBooksPresentation.MemberWaiting ->
                SharedReadingWaitingCard(copy, language)

            SharedReadingClubBooksPresentation.Unavailable ->
                SharedReadingUnavailableState(error, copy, language) {
                    actions.loadSharedReadingRounds(snapshot.club.id)
                }
        }
    }
}
