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

import com.bookclub.app.feature.clubs.members.components.ClubMemberActionsSheet
import com.bookclub.app.feature.clubs.vault.SafetyReportSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubMemberSheets(clubID: String, service: ClubService, copy: BookclubCopy, isClubWritable: Boolean,
    selectedMembership: MutableState<APIClubMembership?>, isShowingSafetyReport: MutableState<Boolean>,
    safetyReportTarget: MutableState<SafetyReportTarget?>, pendingSafetyReportTarget: MutableState<SafetyReportTarget?>,
    canReport: (APIClubMembership) -> Boolean, onReport: (APIClubMembership) -> Unit,
    onMemberChanged: (APIClubMembership, APIClubMembership?) -> Unit, content: @Composable () -> Unit) {
    content()
    val reportDismissAllowed = remember(isShowingSafetyReport.value) { mutableStateOf(true) }
    if (isShowingSafetyReport.value) safetyReportTarget.value?.let { target ->
        ModalBottomSheet(onDismissRequest = { if (reportDismissAllowed.value) { isShowingSafetyReport.value = false; safetyReportTarget.value = null } }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { it != SheetValue.Hidden || reportDismissAllowed.value })) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

            CompositionLocalProvider(LocalBookclubSheetDismissAllowed provides reportDismissAllowed, LocalDismiss provides { isShowingSafetyReport.value = false; safetyReportTarget.value = null }) { SafetyReportSheet(target, service.contractService) }
        }
    }
    val membership = selectedMembership.value
    membership?.let {
        ModalBottomSheet(onDismissRequest = { selectedMembership.value = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

            CompositionLocalProvider(LocalDismiss provides { if (selectedMembership.value?.id == membership.id) selectedMembership.value = null }) {
                ClubMemberActionsSheet(clubID, membership, service, copy, isClubWritable, canReport(membership), { onReport(membership) }, { onMemberChanged(membership, it) })
            }
        }
    }
    LaunchedEffect(membership) {
        if (membership == null) pendingSafetyReportTarget.value?.let { target ->
            pendingSafetyReportTarget.value = null; withFrameNanos { }; safetyReportTarget.value = target; isShowingSafetyReport.value = true
        }
    }
}
