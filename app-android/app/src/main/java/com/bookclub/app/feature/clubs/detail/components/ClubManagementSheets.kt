package com.bookclub.app.feature.clubs.detail.components

import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.feature.clubs.detail.models.*
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.search.services.BookSearchService
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.LocalBookclubSheetDismissAllowed

import com.bookclub.app.feature.clubs.invitations.components.ClubInviteSheet
import com.bookclub.app.feature.clubs.settings.ClubSettingsView
import com.bookclub.app.feature.clubs.lifecycle.*
import com.bookclub.app.feature.clubs.lifecycle.components.*
import com.bookclub.app.feature.clubs.lifecycle.state.ClubLifecycleCoordinator
import com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.ClubOwnershipTransferView
import com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.state.ClubOwnershipTransferCoordinator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubManagementSheets(club: APIClub, service: ClubService, copy: BookclubCopy, capabilities: ClubDetailSurfaceCapabilities,
    lifecycle: ClubLifecycleCoordinator, ownershipTransferCoordinator: ClubOwnershipTransferCoordinator?,
    isShowingInvite: MutableState<Boolean>, isShowingSettings: MutableState<Boolean>, isShowingClose: MutableState<Boolean>,
    isShowingDelete: MutableState<Boolean>, isShowingOwnershipTransfer: MutableState<Boolean>,
    onSettingsSaved: (APIClub) -> Unit, onInvitationsClubUpdated: (APIClub) -> Unit, onClubDeleted: () -> Unit,
    onOwnershipTransferDismissed: () -> Unit, content: @Composable () -> Unit) {
    content()
    @Composable fun sheet(state: MutableState<Boolean>, allowed: Boolean = true, onDismissed: () -> Unit = {}, content: @Composable () -> Unit) {
        val childDismissAllowed = remember(state.value) { mutableStateOf(true) }
        val currentAllowed = rememberUpdatedState(allowed)
        if (state.value) ModalBottomSheet(onDismissRequest = { if (currentAllowed.value && childDismissAllowed.value) { state.value = false; onDismissed() } },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { it != SheetValue.Hidden || (currentAllowed.value && childDismissAllowed.value) })) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

            CompositionLocalProvider(LocalDismiss provides { if (currentAllowed.value && childDismissAllowed.value) { state.value = false; onDismissed() } },
                LocalBookclubSheetDismissAllowed provides childDismissAllowed, content = content)
        }
    }
    sheet(isShowingInvite) { ClubInviteSheet(club.id, club.visibleName(copy.text("clubRestrictedFallback")), service, capabilities.allowsMutation(capabilities.canInvite)) }
    sheet(isShowingSettings) { ClubSettingsView(club, service, onSettingsSaved, onInvitationsClubUpdated, onClubDeleted) }
    sheet(isShowingClose, !lifecycle.isWorking) { ClubCloseSheet(club.visibleName(copy.text("clubRestrictedFallback")), copy, lifecycle.phase, lifecycle.failure,
        onConfirm = { lifecycle.confirmClose() }, onRetry = { lifecycle.retry() }, onCancel = { lifecycle.cancel(); isShowingClose.value = false }) }
    sheet(isShowingDelete) { ClubDeleteSheet(club.id, club.visibleName(copy.text("clubRestrictedFallback")), service, copy, capabilities.allowsMutation(capabilities.canDeleteClub), onClubDeleted) }
    sheet(isShowingOwnershipTransfer, ownershipTransferCoordinator?.canDismiss != false, onOwnershipTransferDismissed) {
        ownershipTransferCoordinator?.let { ClubOwnershipTransferView(it, copy) }
    }
}
