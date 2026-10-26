package com.bookclub.app.feature.reactions.state

import com.bookclub.app.feature.reactions.models.APIPageReaction
import com.bookclub.app.core.product.reactions.PageReactionAudienceUpdateRequest
import com.bookclub.app.core.product.reactions.PageReactionCreateRequest
import com.bookclub.app.core.product.reactions.PageReactionHideRequest
import com.bookclub.app.core.product.reactions.PageReactionMutationRequest
import com.bookclub.app.core.product.reactions.PageReactionVisibility
import com.bookclub.app.core.product.reactions.pageReactionAudienceAfterHidingFromClub
import com.bookclub.app.feature.library.store.addClubPageReaction
import com.bookclub.app.feature.library.store.addPageReaction
import com.bookclub.app.feature.library.store.book
import com.bookclub.app.feature.library.store.deleteClubPageReaction
import com.bookclub.app.feature.library.store.deletePageReaction
import com.bookclub.app.feature.library.store.listPageReactions
import com.bookclub.app.feature.library.store.pageReactionAudienceOptions
import com.bookclub.app.feature.library.store.reload
import com.bookclub.app.feature.library.store.updatePageReaction
import com.bookclub.app.feature.reactions.models.matchingEdition
import kotlinx.coroutines.CancellationException

internal suspend fun ReactionsModel.savePageReaction(request: PageReactionCreateRequest) {
    val target = request.target
    if ((!target.isOwner && !target.isClub) || target.key in mutatingKeys) return
    val ownerEntry = target.userBookId?.let(libraryStore::book)
    val clubBook = target.clubId?.let { clubID ->
        if (clubSnapshot?.club?.id != clubID) null
        else clubSnapshot?.books?.firstOrNull { it.id == target.clubBookId }
    }
    val pageCount = ownerEntry?.pageCount
        ?: clubBook?.book?.pageCount?.toLong()
        ?: 0L
    if (!validPageReactionRange(request.bookPage, request.bookPageEnd, pageCount)) {
        pageReactionMutationError = text("reactionsSaveFailed")
        if (target.isOwner) ownerError = pageReactionMutationError
        showToast("reactionsSaveFailed", error = true)
        return
    }
    val clubBookIDs = request.clubBookIds.distinct().sorted()
    if ((request.visibility == PageReactionVisibility.Club && clubBookIDs.isEmpty()) ||
        (request.visibility != PageReactionVisibility.Club && clubBookIDs.isNotEmpty())
    ) return

    val session = captureSession() ?: return
    val key = target.key
    val celebrate = target.isOwner && !firstReactionCelebrated &&
        ownerEntry?.userBook?.annotations != null && ownerPageReactionsLoaded &&
        ownerEntry.noteAnnotations.none { it.reaction != null } && pageReactions.isEmpty()
    beginMutation(key)
    try {
        if (target.isOwner) {
            val created = libraryStore.addPageReaction(
                content = request.content,
                page = request.bookPage,
                pageEnd = request.bookPageEnd,
                visibility = request.visibility,
                clubBookIDs = clubBookIDs,
                forID = target.userBookId!!,
            )
            if (!isCurrent(session)) return
            pageReactions = (pageReactions.filterNot { it.reactionId == created.reactionId } + created)
                .distinctBy { it.reactionId }
            ownerPageReactionsLoaded = true
            if (celebrate) {
                firstReactionCelebrated = true
                firstReactionSparkleTrigger += 1
            }
            loadOwnerPageReactions(force = true)
            invalidateClubFeed(created.reactionId)
            showToast(if (celebrate) "reactionsFirstSaved" else "reactionsSaved")
        } else {
            val created = libraryStore.addClubPageReaction(
                content = request.content,
                page = request.bookPage,
                pageEnd = request.bookPageEnd,
                visibility = request.visibility,
                clubBookIDs = clubBookIDs,
                clubID = target.clubId!!,
                clubBookID = target.clubBookId!!,
            )
            if (!isCurrent(session)) return
            clubPageReactions = (clubPageReactions.filterNot { it.reactionId == created.reactionId } + created)
                .distinctBy { it.reactionId }
            showToast("reactionsSaved")
        }
    } catch (error: CancellationException) {
        throw error
    } catch (error: Throwable) {
        if (!isCurrent(session)) return
        val message = localizedError(error, "reactionsSaveFailed")
        mutationErrors = mutationErrors + (key to message)
        pageReactionMutationError = message
        if (target.isOwner) ownerError = message
        showToast("reactionsSaveFailed", error = true)
    } finally {
        if (isCurrent(session)) endMutation(key)
    }
}

