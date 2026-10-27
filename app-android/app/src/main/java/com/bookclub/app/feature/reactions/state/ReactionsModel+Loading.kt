package com.bookclub.app.feature.reactions.state

import com.bookclub.app.feature.library.store.annotationAudienceOptions
import com.bookclub.app.feature.library.store.book
import com.bookclub.app.feature.library.store.listPageReactions
import com.bookclub.app.feature.library.store.loadBookDetails
import com.bookclub.app.feature.library.store.loadIfNeeded
import com.bookclub.app.feature.library.store.pageReactionAudienceOptions
import com.bookclub.app.feature.reactions.models.matchingEdition
import com.bookclub.app.feature.clubs.services.fetchSnapshot
import com.bookclub.app.feature.clubs.services.listClubBookAnnotations
import com.bookclub.app.feature.clubs.services.listClubBookReactions
import kotlinx.coroutines.CancellationException

/** Loads the personal projection and, when present, the active ClubBook projection. */
internal suspend fun ReactionsModel.load(loadInitialClubData: Boolean = true) {
    val ownerGeneration = ++ownerLoadGeneration
    val session = captureSession() ?: return
    isLoading = true
    loadError = null
    ownerError = null
    clubError = null
    ownerActionsLoadFailed = false
    pageReactionsLoadFailed = false
    ownerPageReactionsLoaded = false

    try {
        libraryStore.loadIfNeeded()
        if (!isCurrent(session)) return

        var personalError: String? = null
        route.userBookId?.let { userBookID ->
            try {
                libraryStore.loadBookDetails(userBookID)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                if (ownerGeneration == ownerLoadGeneration && isCurrent(session)) {
                    ownerActionsLoadFailed = true
                    personalError = localizedError(error, "reactionsLoadFailed")
                }
            }
            if (ownerGeneration != ownerLoadGeneration || !isCurrent(session)) return
            try {
                pageReactions = libraryStore.listPageReactions(userBookID)
                    .distinctBy { it.reactionId }
                ownerPageReactionsLoaded = true
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                pageReactionsLoadFailed = true
                personalError = personalError ?: localizedError(error, "reactionsLoadFailed")
            }
            if (ownerGeneration == ownerLoadGeneration && isCurrent(session)) {
                entry?.book?.let { book ->
                    clubOptions = runCatching { libraryStore.annotationAudienceOptions(book) }
                        .getOrElse { emptyList() }
                        .sortedBy { it.clubName.lowercase() }
                }
            }
        }

        if (loadInitialClubData && (route.hasClubScope || selectedClub != null)) {
            loadClub()
        }
        if (ownerGeneration == ownerLoadGeneration && isCurrent(session) && scope == com.bookclub.app.core.product.reactions.ReactionsScope.Yours) {
            ownerError = personalError
            loadError = personalError
        }
    } catch (error: CancellationException) {
        throw error
    } finally {
        if (ownerGeneration == ownerLoadGeneration && isCurrent(session)) isLoading = false
    }
}

/** Loads the currently selected ClubBook through its canonical service boundary. */
internal suspend fun ReactionsModel.loadClub(
    clubID: String? = activeClubID,
    clubBookID: String? = activeClubBookID,
    force: Boolean = false,
) {
    if (clubID == null || clubBookID == null) return
    val generation = ++clubLoadGeneration
    val session = captureSession() ?: return
    isLoadingClub = true
    loadError = null
    clubError = null
    try {
        val snapshot = service.fetchSnapshot(clubID, force)
        if (!isCurrent(session) || generation != clubLoadGeneration ||
            clubID != activeClubID || clubBookID != activeClubBookID
        ) return

        clubSnapshot = snapshot
        val clubBook = snapshot.books.firstOrNull { it.id == clubBookID }
        val personalBook = entry?.book
        if (snapshot.club.id != clubID || clubBook == null ||
            (personalBook != null && !matchingEdition(personalBook, clubBook.book))
        ) {
            clubAnnotations = emptyList()
            clubPageReactions = emptyList()
            val error = text("reactionsLoadFailed")
            clubError = error
            loadError = error
            return
        }

        val annotations = service.listClubBookAnnotations(clubID, clubBookID)
        if (!isCurrent(session) || generation != clubLoadGeneration ||
            clubID != activeClubID || clubBookID != activeClubBookID
        ) return
        clubAnnotations = annotations

        val reactions = service.listClubBookReactions(clubID, clubBookID)
        if (!isCurrent(session) || generation != clubLoadGeneration ||
            clubID != activeClubID || clubBookID != activeClubBookID
        ) return
        clubPageReactions = reactions.distinctBy { it.reactionId }
        clubError = null
        loadError = null
    } catch (error: CancellationException) {
        throw error
    } catch (error: Throwable) {
        if (isCurrent(session) && generation == clubLoadGeneration &&
            clubID == activeClubID && clubBookID == activeClubBookID
        ) {
            val message = localizedError(error, "reactionsLoadFailed")
            clubError = message
            loadError = message
        }
    } finally {
        if (isCurrent(session) && generation == clubLoadGeneration) isLoadingClub = false
    }
}

internal suspend fun ReactionsModel.loadAudienceOptions(force: Boolean = false) {
    val sourceBook = book ?: return
    if (!force && isAudienceOptionsLoaded) return
    val generation = ++audienceLoadGeneration
    val session = captureSession() ?: return
    isLoadingAudienceOptions = true
    audienceOptionsError = null
    isAudienceOptionsLoaded = false
    try {
        clubOptions = libraryStore.pageReactionAudienceOptions(sourceBook)
            .sortedBy { it.clubName.lowercase() }
        if (isCurrent(session) && generation == audienceLoadGeneration) isAudienceOptionsLoaded = true
    } catch (error: CancellationException) {
        throw error
    } catch (error: Throwable) {
        if (isCurrent(session) && generation == audienceLoadGeneration) {
            audienceOptionsError = localizedError(error, "reactionsAudienceLoadFailed")
        }
    } finally {
        if (isCurrent(session) && generation == audienceLoadGeneration) isLoadingAudienceOptions = false
    }
}

internal data class ReactionsSession(val accountID: String, val generation: Long)

internal fun ReactionsModel.captureSession(): ReactionsSession? =
    libraryStore.activeAccountID?.let { ReactionsSession(it, libraryStore.sessionGeneration) }

internal fun ReactionsModel.isCurrent(session: ReactionsSession): Boolean =
    libraryStore.isCurrentSession(session.generation, session.accountID)

internal fun ReactionsModel.localizedError(error: Throwable, fallbackKey: String): String {
    val copy = checkNotNull(copy) { "ReactionsModel.bind must run before loading" }
    return copy.apiErrorMessage(
        code = ((error as? com.bookclub.app.core.network.ApiCallException)?.failure
            as? com.bookclub.app.core.network.ApiFailure.UnexpectedStatus)?.code?.rawValue,
        fallback = copy.text(fallbackKey),
    )
}
