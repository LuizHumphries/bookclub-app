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

internal fun ClubVaultViewState.beginLoadGeneration(): Long = ++loadGeneration
internal suspend fun ClubVaultViewState.load() {
    val generation = beginLoadGeneration()
    ensureCurrentSession(); store.loadIfNeeded(); ensureCurrentSession()
    service.snapshot(clubID)?.let { clubSnapshot = it; book = it.books.firstOrNull { row -> row.id == clubBookID } }
    try {
        ensureCurrentSession(); val fetched = service.fetchSnapshot(clubID); ensureCurrentSession()
        if (!isCurrentSession() || generation != loadGeneration || !currentCoroutineContext().isActive) return
        service.store(fetched)
        val adopted = service.snapshot(clubID) ?: fetched
        clubSnapshot = adopted; book = adopted.books.firstOrNull { it.id == clubBookID }
        loadError = copy.text("clubLoadFailed").takeIf { book == null }
    } catch (_: CancellationException) { return }
    catch (error: Throwable) { if (!isCurrentSession() || generation != loadGeneration) return; loadError = if (book == null) localizedAPIErrorMessage(error, copy, copy.text("clubLoadFailed")) else null }
    refreshShared(); isInitialLoad = false
}
internal suspend fun ClubVaultViewState.refreshShared(): Boolean {
    val generation = beginLoadGeneration()
    try {
        ensureCurrentSession(); val refreshed = service.shared(clubID, clubBookID); ensureCurrentSession()
        if (!isCurrentSession() || generation != loadGeneration || !currentCoroutineContext().isActive) return false
        entries = refreshed; vaultError = null; isInitialLoad = false; return true
    } catch (_: CancellationException) { return false }
    catch (error: Throwable) {
        if (!isCurrentSession() || generation != loadGeneration) return false
        if (entries.isEmpty()) vaultError = localizedAPIErrorMessage(error, copy, copy.text("clubLoadFailed"))
        isInitialLoad = false; return false
    }
}
internal fun ClubVaultViewState.beginWithdrawal() {
    val snapshot = clubSnapshot ?: return
    if (snapshot.viewerActiveReading(clubBookID) == null || withdrawalCoordinator != null) return
    val coordinator = ClubReadingWithdrawalCoordinator(snapshot, clubBookID,
        withdraw = { club, reading, mutation -> service.withdrawReading(club, reading, mutation) },
        refresh = { service.fetchSnapshot(clubID) }, installSnapshot = { updated ->
            beginLoadGeneration(); clubSnapshot = updated; book = updated.books.firstOrNull { it.id == clubBookID }; service.store(updated)
        }, reloadLibrary = { store.reload() }, refreshShared = { refreshShared() })
    if (!coordinator.requestConfirmation()) return
    withdrawalCoordinator = coordinator; isShowingWithdrawal = true
}
internal fun ClubVaultViewState.beginArchive(book: APIClubBook) {
    val coordinator = makeManagementCoordinator(book) ?: return
    if (!coordinator.requestArchiveConfirmation()) return
    managementCoordinator = coordinator; isShowingBookManagement = true
}
internal fun ClubVaultViewState.beginDelete(book: APIClubBook) {
    val coordinator = makeManagementCoordinator(book) ?: return
    if (!coordinator.requestDeleteConfirmation()) return
    managementCoordinator = coordinator; isShowingBookManagement = true
}
internal fun ClubVaultViewState.beginUnarchive(book: APIClubBook) {
    val coordinator = makeManagementCoordinator(book) ?: return
    if (!coordinator.requestMakeAvailable()) return
    managementCoordinator = coordinator; isShowingBookManagement = true
    scope.launch { coordinator.executePending() }
}
private fun ClubVaultViewState.makeManagementCoordinator(book: APIClubBook): ClubBookManagementCoordinator? {
    val snapshot = clubSnapshot ?: return null
    if (book.id != clubBookID || !ClubBookManagementCapability.canManage(snapshot)) return null
    return ClubBookManagementCoordinator(snapshot, clubBookID,
        archive = { club, id, mutation -> service.archiveClubBook(club, id, mutation) },
        unarchive = { club, id, mutation -> service.unarchiveClubBook(club, id, mutation) },
        delete = { club, id, mutation -> service.deleteClubBook(club, id, mutation) },
        refresh = { service.storeAuthoritative(service.fetchSnapshot(clubID), clubBookID, clubBookID) },
        installSnapshot = { adoptManagementSnapshot(it) }, installReturnedBook = { returned ->
            val adopted = service.adoptReturnedClubBook(returned, clubID) ?: clubSnapshot?.replacingClubBook(returned, clubBookID)
            adopted?.let { adoptManagementSnapshot(it) }
        }, removeBook = {
            val removed = service.adoptDeletedClubBook(clubID, clubBookID) ?: clubSnapshot?.removingClubBook(clubBookID)
            loadGeneration++; clubSnapshot = removed; this.book = null; isShowingBookManagement = false; dismiss()
        }, reloadLibrary = { store.reload() })
}
private fun ClubVaultViewState.adoptManagementSnapshot(updated: ClubSnapshot) {
    loadGeneration++; val reconciled = service.store(updated); clubSnapshot = reconciled; book = reconciled.books.firstOrNull { it.id == clubBookID }
}
