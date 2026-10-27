package com.bookclub.app.feature.clubs.vault.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.clubs.vault.models.*
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

import com.bookclub.app.feature.clubs.books.management.*
import com.bookclub.app.feature.clubs.books.management.components.ClubBookManagementSheet
import com.bookclub.app.feature.clubs.books.management.state.ClubBookManagementCoordinator
import com.bookclub.app.feature.clubs.lifecycle.withdrawal.*
import com.bookclub.app.feature.clubs.lifecycle.withdrawal.components.ClubReadingWithdrawalSheet
import com.bookclub.app.feature.clubs.lifecycle.withdrawal.state.ClubReadingWithdrawalCoordinator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubVaultCoordinatorSheets(book: APIClubBook?, club: APIClub?, copy: BookclubCopy,
    withdrawalCoordinator: MutableState<ClubReadingWithdrawalCoordinator?>, isShowingWithdrawal: MutableState<Boolean>,
    managementCoordinator: MutableState<ClubBookManagementCoordinator?>, isShowingBookManagement: MutableState<Boolean>, content: @Composable () -> Unit) {
    content()
    val withdrawal = withdrawalCoordinator.value
    if (isShowingWithdrawal.value && withdrawal != null && book != null && club != null) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { it != SheetValue.Hidden || withdrawal.canDismiss })
        ModalBottomSheet(onDismissRequest = { if (withdrawal.canDismiss) { withdrawal.cancel(); isShowingWithdrawal.value = false; withdrawalCoordinator.value = null } }, sheetState = sheet) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

            ClubReadingWithdrawalSheet(book.book.title, club.visibleName(copy.text("clubRestrictedFallback")), copy, withdrawal.phase, withdrawal.failure, withdrawal.retryTarget, withdrawal.requiresExplicitResolution,
                onConfirm = { withdrawal.confirm() }, onRetry = { withdrawal.retry() }, onCancel = { withdrawal.cancel(); isShowingWithdrawal.value = false; withdrawalCoordinator.value = null })
        }
    }
    val management = managementCoordinator.value
    if (isShowingBookManagement.value && management != null && book != null && club != null) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { it != SheetValue.Hidden || management.canDismiss })
        ModalBottomSheet(onDismissRequest = { if (management.cancel()) { isShowingBookManagement.value = false; managementCoordinator.value = null } }, sheetState = sheet) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

            BackHandler(enabled = !management.canDismiss) {}
            ClubBookManagementSheet(book.book.title, club.visibleName(copy.text("clubRestrictedFallback")), copy, management.intent, management.phase, management.failure,
                management.retryTarget, management.canDismiss, management.snapshot.clubBookPolicy, book.state == "past_read", management.canOfferArchiveAlternative,
                onConfirm = { management.confirm() }, onRetry = { management.retry() }, onArchiveAlternative = { management.requestArchiveAlternative() },
                onCancel = { if (management.cancel()) { isShowingBookManagement.value = false; managementCoordinator.value = null } })
        }
    }
}