internal suspend fun ReactionsModel.deletePageReaction(request: PageReactionMutationRequest) {
    val key = request.target.key
    if (key in mutatingKeys) return
    val session = captureSession() ?: return
    beginMutation(key)
    try {
        if (request.target.isOwner) {
            val ownerID = request.target.userBookId!!
            val reaction = pageReactions.firstOrNull {
                it.reactionId == request.reactionId && it.bookPage == request.bookPage
            } ?: error("Page reaction is no longer available")
            libraryStore.deletePageReaction(reaction, ownerID)
            if (!isCurrent(session)) return
            pageReactions = pageReactions.filterNot { it.reactionId == request.reactionId }
            loadOwnerPageReactions(force = true)
            invalidateClubFeed(request.reactionId)
        } else if (request.target.isClub) {
            val reaction = clubPageReactions.firstOrNull {
                it.reactionId == request.reactionId && it.bookPage == request.bookPage
            } ?: error("Page reaction is no longer available")
            libraryStore.deleteClubPageReaction(
                reaction,
                request.target.clubId!!,
                request.target.clubBookId!!,
            )
            if (!isCurrent(session)) return
            clubPageReactions = clubPageReactions.filterNot { it.reactionId == request.reactionId }
            loadClub(force = true)
        } else {
            return
        }
        if (isCurrent(session)) showToast("reactionsDeleted")
    } catch (error: CancellationException) {
        throw error
    } catch (error: Throwable) {
        if (isCurrent(session)) {
            val message = localizedError(error, "reactionsDeleteFailed")
            mutationErrors = mutationErrors + (key to message)
            pageReactionMutationError = message
            ownerError = message
            showToast("reactionsDeleteFailed", error = true)
        }
    } finally {
        if (isCurrent(session)) endMutation(key)
    }
}

internal suspend fun ReactionsModel.updatePageReactionAudience(request: PageReactionAudienceUpdateRequest) {
    val ownerID = request.target.userBookId ?: return
    val key = request.target.key
    if (key in mutatingKeys) return
    val clubBookIDs = request.clubBookIds.distinct().sorted()
    if ((request.visibility == PageReactionVisibility.Club && clubBookIDs.isEmpty()) ||
        (request.visibility != PageReactionVisibility.Club && clubBookIDs.isNotEmpty())
    ) return
    val session = captureSession() ?: return
    beginMutation(key)
    try {
        val reaction = pageReactions.firstOrNull {
            it.reactionId == request.reactionId && it.bookPage == request.bookPage
        } ?: libraryStore.listPageReactions(ownerID).firstOrNull {
            it.reactionId == request.reactionId && it.bookPage == request.bookPage
        } ?: error("Page reaction is no longer available")
        val updated = libraryStore.updatePageReaction(
            reaction = reaction,
            visibility = request.visibility,
            clubBookIDs = clubBookIDs,
            forID = ownerID,
        )
        if (!isCurrent(session)) return
        pageReactions = (pageReactions.filterNot { it.reactionId == updated.reactionId } + updated)
            .distinctBy { it.reactionId }
        loadOwnerPageReactions(force = true)
        invalidateClubFeed(updated.reactionId)
        showToast("reactionsPrivacySaved")
    } catch (error: CancellationException) {
        throw error
    } catch (error: Throwable) {
        if (isCurrent(session)) {
            val message = localizedError(error, "reactionsPrivacySaveFailed")
            mutationErrors = mutationErrors + (key to message)
            pageReactionMutationError = message
            ownerError = message
            showToast("reactionsPrivacySaveFailed", error = true)
        }
    } finally {
        if (isCurrent(session)) endMutation(key)
    }
}

