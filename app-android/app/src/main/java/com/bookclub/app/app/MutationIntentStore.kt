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
