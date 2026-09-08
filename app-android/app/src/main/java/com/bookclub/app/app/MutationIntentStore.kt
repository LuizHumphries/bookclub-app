package com.bookclub.app.app

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.ProductRepository
import kotlinx.coroutines.CancellationException

/**
 * Owns the idempotency key for one explicit user intent.
 *
 * A response-less request may already have committed on the server, so an explicit
 * retry replays the same key. A deterministic response ends that attempt, and dismissing
 * its UI abandons the key just like the iOS coordinators do.
 */
internal class MutationIntentStore(
    private val idProvider: () -> String = ProductRepository::mutationId,
) {
    private val pendingIds = mutableMapOf<String, String>()

    fun idFor(intent: String): String = pendingIds.getOrPut(intent, idProvider)

    fun complete(intent: String) {
        pendingIds.remove(intent)
    }

    fun fail(intent: String, error: Throwable) {
        if (!error.hasAmbiguousOutcome()) pendingIds.remove(intent)
    }

    fun abandon(intent: String) {
        pendingIds.remove(intent)
    }

    fun clear() {
        pendingIds.clear()
    }

    internal fun pendingId(intent: String): String? = pendingIds[intent]
}

private fun Throwable.hasAmbiguousOutcome(): Boolean =
    this is CancellationException ||
        (this as? ApiCallException)?.failure is ApiFailure.Transport

internal fun invitationAcceptIntent(token: String) = "invitation:accept:$token"
internal fun invitationIssueIntent(clubId: String) = "invitation:issue:$clubId"
internal fun invitationRevokeIntent(clubId: String, invitationId: String) =
    "invitation:revoke:$clubId:$invitationId"
internal fun clubCreateIntent() = "club:create"
internal fun clubLifecycleIntent(clubId: String, reopen: Boolean) =
    "club:lifecycle:$clubId:${if (reopen) "reopen" else "close"}"
internal fun clubLeaveIntent(clubId: String) = "club:leave:$clubId"
internal fun clubReadingWithdrawalIntent(clubId: String, readingId: String) =
    "club:reading:withdraw:$clubId:$readingId"
internal fun clubBookMutationIntent(clubId: String, clubBookId: String, action: String) =
    "club:book:$action:$clubId:$clubBookId"
internal fun clubTransferIntent(clubId: String, candidateId: String) =
    "club:transfer:$clubId:$candidateId"
internal fun userBookAddIntent(externalId: String) = "user-book:add:$externalId"
internal fun userBookUpdateIntent(userBookId: String, payload: String) =
    "user-book:update:$userBookId:$payload"
internal fun userBookDeleteIntent(userBookId: String) = "user-book:delete:$userBookId"
internal fun readingCreateIntent(userBookId: String) = "reading:create:$userBookId"
internal fun readingProgressIntent(recordId: String, page: Int) =
    "reading:progress:$recordId:$page"
internal fun readingTransitionIntent(recordId: String, transition: String) =
    "reading:transition:$recordId:$transition"
internal fun readingDeleteIntent(recordId: String) = "reading:delete:$recordId"
internal fun readingCorrectionCreateIntent(userBookId: String) = "reading:correction:create:$userBookId"
internal fun clubCreateMutationIntent() = "club:create"
internal fun clubDeleteIntent(clubId: String) = "club:delete:$clubId"
internal fun clubUpdateIntent(clubId: String, payload: String) = "club:update:$clubId:$payload"
internal fun membershipMutationIntent(clubId: String, membershipId: String, action: String) =
    "club:membership:$action:$clubId:$membershipId"
internal fun clubReadingCreateIntent(clubId: String, clubBookId: String, selection: String, readingRecordId: String?) =
    "club:reading:create:$clubId:$clubBookId:$selection:${readingRecordId.orEmpty()}"
internal fun sharedReadingRoundCreateIntent(clubId: String, clubBookId: String, startsAt: String?, durationDays: Int?) =
    "shared-reading:round:create:$clubId:$clubBookId:${startsAt.orEmpty()}:$durationDays"
internal fun sharedReadingPollCreateIntent(clubId: String, clubBookIds: List<String>) =
    "shared-reading:poll:create:$clubId:${clubBookIds.joinToString(",")}"
internal fun sharedReadingPollVoteIntent(clubId: String, pollId: String, clubBookId: String) =
    "shared-reading:poll:vote:$clubId:$pollId:$clubBookId"
internal fun sharedReadingPollCancelIntent(clubId: String, pollId: String) =
    "shared-reading:poll:cancel:$clubId:$pollId"
internal fun sharedReadingRoundUpdateIntent(clubId: String, roundId: String, startsAt: String, durationDays: Int) =
    "shared-reading:round:update:$clubId:$roundId:$startsAt:$durationDays"
internal fun sharedReadingRoundActionIntent(clubId: String, roundId: String, action: String, days: Int?) =
    "shared-reading:round:$action:$clubId:$roundId:$days"
