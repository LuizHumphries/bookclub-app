package com.bookclub.app.feature.clubs.invitations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.clubs.overview.ClubDialogAction
import com.bookclub.app.feature.clubs.overview.ClubMutationNotice
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.feature.clubs.invitations.models.localizedDate

@Composable
internal fun ClubInvitationRevokeSheet(
    sheet: ProductSheet.InvitationRevoke,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val invitation = state.product.clubs.invitationRows[sheet.clubId]
        ?.firstOrNull { it.id == sheet.invitationId } ?: return
    val isMutating = state.product.clubs.isMutating
    AlertDialog(
        onDismissRequest = { if (!isMutating) actions.dismissSheet() },
        title = {
            Text(
                copy.text(
                    "clubInvitationRevokeTitle",
                    language,
                    parameters = mapOf("createdDate" to localizedDate(invitation.createdAt, language, copy)),
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(
                    copy.text("clubInvitationRevokeBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                ClubMutationNotice(state, copy)
            }
        },
        confirmButton = {
            ClubDialogAction(
                label = copy.text("clubInvitationRevokeConfirm", language),
                onClick = { actions.revokeInvitation(sheet.clubId, sheet.invitationId) },
                enabled = invitation.isOpen,
                isLoading = isMutating,
                destructive = true,
            )
        },
        dismissButton = {
            ClubDialogAction(
                label = copy.text("cancelAction", language),
                onClick = actions.dismissSheet,
                enabled = !isMutating,
            )
        },
    )
}
