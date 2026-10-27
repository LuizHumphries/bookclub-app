package com.bookclub.app.feature.clubs.invitations.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.invitations.models.*
import com.bookclub.app.feature.clubs.invitations.state.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubInvitationsSheets(coordinator: ClubInvitationsCoordinator, copy: BookclubCopy,
    confirmation: MutableState<APIClubInvitation?>, onToast: (String) -> Unit, onReconcile: () -> Unit,
    content: @Composable () -> Unit) {
    content()
    LaunchedEffect(coordinator.rows, coordinator.club, coordinator.revokingInvitationID) { onReconcile() }
    LaunchedEffect(coordinator.phase, coordinator.notice, coordinator.convergenceSuspended) {
        if (coordinator.phase == ClubInvitationsPhase.AccessLost || coordinator.notice == ClubInvitationsNotice.Conflict || coordinator.convergenceSuspended) confirmation.value = null
    }
    val invitation = confirmation.value ?: return
    val working = coordinator.isRevoking(invitation.id)
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = false, confirmValueChange = { it != SheetValue.Hidden || !coordinator.isRevoking(invitation.id) })
    DisposableEffect(invitation.id) { onDispose { coordinator.cancelRevoke(invitation.id) } }
    ModalBottomSheet(onDismissRequest = { if (!working) { coordinator.cancelRevoke(invitation.id); confirmation.value = null } }, sheetState = state) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        ClubInvitationRevokeSheet(invitation, copy, working, coordinator.revokeFailure,
            onConfirm = {
                when (coordinator.revoke(invitation.id)) {
                    null -> { confirmation.value = null; onToast(copy.text("clubInvitationRevokedToast")) }
                    ClubInvitationRevokeFailure.Forbidden -> confirmation.value = null
                    else -> Unit
                }
            }, onCancel = { coordinator.cancelRevoke(invitation.id); confirmation.value = null })
    }
}
