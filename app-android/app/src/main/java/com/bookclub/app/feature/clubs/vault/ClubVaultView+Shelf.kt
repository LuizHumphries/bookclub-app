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

private fun ClubVaultViewState.installShelfBook(returned: APIClubBook) {
    if (returned.id != clubBookID || returned.clubId != clubID) return
    book = returned
    val adopted = service.adoptReturnedClubBook(returned, clubID)
    if (adopted != null) clubSnapshot = adopted
    else service.snapshot(clubID)?.replacingClubBook(returned, clubBookID)?.let { clubSnapshot = service.store(it) }
}
internal suspend fun ClubVaultViewState.finishClubBook() {
    if (!canManageClubBooks || isSharedReadingBook || book?.state != "available" || isShelfMutationInFlight) return
    isShelfMutationInFlight = true; shelfMutationError = null
    val mutationID = finishMutationID ?: UUID.randomUUID().toString(); finishMutationID = mutationID
    try {
        ensureCurrentSession(); val returned = service.finishClubBook(clubID, clubBookID, mutationID); ensureCurrentSession()
        if (returned.id != clubBookID || returned.clubId != clubID || returned.state != "past_read") throw ClubServiceError.unavailable
        installShelfBook(returned); finishMutationID = null; toasts.show(copy.text("clubBookFinishedToast")); store.reload()
    } catch (_: CancellationException) { return }
    catch (error: Throwable) { if (!isRetryableShelfMutationError(error)) finishMutationID = null; shelfMutationError = localizedAPIErrorMessage(error, copy, copy.text("clubBookFinishBody")) }
    finally { isShelfMutationInFlight = false }
}
internal suspend fun ClubVaultViewState.extendClubBookGrace() {
    if (!canManageClubBooks || isSharedReadingBook || book?.state != "available" || isShelfMutationInFlight) return
    isShelfMutationInFlight = true; shelfMutationError = null
    val mutationID = graceMutationID ?: UUID.randomUUID().toString(); graceMutationID = mutationID
    try {
        ensureCurrentSession(); val returned = service.extendClubBookGrace(clubID, clubBookID, mutationID); ensureCurrentSession()
        if (returned.id != clubBookID || returned.clubId != clubID || returned.state != "available") throw ClubServiceError.unavailable
        installShelfBook(returned); graceMutationID = null; toasts.show(copy.text("clubBookGraceToast"))
    } catch (_: CancellationException) { return }
    catch (error: Throwable) { if (!isRetryableShelfMutationError(error)) graceMutationID = null; shelfMutationError = localizedAPIErrorMessage(error, copy, copy.text("clubBookGraceBody")) }
    finally { isShelfMutationInFlight = false }
}
