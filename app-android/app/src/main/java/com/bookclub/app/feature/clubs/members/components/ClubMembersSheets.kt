package com.bookclub.app.feature.clubs.members.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.localizedAPIErrorMessage
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.feature.clubs.services.contract.MembershipAction
import com.bookclub.app.feature.clubs.services.contract.SafetyReportTarget
import com.bookclub.app.feature.clubs.vault.SafetyReportSheet
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.LocalBookclubSheetDismissAllowed
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubMembersSheets(clubID: String, service: ClubService, copy: BookclubCopy, isClubWritable: Boolean,
    canReport: (APIClubMembership) -> Boolean, selectedMembership: MutableState<APIClubMembership?>,
    pendingSafetyReportTarget: MutableState<SafetyReportTarget?>, safetyReportTarget: MutableState<SafetyReportTarget?>,
    isShowingSafetyReport: MutableState<Boolean>, onMemberChanged: (APIClubMembership, APIClubMembership?) -> Unit,
    content: @Composable () -> Unit) {
    content()
    val membership = selectedMembership.value
    if (membership != null) ModalBottomSheet(onDismissRequest = { selectedMembership.value = null }) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        CompositionLocalProvider(LocalDismiss provides { selectedMembership.value = null }) {
            ClubMemberActionsSheet(clubID, membership, service, copy, isClubWritable, canReport(membership),
                onReport = { pendingSafetyReportTarget.value = SafetyReportTarget.MemberProfile(clubID, membership.id); selectedMembership.value = null },
                onChanged = { onMemberChanged(membership, it) })
        }
    }
    LaunchedEffect(membership) {
        if (membership == null) pendingSafetyReportTarget.value?.let {
            pendingSafetyReportTarget.value = null
            withFrameNanos { }
            safetyReportTarget.value = it; isShowingSafetyReport.value = true
        }
    }
    val reportDismissAllowed = remember(isShowingSafetyReport.value) { mutableStateOf(true) }
    if (isShowingSafetyReport.value) safetyReportTarget.value?.let { target ->
        ModalBottomSheet(onDismissRequest = { if (reportDismissAllowed.value) { isShowingSafetyReport.value = false; safetyReportTarget.value = null } },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { it != SheetValue.Hidden || reportDismissAllowed.value })) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

            CompositionLocalProvider(LocalBookclubSheetDismissAllowed provides reportDismissAllowed, LocalDismiss provides { isShowingSafetyReport.value = false; safetyReportTarget.value = null }) {
                SafetyReportSheet(target, service.contractService)
            }
        }
    }
}
