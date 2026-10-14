package com.bookclub.app.feature.clubs.lifecycle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.clubs.overview.CancelSheet
import com.bookclub.app.feature.clubs.overview.ClubDialogAction
import com.bookclub.app.feature.clubs.overview.ClubMutationNotice
import com.bookclub.app.feature.clubs.overview.ClubSheetColumn
import com.bookclub.app.feature.home.canReopenClub
import com.bookclub.app.ui.BookclubActions
import com.bookclub.app.ui.clubCapabilities
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.displayName
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubLifecycleSheet(
    sheet: ProductSheet.ClubLifecycle,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val isReopen = sheet.action == "reopen"
    val isClose = sheet.action == "close"
    if (!isReopen && !isClose) return
    val snapshot = state.product.clubs.snapshots[sheet.clubId]
    val club = snapshot?.club ?: state.product.library.clubs.firstOrNull { it.id == sheet.clubId } ?: return
    val canConfirm = if (isReopen) {
        canReopenClub(club) && (snapshot == null || clubCapabilities(snapshot).canReopen)
    } else {
        snapshot?.let(::clubCapabilities)?.canClose == true
    }
    ClubSheetColumn {
        Text(
            copy.text(
                if (isReopen) "clubReopenTitle" else "clubCloseTitle",
                language,
                parameters = mapOf("name" to club.displayName(copy, language)),
            ),
            style = BookclubThemeValues.type.headlineMedium,
        )
        Text(
            copy.text(
                if (isReopen) "clubReopenBody" else "clubCloseBody",
                language,
                parameters = mapOf("name" to club.displayName(copy, language)),
            ),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        ClubMutationNotice(state, copy)
        BookclubButton(
            copy.text(if (isReopen) "clubReopenAction" else "clubCloseAction", language),
            onClick = { actions.closeOrReopenClub(sheet.clubId, isReopen) },
            variant = if (isReopen) BookclubButtonVariant.Solid else BookclubButtonVariant.Danger,
            enabled = canConfirm,
            isLoading = state.product.clubs.isMutating,
            leadingIcon = if (isReopen) Icons.Outlined.LockOpen else null,
        )
        CancelSheet(language, copy, actions, enabled = !state.product.clubs.isMutating)
    }
}

@Composable
internal fun ClubLeaveSheet(clubId: String, state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId] ?: return
    val canLeave = clubCapabilities(snapshot).canLeave && snapshot.club.viewerMembership?.role != "owner"
    ClubSheetColumn {
        Text(
            copy.text("clubLeaveTitle", language, parameters = mapOf("name" to snapshot.club.displayName(copy, language))),
            style = BookclubThemeValues.type.headlineMedium,
        )
        Text(
            copy.text("clubLeaveBody", language, parameters = mapOf("name" to snapshot.club.displayName(copy, language))),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            (1..5).forEach { variant ->
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = BookclubThemeValues.colors.primary)
                    Text(
                        copy.text(
                            "clubLeaveFacts",
                            language,
                            variant = variant,
                            parameters = mapOf("name" to snapshot.club.displayName(copy, language)),
                        ),
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.bodyMedium,
                    )
                }
            }
        }
        ClubMutationNotice(state, copy)
        BookclubButton(
            copy.text("clubLeaveAction", language),
            onClick = { actions.leaveClub(clubId) },
            variant = BookclubButtonVariant.Danger,
            enabled = canLeave,
            isLoading = state.product.clubs.isMutating,
        )
        CancelSheet(language, copy, actions, enabled = !state.product.clubs.isMutating)
    }
}

@Composable
internal fun ClubDeleteDialog(
    sheet: ProductSheet.ClubDelete,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[sheet.clubId]
    val canDelete = snapshot?.let(::clubCapabilities)?.canDelete == true
    val isMutating = state.product.clubs.isMutating
    AlertDialog(
        onDismissRequest = { if (!isMutating) actions.dismissSheet() },
        title = { Text(copy.text("clubDeleteTitle", language)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(snapshot?.club?.displayName(copy, language).orEmpty(), style = BookclubThemeValues.type.bodyLarge)
                Text(
                    copy.text("clubDeleteBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                if (!canDelete) BookclubNotice(copy.text("clubDeleteUnavailable", language), true)
                ClubMutationNotice(state, copy)
            }
        },
        confirmButton = {
            ClubDialogAction(
                label = copy.text("clubDeleteAction", language),
                onClick = { actions.deleteClub(sheet.clubId) },
                enabled = canDelete,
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

@Composable
internal fun TransferConfirmationSheet(
    sheet: ProductSheet.TransferConfirmation,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[sheet.clubId] ?: return
    val candidate = snapshot.memberships.firstOrNull { it.id == sheet.candidateMembershipId } ?: return
    val name = candidate.user?.displayName(copy, language) ?: copy.text("clubMemberFallback", language)
    val preview = state.product.clubs.transferPreviews[sheet.clubId]
    ClubSheetColumn {
        Text(
            copy.text(
                "clubTransferConfirmationTitle",
                language,
                parameters = mapOf("candidateName" to name, "clubName" to snapshot.club.displayName(copy, language)),
            ),
            style = BookclubThemeValues.type.headlineLarge,
        )
        BookclubCard(contentPadding = BookclubSpace.cardPaddingLg) {
            (1..4).forEach { variant ->
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = BookclubThemeValues.colors.primary)
                    Text(
                        copy.text(
                            "clubTransferConfirmationConsequences",
                            language,
                            variant = variant,
                            parameters = mapOf("candidateName" to name, "clubName" to snapshot.club.displayName(copy, language)),
                        ),
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.bodyMedium,
                    )
                }
            }
            preview?.policy?.let { policy ->
                Text(
                    copy.text(
                        "clubTransferPolicy",
                        language,
                        parameters = mapOf(
                            "current" to policy.openOwnedClubs.toString(),
                            "after" to policy.openOwnedClubsAfterTransfer.toString(),
                            "max" to policy.maxOpenOwnedClubs.toString(),
                        ),
                    ),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
        ClubMutationNotice(state, copy)
        BookclubButton(
            copy.text("clubTransferConfirm", language),
            onClick = { actions.transferOwnership(sheet.clubId, sheet.candidateMembershipId) },
            variant = BookclubButtonVariant.Danger,
            enabled = preview?.eligible == true,
            isLoading = state.product.clubs.isMutating,
        )
        CancelSheet(language, copy, actions, enabled = !state.product.clubs.isMutating)
    }
}
