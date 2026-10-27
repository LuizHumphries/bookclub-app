package com.bookclub.app.feature.library.store

import com.bookclub.app.core.auth.pendingmutations.PendingMutationIntentDescriptor
import com.bookclub.app.feature.reactions.models.APIPageReaction
import com.bookclub.app.core.product.reactions.PageReactionContentInput
import com.bookclub.app.core.product.reactions.PageReactionVisibility
import com.bookclub.app.feature.library.models.BookReviewError
import com.bookclub.app.feature.clubs.services.createClubBookPageReaction
import com.bookclub.app.feature.clubs.services.updateClubBookPageReaction
import com.bookclub.app.feature.clubs.services.deleteClubBookPageReaction
import com.bookclub.app.feature.userbook.services.createUserBookPageReaction
import com.bookclub.app.feature.userbook.services.deleteUserBookPageReaction
import com.bookclub.app.feature.userbook.services.listUserBookReactions
import com.bookclub.app.feature.userbook.services.updateUserBookPageReaction

/** Loads the complete UserBook-owned PageReaction feed. */
suspend fun LibraryStore.listPageReactions(forID: String): List<APIPageReaction> =
    (service ?: throw BookReviewError.Unavailable).listUserBookReactions(forID)

/** Creates one owned PageReaction and keeps only a stable content fingerprint in memory. */
suspend fun LibraryStore.addPageReaction(
    content: PageReactionContentInput,
    page: Long,
    pageEnd: Long? = null,
    visibility: PageReactionVisibility,
    clubBookIDs: List<String> = emptyList(),
    forID: String,
): APIPageReaction {
    val userBookService = service ?: throw BookReviewError.Unavailable
    val normalizedClubBookIDs = clubBookIDs.distinct().sorted()
    val intent = PendingMutationIntentDescriptor.sensitive(
        operation = "page-reaction.create",
        target = forID,
        payload = listOf(
            "page=$page",
            "end=${pageEnd ?: "single"}",
            "content=${pageReactionFingerprint(content)}",
            "visibility=${visibility.wireValue}",
            "clubBooks=${normalizedClubBookIDs.joinToString(",")}",
        ).joinToString("|"),
    )
    val mutationID = mutationID(intent)
    val session = sessionGeneration
    val accountID = activeAccountID
    return try {
        userBookService.createUserBookPageReaction(
            userBookId = forID,
            page = page,
            pageEnd = pageEnd,
            content = content,
            visibility = visibility,
            clubBookIDs = normalizedClubBookIDs,
            mutationID = mutationID,
        ).also { if (isCurrentSession(session, accountID)) completeMutation(intent) }
    } catch (error: Throwable) {
        if (isCurrentSession(session, accountID)) settleFailedMutation(intent, error)
        throw error
    }
}

/** Creates a ClubBook-owned reaction through the canonical Club service. */
suspend fun LibraryStore.addClubPageReaction(
    content: PageReactionContentInput,
    page: Long,
    pageEnd: Long? = null,
    visibility: PageReactionVisibility,
    clubBookIDs: List<String> = emptyList(),
    clubID: String,
    clubBookID: String,
): APIPageReaction {
    val clubs = clubService ?: throw BookReviewError.Unavailable
    val normalizedClubBookIDs = clubBookIDs.distinct().sorted()
    val intent = PendingMutationIntentDescriptor.sensitive(
        operation = "page-reaction.create",
        target = "$clubID:$clubBookID",
        payload = listOf(
            "page=$page",
            "end=${pageEnd ?: "single"}",
            "content=${pageReactionFingerprint(content)}",
            "visibility=${visibility.wireValue}",
            "clubBooks=${normalizedClubBookIDs.joinToString(",")}",
        ).joinToString("|"),
    )
    val mutationID = mutationID(intent)
    val session = sessionGeneration
    val accountID = activeAccountID
    return try {
        clubs.createClubBookPageReaction(
            clubID = clubID,
            clubBookID = clubBookID,
            page = page,
            pageEnd = pageEnd,
            content = content,
            visibility = visibility,
            clubBookIDs = normalizedClubBookIDs,
            mutationID = mutationID,
        ).also { if (isCurrentSession(session, accountID)) completeMutation(intent) }
    } catch (error: Throwable) {
        if (isCurrentSession(session, accountID)) settleFailedMutation(intent, error)
        throw error
    }
}

