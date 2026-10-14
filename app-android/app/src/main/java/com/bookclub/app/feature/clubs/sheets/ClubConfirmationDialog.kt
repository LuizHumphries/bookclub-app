package com.bookclub.app.feature.clubs.sheets

import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.clubs.invitations.ClubInvitationRevokeSheet
import com.bookclub.app.feature.clubs.lifecycle.ClubDeleteSheet
import com.bookclub.app.feature.clubs.members.ClubMemberConfirmSheet
import com.bookclub.app.app.BookclubActions

@Composable
fun ClubConfirmationDialog(
    sheet: ProductSheet,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    when (sheet) {
        is ProductSheet.ClubDelete -> ClubDeleteSheet(sheet, state, copy, actions)
        is ProductSheet.ClubMemberConfirm -> ClubMemberConfirmSheet(sheet, state, copy, actions)
        is ProductSheet.InvitationRevoke -> ClubInvitationRevokeSheet(sheet, state, copy, actions)
        else -> Unit
    }
}
