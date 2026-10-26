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

@Composable
internal fun ClubInvitationRevokeSheet(invitation: APIClubInvitation, copy: BookclubCopy, isWorking: Boolean,
    failure: ClubInvitationRevokeFailure?, onConfirm: suspend () -> Unit, onCancel: () -> Unit) {
    val scope = com.bookclub.app.ui.LocalBookclubTaskScope.current
    val key = when (failure) {
        null -> null
        ClubInvitationRevokeFailure.Forbidden -> "clubInvitationsLostAccess"
        ClubInvitationRevokeFailure.NotFound -> "clubInvitationNoLongerAvailable"
        ClubInvitationRevokeFailure.Expired -> "clubInvitationExpiredNotice"
        ClubInvitationRevokeFailure.AlreadyRevoked -> "clubInvitationAlreadyRevokedNotice"
        ClubInvitationRevokeFailure.AlreadyAccepted -> "clubInvitationAlreadyAcceptedNotice"
        ClubInvitationRevokeFailure.Conflict -> "clubInvitationConflictNotice"
        ClubInvitationRevokeFailure.Idempotency -> "clubInvitationIdempotencyFailed"
        ClubInvitationRevokeFailure.Connectivity, ClubInvitationRevokeFailure.Unexpected -> "clubInvitationRevokeFailed"
    }
    val canRetry = failure == null || failure == ClubInvitationRevokeFailure.Connectivity || failure == ClubInvitationRevokeFailure.Unexpected
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.stackMd, bottomPadding = BookclubSpace.stackLg) {
        Text(copy.text("clubInvitationRevokeTitle", parameters = mapOf("createdDate" to invitation.localizedCreatedDate(copy))), style = BookclubThemeValues.type.headlineMedium)
        Text(copy.text("clubInvitationRevokeBody"), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        key?.let { BookclubNotice(copy.text(it), true) }
        if (canRetry) BookclubButton(copy.text(if (failure == null) "clubInvitationRevokeConfirm" else "clubInvitationRetry"),
            { scope.launch { onConfirm() } }, variant = BookclubButtonVariant.Danger, size = BookclubButtonSize.Large,
            isLoading = isWorking, enabled = !isWorking)
        BookclubButton(copy.text(if (canRetry) "cancelAction" else "backAction"), onCancel,
            variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium, enabled = !isWorking)
    }
}
