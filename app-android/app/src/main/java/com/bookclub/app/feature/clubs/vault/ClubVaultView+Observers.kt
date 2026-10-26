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

internal fun ClubVaultViewState.adoptClubDataRevision() {
    val revision = store.clubDataRefreshRevision(clubID)
    if (revision == lastClubDataRefreshRevision) return
    lastClubDataRefreshRevision = revision; beginLoadGeneration()
    service.snapshot(clubID)?.let { snapshot -> clubSnapshot = snapshot; book = snapshot.books.firstOrNull { it.id == clubBookID }; loadError = copy.text("clubLoadFailed").takeIf { book == null } }
    scope.launch { refreshShared() }
}
internal fun ClubVaultViewState.handleWithdrawalPhase(phase: ClubReadingWithdrawalPhase?) {
    if (phase != ClubReadingWithdrawalPhase.Succeeded) return
    val coordinator = withdrawalCoordinator ?: return
    when (coordinator.completionEvent) {
        ClubReadingWithdrawalEvent.Succeeded -> toasts.show(copy.text("clubRemoveReadingSuccess"))
        ClubReadingWithdrawalEvent.Converged -> toasts.show(copy.text("clubRemoveReadingConverged"))
        else -> Unit
    }
    isShowingWithdrawal = false
    scope.launch { yield(); accessibilityFocus.value = ClubVaultAccessibilityFocus.PersonalProgress }
}
internal fun ClubVaultViewState.handleManagementPhase(phase: ClubBookManagementPhase?) {
    val coordinator = managementCoordinator ?: return
    when (phase) {
        ClubBookManagementPhase.Succeeded -> {
            when (coordinator.completionEvent) {
                ClubBookManagementEvent.Archived -> toasts.show(copy.text("clubBookArchivedToast"))
                ClubBookManagementEvent.Unarchived -> toasts.show(copy.text("clubBookUnarchivedToast"))
                ClubBookManagementEvent.Deleted -> { toasts.show(copy.text("clubBookDeletedToast")); isShowingBookManagement = false; dismiss() }
                else -> Unit
            }
            if (coordinator.completionEvent != ClubBookManagementEvent.Deleted) {
                isShowingBookManagement = false; scope.launch { yield(); accessibilityFocus.value = ClubVaultAccessibilityFocus.BookState }
            }
        }
        ClubBookManagementPhase.DeterministicFailure -> isShowingBookManagement = true
        ClubBookManagementPhase.RetryableFailure -> if (coordinator.intent == ClubBookManagementIntent.Unarchive) isShowingBookManagement = true
        else -> Unit
    }
}
