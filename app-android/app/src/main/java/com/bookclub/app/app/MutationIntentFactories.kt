package com.bookclub.app.app

import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.reactions.*

internal fun invitationAcceptIntent(token: String) =
    MutationIntent.sensitive("invitation.accept", "invitation-token", token)
internal fun invitationIssueIntent(clubId: String) = MutationIntent.safe("invitation.issue", clubId)
internal fun invitationRevokeIntent(clubId: String, invitationId: String) =
    MutationIntent.safe("invitation.revoke", "$clubId/$invitationId")
internal fun clubCreateIntent() = MutationIntent.sensitive("club.create", "new-club")
internal fun clubLifecycleIntent(clubId: String, reopen: Boolean) =
    MutationIntent.safe("club.lifecycle", clubId, if (reopen) "reopen" else "close")
internal fun clubLeaveIntent(clubId: String) = MutationIntent.safe("club.leave", clubId)
internal fun clubReadingWithdrawalIntent(clubId: String, readingId: String) =
    MutationIntent.safe("club.reading.withdraw", "$clubId/$readingId")
internal fun clubBookMutationIntent(clubId: String, clubBookId: String, action: String) =
    MutationIntent.safe("club.book.$action", "$clubId/$clubBookId")
internal fun clubBookCreateIntent(clubId: String, source: String, externalId: String, action: String = "create") =
    MutationIntent.safe("club.book.$action", clubId, "$source:$externalId")
internal fun clubTransferIntent(clubId: String, candidateId: String) =
    MutationIntent.safe("club.transfer", "$clubId/$candidateId")
internal fun userBookAddIntent(externalId: String) =
    MutationIntent.safe("user-book.add", "external-book", externalId)
internal fun userBookUpdateIntent(userBookId: String, payload: String) =
    MutationIntent.sensitive("user-book.update", userBookId, payload)
internal fun userBookAnnotationCreateIntent(
    userBookId: String,
    text: String,
    audienceKey: String = "all_clubs",
) = MutationIntent.sensitive("user-book.annotation.create", userBookId, "$audienceKey:$text")
internal fun userBookReactionCreateIntent(
    userBookId: String,
    reaction: String,
    page: Int?,
    readingRecordId: String?,
    commentary: String?,
    audienceKey: String,
) = MutationIntent.sensitive(
    "user-book.annotation.reaction.create",
    userBookId,
    listOf(
        "reaction=$reaction",
        "page=${page ?: "whole"}",
        "record=${readingRecordId.orEmpty()}",
        "commentary=${commentary.orEmpty()}",
        "audience=$audienceKey",
    ).joinToString("|"),
)

/**
 * PageReaction creates are memory-only because media data URLs are sensitive and too large for
 * the durable journal. The semantic fingerprint still includes the immutable range and caption,
 * so a response-less retry reuses its UUID only for the exact draft the reader submitted.
 */
internal fun pageReactionCreateIntent(
    target: String,
    bookPage: Int,
    bookPageEnd: Int?,
    content: PageReactionContentInput,
    visibility: String,
    clubBookIds: List<String>,
) = MutationIntent.sensitive(
    operation = "page-reaction.create",
    target = target,
    payload = listOf(
        "page=$bookPage",
        "end=${bookPageEnd ?: "single"}",
        "content=${content.semanticFingerprint()}",
        "visibility=$visibility",
        "clubBooks=${clubBookIds.distinct().sorted().joinToString(",")}",
    ).joinToString("|"),
)

internal fun pageReactionDeleteIntent(target: String, bookPage: Int, reactionId: String) =
    MutationIntent.safe("page-reaction.delete", target, "$bookPage:$reactionId")