/** Updates the viewer's own reaction in a ClubBook, including a visibility change. */
suspend fun LibraryStore.updateClubPageReaction(
    reaction: APIPageReaction,
    content: PageReactionContentInput? = null,
    visibility: PageReactionVisibility? = null,
    clubBookIDs: List<String>? = null,
    clubID: String,
    clubBookID: String,
): APIPageReaction {
    val clubs = clubService ?: throw BookReviewError.Unavailable
    require(content != null || visibility != null || clubBookIDs != null)
    val normalizedClubBookIDs = clubBookIDs?.distinct()?.sorted()
    val intent = PendingMutationIntentDescriptor.safe(
        operation = "page-reaction.update",
        target = "$clubID:$clubBookID",
        payload = listOf(
            "page=${reaction.bookPage}",
            "reaction=${reaction.reactionId}",
            "content=${pageReactionFingerprint(content)}",
            "visibility=${visibility?.wireValue.orEmpty()}",
            "clubBooks=${normalizedClubBookIDs?.joinToString(",").orEmpty()}",
        ).joinToString("|"),
    )
    val mutationID = mutationID(intent)
    val session = sessionGeneration
    val accountID = activeAccountID
    return try {
        clubs.updateClubBookPageReaction(
            clubID = clubID,
            clubBookID = clubBookID,
            page = reaction.bookPage,
            reactionID = reaction.reactionId,
            content = content,
            visibility = visibility,
            clubBookIDs = normalizedClubBookIDs,
            mutationID = mutationID,
        ).also { if (isCurrentSession(session, accountID)) completeMutation(intent) }
    } catch (error: Throwable) {
        if (isCurrentSession(session, accountID)) settleFailedMutation(intent, error)
        throw error
    }
}

/** Updates an owned reaction's content, audience, or both. */
suspend fun LibraryStore.updatePageReaction(
    reaction: APIPageReaction,
    content: PageReactionContentInput? = null,
    visibility: PageReactionVisibility? = null,
    clubBookIDs: List<String>? = null,
    forID: String,
): APIPageReaction {
    val userBookService = service ?: throw BookReviewError.Unavailable
    require(content != null || visibility != null || clubBookIDs != null)
    val normalizedClubBookIDs = clubBookIDs?.distinct()?.sorted()
    val intent = PendingMutationIntentDescriptor.safe(
        operation = "page-reaction.update",
        target = forID,
        payload = listOf(
            "page=${reaction.bookPage}",
            "reaction=${reaction.reactionId}",
            "content=${pageReactionFingerprint(content)}",
            "visibility=${visibility?.wireValue.orEmpty()}",
            "clubBooks=${normalizedClubBookIDs?.joinToString(",").orEmpty()}",
        ).joinToString("|"),
    )
    val mutationID = mutationID(intent)
    val session = sessionGeneration
    val accountID = activeAccountID
    return try {
        userBookService.updateUserBookPageReaction(
            userBookId = forID,
            page = reaction.bookPage,
            reactionID = reaction.reactionId,
            content = content,
            visibility = visibility,
            clubBookIDs = normalizedClubBookIDs,
            mutationID = mutationID,
        ).also { if (isCurrentSession(session, accountID)) completeMutation(intent) }
    } catch (error: Throwable) {
        if (isCurrentSession(session, accountID)) settleFailedMutation(intent, error)
        throw error
    }
}

/** Deletes one owned reaction. */
suspend fun LibraryStore.deletePageReaction(reaction: APIPageReaction, forID: String) {
    val userBookService = service ?: throw BookReviewError.Unavailable
    val intent = PendingMutationIntentDescriptor.safe(
        operation = "page-reaction.delete",
        target = forID,
        payload = "${reaction.bookPage}:${reaction.reactionId}",
    )
    val mutationID = mutationID(intent)
    val session = sessionGeneration
    val accountID = activeAccountID
    try {
        userBookService.deleteUserBookPageReaction(
            userBookId = forID,
            page = reaction.bookPage,
            reactionID = reaction.reactionId,
            mutationID = mutationID,
        )
        if (isCurrentSession(session, accountID)) completeMutation(intent)
    } catch (error: Throwable) {
        if (isCurrentSession(session, accountID)) settleFailedMutation(intent, error)
        throw error
    }
}

/** Deletes one ClubBook-owned reaction. */
suspend fun LibraryStore.deleteClubPageReaction(
    reaction: APIPageReaction,
    clubID: String,
    clubBookID: String,
) {
    val clubs = clubService ?: throw BookReviewError.Unavailable
    val intent = PendingMutationIntentDescriptor.safe(
        operation = "page-reaction.delete",
        target = "$clubID:$clubBookID",
        payload = "${reaction.bookPage}:${reaction.reactionId}",
    )
    val mutationID = mutationID(intent)
    val session = sessionGeneration
    val accountID = activeAccountID
    try {
        clubs.deleteClubBookPageReaction(
            clubID = clubID,
            clubBookID = clubBookID,
            page = reaction.bookPage,
            reactionID = reaction.reactionId,
            mutationID = mutationID,
        )
        if (isCurrentSession(session, accountID)) completeMutation(intent)
    } catch (error: Throwable) {
        if (isCurrentSession(session, accountID)) settleFailedMutation(intent, error)
        throw error
    }
}
