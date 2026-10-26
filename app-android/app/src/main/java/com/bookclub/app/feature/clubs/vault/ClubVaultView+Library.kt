package com.bookclub.app.feature.clubs.vault

import androidx.compose.runtime.*
import com.bookclub.app.core.copy.*
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.detail.models.*
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.feature.clubs.books.management.*
import com.bookclub.app.feature.clubs.books.management.models.*
import com.bookclub.app.feature.clubs.books.management.state.ClubBookManagementCoordinator
import com.bookclub.app.feature.clubs.lifecycle.withdrawal.*
import com.bookclub.app.feature.clubs.lifecycle.withdrawal.models.*
import com.bookclub.app.feature.clubs.lifecycle.withdrawal.state.ClubReadingWithdrawalCoordinator
import com.bookclub.app.feature.clubs.vault.models.*
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.store.*
import com.bookclub.app.feature.search.services.BookSearchService
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.ui.theme.BookclubToastCenter
import kotlinx.coroutines.*
import java.util.UUID

import com.bookclub.app.feature.userbook.models.ReadingTransition

internal suspend fun ClubVaultViewState.savePage(page: Long, readAt: PartialDate?, finishing: Boolean, bookID: String): Boolean {
    pageError = null
    return try {
        ensureCurrentSession(); val updated = store.setPage(page, readAt, forID = bookID); ensureCurrentSession()
        if (finishing && updated?.isFinished != true) store.transition(bookID, ReadingTransition.complete)
        store.reload(); ensureCurrentSession(); toasts.show(copy.text("savedToast")); true
    } catch (error: Throwable) { pageError = localizedAPIErrorMessage(error, copy, copy.text("bookUpdateFailed")); false }
}
internal fun ClubVaultViewState.saveRating(rating: Double?, bookID: String) {
    if (isPersonalMutationInFlight) return
    isPersonalMutationInFlight = true; personalMutationError = null
    scope.launch {
        try { ensureCurrentSession(); store.setRating(rating, bookID); ensureCurrentSession(); toasts.show(copy.text("savedToast")) }
        catch (_: CancellationException) { return@launch }
        catch (error: Throwable) { personalMutationError = localizedAPIErrorMessage(error, copy, copy.text("bookUpdateFailed")) }
        finally { isPersonalMutationInFlight = false }
    }
}
internal suspend fun ClubVaultViewState.addToLibrary(book: APIClubBook) {
    val externalID = book.book.externalId?.takeIf { it.isNotEmpty() } ?: return
    if (isAddingToLibrary || localBook != null || !BookSearchItem.Source.isProvider(book.book.source)) return
    isAddingToLibrary = true; addToLibraryError = null
    val mutationID = addToLibraryMutationID ?: UUID.randomUUID().toString(); addToLibraryMutationID = mutationID
    try {
        ensureCurrentSession(); val userBook = bookSearchService.addToLibrary(book.book.source, externalID, mutationID); ensureCurrentSession()
        store.insert(userBook); addToLibraryMutationID = null; toasts.show(copy.text("savedToast"))
    } catch (_: CancellationException) { return }
    catch (error: Throwable) { addToLibraryError = localizedAPIErrorMessage(error, copy, copy.text("searchAddFailed")) }
    finally { isAddingToLibrary = false }
}
