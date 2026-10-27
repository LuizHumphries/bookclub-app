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

import java.time.Instant

internal fun ClubDetailViewState.showSharedReadingSetup(mode: SharedReadingSetupEntryMode) { if (canManageSharedReading && !isSubmittingSharedReading) sharedReadingSetupEntryMode = mode }
internal suspend fun ClubDetailViewState.createSharedReadingRound(bookID: String, startsAt: Instant?, duration: Int): Boolean {
    if (!canManageSharedReading || isSubmittingSharedReading || eligibleSharedReadingBooks.none { it.id == bookID }) return false
    isSubmittingSharedReading = true
    val mutationID = UUID.randomUUID().toString()
    try {
        ensureCurrentSession()
        val round = service.command("createSharedReadingRound:$clubID") { service.contractService.createSharedReadingRound(clubID, bookID, startsAt?.toString(), duration, mutationID) }
        ensureCurrentSession()
        if (round.clubId != clubID || round.clubBookId != bookID) throw ClubServiceError.unavailable
        sharedReadingRounds = listOf(round) + sharedReadingRounds.filterNot { it.id == round.id }
        sharedReadingPolls = sharedReadingPolls.filterNot { it.state == SharedReadingPollState.Open }; sharedReadingErrorMessage = null
        store.reload(); ensureCurrentSession(); toasts.show(copy.text("sharedReadingBookSelected")); return true
    } catch (_: CancellationException) { return false }
    catch (error: Throwable) { if (isCurrentSession()) sharedReadingErrorMessage = localizedAPIErrorMessage(error, copy, copy.text("sharedReadingSelectFailed")); return false }
    finally { isSubmittingSharedReading = false }
}
internal suspend fun ClubDetailViewState.createSharedReadingPoll(bookIDs: List<String>): Boolean {
    val eligible = eligibleSharedReadingBooks.map { it.id }.toSet()
    if (!canManageSharedReading || isSubmittingSharedReading || bookIDs.size !in 2..4 || bookIDs.toSet().size != bookIDs.size || !bookIDs.all { it in eligible }) return false
    isSubmittingSharedReading = true
    try {
        ensureCurrentSession()
        val poll = service.command("createSharedReadingPoll:$clubID") { service.contractService.createSharedReadingPoll(clubID, bookIDs, UUID.randomUUID().toString()) }
        ensureCurrentSession()
        if (poll.clubId != clubID || poll.state != SharedReadingPollState.Open) throw ClubServiceError.unavailable
        sharedReadingPolls = listOf(poll) + sharedReadingPolls.filterNot { it.id == poll.id || it.state == SharedReadingPollState.Open }
        sharedReadingErrorMessage = null; toasts.show(copy.text("sharedReadingPollStarted")); return true
    } catch (_: CancellationException) { return false }
    catch (error: Throwable) { if (isCurrentSession()) sharedReadingErrorMessage = localizedAPIErrorMessage(error, copy, copy.text("sharedReadingPollCreateFailed")); return false }
    finally { isSubmittingSharedReading = false }
}
internal suspend fun ClubDetailViewState.castSharedReadingPollVote(poll: APISharedReadingPoll, bookID: String) {
    if (!canVoteInSharedReadingPoll || poll.state != SharedReadingPollState.Open || poll.options.none { it.clubBookId == bookID } || isSubmittingSharedReading) return
    isSubmittingSharedReading = true
    try {
        ensureCurrentSession()
        val updated = service.command("castSharedReadingPollVote:$clubID:${poll.id}") { service.contractService.castSharedReadingPollVote(clubID, poll.id, bookID, UUID.randomUUID().toString()) }
        ensureCurrentSession()
        if (updated.id != poll.id || updated.clubId != clubID) throw ClubServiceError.unavailable
        replaceSharedReadingPoll(updated); sharedReadingErrorMessage = null; toasts.show(copy.text("sharedReadingVoteSaved"))
    } catch (_: CancellationException) { return }
    catch (error: Throwable) { if (isCurrentSession()) sharedReadingErrorMessage = localizedAPIErrorMessage(error, copy, copy.text("sharedReadingPollVoteFailed")) }
    finally { isSubmittingSharedReading = false }
}
internal suspend fun ClubDetailViewState.cancelSharedReadingPoll(poll: APISharedReadingPoll) {
    if (!canManageSharedReading || poll.state != SharedReadingPollState.Open || isSubmittingSharedReading) return
    isSubmittingSharedReading = true
    try {
        ensureCurrentSession()
        service.command("cancelSharedReadingPoll:$clubID:${poll.id}") { service.contractService.cancelSharedReadingPoll(clubID, poll.id, UUID.randomUUID().toString()) }
        ensureCurrentSession(); sharedReadingPolls = sharedReadingPolls.filterNot { it.id == poll.id }; sharedReadingErrorMessage = null; toasts.show(copy.text("sharedReadingPollCanceled"))
    } catch (_: CancellationException) { return }
    catch (error: Throwable) { if (isCurrentSession()) sharedReadingErrorMessage = localizedAPIErrorMessage(error, copy, copy.text("sharedReadingPollCancelFailed")) }
    finally { isSubmittingSharedReading = false }
}
internal fun ClubDetailViewState.replaceSharedReadingPoll(updated: APISharedReadingPoll) {
    sharedReadingPolls = if (sharedReadingPolls.any { it.id == updated.id }) sharedReadingPolls.map { if (it.id == updated.id) updated else it } else listOf(updated) + sharedReadingPolls
}
