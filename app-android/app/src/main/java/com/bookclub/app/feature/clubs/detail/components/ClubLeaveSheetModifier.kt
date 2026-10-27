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

import com.bookclub.app.feature.clubs.lifecycle.leave.*
import com.bookclub.app.feature.clubs.lifecycle.leave.state.ClubLeaveCoordinator
import com.bookclub.app.feature.clubs.lifecycle.leave.components.ClubLeaveSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubLeaveSheetModifier(club: APIClub?, copy: BookclubCopy, coordinator: ClubLeaveCoordinator?, isPresented: MutableState<Boolean>,
    onDismiss: () -> Unit, onCancel: () -> Unit, content: @Composable () -> Unit) {
    content()
    if (isPresented.value && coordinator != null && club != null) {
        ModalBottomSheet(onDismissRequest = { if (coordinator.canDismiss) { isPresented.value = false; onDismiss() } },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { it != SheetValue.Hidden || !coordinator.requiresExplicitResolution })) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

            ClubLeaveSheet(club.visibleName(copy.text("clubRestrictedFallback")), copy, coordinator.phase, coordinator.failure, coordinator.requiresExplicitResolution,
                onConfirm = { coordinator.confirm() }, onRetry = { coordinator.retry() }, onCancel = onCancel)
        }
    }
}