internal fun pageReactionAudienceIntent(
    target: String,
    bookPage: Int,
    reactionId: String,
    visibility: String,
    clubBookIds: List<String>,
) = MutationIntent.safe(
    "page-reaction.audience",
    target,
    listOf(
        "page=$bookPage",
        "reaction=$reactionId",
        "visibility=$visibility",
        "clubBooks=${clubBookIds.distinct().sorted().joinToString(",")}",
    ).joinToString("|"),
)
internal fun userBookAnnotationUpdateIntent(
    userBookId: String,
    annotationId: String,
    audienceKey: String,
) = MutationIntent.sensitive("user-book.annotation.update", userBookId, "$annotationId:$audienceKey")
internal fun userBookAnnotationDeleteIntent(userBookId: String, annotationId: String) =
    MutationIntent.safe("user-book.annotation.delete", "$userBookId/$annotationId")
internal fun userBookRatingIntent(userBookId: String, rating: Double?) =
    MutationIntent.safe("user-book.rating", userBookId, rating?.toString() ?: "nil")
internal fun userBookPlannedYearIntent(userBookId: String, plannedYear: Int?) =
    MutationIntent.safe("user-book.planned-year", userBookId, plannedYear?.toString() ?: "clear")
internal fun userBookDeleteIntent(userBookId: String) = MutationIntent.safe("user-book.delete", userBookId)
internal fun readingCreateIntent(userBookId: String) = MutationIntent.safe("reading.create", userBookId)
internal fun readingProgressIntent(recordId: String, page: Int, readAt: PartialDate? = null) =
    MutationIntent.safe(
        "reading.progress",
        recordId,
        page.toString() + readAt?.let { ":${it.wireValue}:${it.precision.wireValue}" }.orEmpty(),
    )
internal fun readingTransitionIntent(recordId: String, transition: String) =
    MutationIntent.safe("reading.transition", recordId, transition)
internal fun readingDeleteIntent(recordId: String) = MutationIntent.safe("reading.delete", recordId)
internal fun readingCorrectionDeleteIntent(userBookId: String, recordId: String) =
    MutationIntent.safe("reading.correction.delete", recordId, userBookId)
internal fun readingCorrectionCreateIntent(userBookId: String, recordId: String) =
    MutationIntent.safe("reading.correction.create", userBookId, recordId)
internal fun clubCreateMutationIntent() = MutationIntent.sensitive("club.create", "new-club")
internal fun clubDeleteIntent(clubId: String) = MutationIntent.safe("club.delete", clubId)
internal fun clubUpdateIntent(clubId: String, payload: String) =
    MutationIntent.sensitive("club.update", clubId, payload)
internal fun membershipMutationIntent(clubId: String, membershipId: String, action: String) =
    MutationIntent.safe("club.membership.$action", "$clubId/$membershipId")
internal fun clubReadingCreateIntent(clubId: String, clubBookId: String, selection: String, readingRecordId: String?) =
    MutationIntent.safe(
        "club.reading.create",
        "$clubId/$clubBookId",
        "$selection/${readingRecordId.orEmpty()}",
    )
internal fun sharedReadingRoundCreateIntent(clubId: String, clubBookId: String, startsAt: String?, durationDays: Int?) =
    MutationIntent.safe(
        "shared-reading.round.create",
        "$clubId/$clubBookId",
        "${startsAt.orEmpty()}/$durationDays",
    )
internal fun sharedReadingPollCreateIntent(clubId: String, clubBookIds: List<String>) =
    MutationIntent.safe("shared-reading.poll.create", clubId, clubBookIds.joinToString(","))
internal fun sharedReadingPollVoteIntent(clubId: String, pollId: String, clubBookId: String) =
    MutationIntent.safe("shared-reading.poll.vote", "$clubId/$pollId", clubBookId)
internal fun sharedReadingPollCancelIntent(clubId: String, pollId: String) =
    MutationIntent.safe("shared-reading.poll.cancel", "$clubId/$pollId")
internal fun sharedReadingRoundUpdateIntent(clubId: String, roundId: String, startsAt: String, durationDays: Int) =
    MutationIntent.safe("shared-reading.round.update", "$clubId/$roundId", "$startsAt/$durationDays")
internal fun sharedReadingRoundActionIntent(clubId: String, roundId: String, action: String, days: Int?) =
    MutationIntent.safe("shared-reading.round.$action", "$clubId/$roundId", days?.toString())
