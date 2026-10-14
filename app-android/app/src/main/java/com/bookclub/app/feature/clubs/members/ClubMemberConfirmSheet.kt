package com.bookclub.app.feature.clubs.members

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.MembershipMutation
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.feature.clubs.overview.ClubDialogAction
import com.bookclub.app.feature.clubs.overview.ClubMutationNotice
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubMemberConfirmSheet(
    sheet: ProductSheet.ClubMemberConfirm,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val blocking = sheet.action == "block"
    val membership = state.product.clubs.snapshots[sheet.clubId]
        ?.memberships?.firstOrNull { it.id == sheet.membershipId }
    val memberName = membership?.user?.displayName(copy, language) ?: copy.text("clubMemberFallback", language)
    val isMutating = state.product.clubs.isMutating
    AlertDialog(
        onDismissRequest = { if (!isMutating) actions.dismissSheet() },
        title = {
            Text(copy.text(if (blocking) "clubBlockMemberTitle" else "clubRemoveMemberTitle", language))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(memberName, style = BookclubThemeValues.type.bodyLarge)
                Text(
                    copy.text(if (blocking) "clubBlockMemberBody" else "clubRemoveMemberBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                ClubMutationNotice(state, copy)
            }
        },
        confirmButton = {
            ClubDialogAction(
                label = copy.text(if (blocking) "clubBlockMember" else "clubRemoveMember", language),
                onClick = {
                    if (blocking) actions.changeMembership(sheet.clubId, sheet.membershipId, MembershipMutation.Block)
                    else actions.removeMembership(sheet.clubId, sheet.membershipId)
                },
                isLoading = isMutating,
                destructive = true,
            )
        },
        dismissButton = {
            ClubDialogAction(
                copy.text("cancelAction", language),
                actions.dismissSheet,
                enabled = !isMutating,
            )
        },
    )
}