internal suspend fun ReactionsModel.hidePageReactionFromClub(request: PageReactionHideRequest) {
    val clubID = request.target.clubId ?: return
    val clubBookID = request.target.clubBookId ?: return
    val key = request.target.key
    if (key in mutatingKeys) return
    val session = captureSession() ?: return
    beginMutation(key)
    try {
        val (ownerID, ownedReaction) = resolveOwnedReaction(request.reactionId, request.bookPage)
            ?: error("Page reaction owner projection is unavailable")
        val eligibleClubBookIDs = if (ownedReaction.visibility == PageReactionVisibility.AllClubs) {
            val sourceBook = book ?: error("Page reaction book is unavailable")
            libraryStore.pageReactionAudienceOptions(sourceBook).map { it.clubBookID }
        } else {
            emptyList()
        }
        val audience = pageReactionAudienceAfterHidingFromClub(
            reaction = ownedReaction,
            clubBookId = clubBookID,
            eligibleClubBookIds = eligibleClubBookIDs,
        ) ?: error("Page reaction cannot be hidden from this ClubBook")
        val updated = libraryStore.updatePageReaction(
            reaction = ownedReaction,
            visibility = audience.first,
            clubBookIDs = audience.second,
            forID = ownerID,
        )
        if (!isCurrent(session)) return
        if (ownerID == route.userBookId) {
            pageReactions = (pageReactions.filterNot { it.reactionId == updated.reactionId } + updated)
                .distinctBy { it.reactionId }
        }
        invalidateClubFeed(updated.reactionId)
        loadOwnerPageReactions(force = true)
        showToast("reactionsHidden")
    } catch (error: CancellationException) {
        throw error
    } catch (error: Throwable) {
        if (isCurrent(session)) {
            val message = localizedError(error, "reactionsHideFailed")
            mutationErrors = mutationErrors + (key to message)
            pageReactionMutationError = message
            showToast("reactionsHideFailed", error = true)
        }
    } finally {
        if (isCurrent(session)) endMutation(key)
    }
}

private suspend fun ReactionsModel.resolveOwnedReaction(
    reactionID: String,
    page: Long,
): Pair<String, APIPageReaction>? {
    val targetBook = book ?: return null
    var ownerID = route.userBookId ?: libraryStore.books.firstOrNull {
        matchingEdition(it.book, targetBook)
    }?.id
    if (ownerID == null) {
        libraryStore.reload()
        ownerID = libraryStore.books.firstOrNull { matchingEdition(it.book, targetBook) }?.id
    }
    ownerID ?: return null
    val reaction = if (ownerID == route.userBookId) {
        pageReactions.firstOrNull { it.reactionId == reactionID && it.bookPage == page }
    } else {
        libraryStore.listPageReactions(ownerID).firstOrNull { it.reactionId == reactionID && it.bookPage == page }
    } ?: return null
    return ownerID to reaction
}

internal suspend fun ReactionsModel.loadOwnerPageReactions(force: Boolean) {
    val ownerID = route.userBookId ?: return
    if (!force && ownerPageReactionsLoaded) return
    val generation = ++ownerLoadGeneration
    val session = captureSession() ?: return
    isLoadingOwnerPageReactions = true
    try {
        val loadedPageReactions = libraryStore.listPageReactions(ownerID)
            .distinctBy { it.reactionId }
        if (!isCurrent(session) || generation != ownerLoadGeneration || route.userBookId != ownerID) return

        pageReactions = loadedPageReactions
        ownerPageReactionsLoaded = true
        pageReactionsLoadFailed = false
        ownerError = null
    } catch (error: CancellationException) {
        throw error
    } catch (error: Throwable) {
        if (isCurrent(session) && generation == ownerLoadGeneration) {
            pageReactionsLoadFailed = true
            ownerError = localizedError(error, "reactionsLoadFailed")
        }
    } finally {
        if (isCurrent(session) && generation == ownerLoadGeneration) isLoadingOwnerPageReactions = false
    }
}

private suspend fun ReactionsModel.invalidateClubFeed(reactionID: String?) {
    if (activeClubID == null || activeClubBookID == null) return
    if (reactionID == null) clubPageReactions = emptyList()
    else clubPageReactions = clubPageReactions.filterNot { it.reactionId == reactionID }
    loadClub(force = true)
}

private fun ReactionsModel.beginMutation(key: String) {
    mutatingKeys = mutatingKeys + key
    mutationErrors = mutationErrors - key
    pageReactionMutationError = null
    isWorking = true
}

private fun ReactionsModel.endMutation(key: String) {
    mutatingKeys = mutatingKeys - key
    isWorking = mutatingKeys.isNotEmpty()
}

private fun validPageReactionRange(start: Long, end: Long?, pageCount: Long): Boolean =
    start > 0 && (pageCount <= 0 || start <= pageCount) &&
        (end == null || (end >= start && (pageCount <= 0 || end <= pageCount)))
