package com.bookclub.app.feature.clubs.invitations

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.clubs.overview.ClubDialogAction
import com.bookclub.app.feature.clubs.overview.ClubMutationNotice
import com.bookclub.app.feature.clubs.overview.ClubSheetColumn
import com.bookclub.app.ui.BookclubActions
import com.bookclub.app.ui.clubCapabilities
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.displayName
import com.bookclub.app.ui.localizedDate
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubInviteSheet(clubId: String, state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId]
    val club = snapshot?.club
    val issued = state.product.clubs.issuedInvitations[clubId]
    val canIssue = snapshot?.let(::clubCapabilities)?.canInvite == true
    val context = LocalContext.current
    ClubSheetColumn {
        if (!canIssue) {
            BookclubNotice(copy.text("clubClosedNotice", language), false)
        }
        Text(copy.text("clubInviteTitle", language), style = BookclubThemeValues.type.headlineLarge)
        Text(
            copy.text("clubInviteSubtitle", language),
            style = BookclubThemeValues.type.bodyLarge,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        if (canIssue && issued == null) {
            BookclubCard(
                contentPadding = BookclubSpace.cardPaddingLg,
                contentSpacing = BookclubSpace.stackMd,
            ) {
                Text(copy.text("clubInviteReady", language), style = BookclubThemeValues.type.headlineSmall)
                BookclubButton(
                    copy.text("clubInviteCreate", language),
                    onClick = { actions.issueInvitation(clubId) },
                    size = BookclubButtonSize.Medium,
                    isLoading = state.product.clubs.isMutating,
                )
            }
        } else if (canIssue && issued != null) {
            val shareValue = issued.shareUrl.takeIf(String::isNotBlank) ?: issued.token
            val hasShareUrl = issued.shareUrl.isNotBlank()
            BookclubCard(
                contentPadding = BookclubSpace.cardPaddingLg,
                contentSpacing = BookclubSpace.stackMd,
            ) {
                Text(copy.text("clubInviteReady", language), style = BookclubThemeValues.type.headlineSmall)
                InviteValue(
                    copy.text(if (hasShareUrl) "clubInviteLinkLabel" else "clubInviteTokenLabel", language),
                    shareValue,
                    copy.text(if (hasShareUrl) "clubInviteLinkBody" else "clubInviteTokenBody", language),
                )
                BookclubButton(
                    copy.text("clubInviteShare", language),
                    onClick = {
                        val displayName = club?.displayName(copy, language).orEmpty()
                        val message = "${copy.text("clubInviteShareMessage", language, parameters = mapOf("clubName" to displayName))}\n$shareValue"
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, copy.text("clubInviteShareSubject", language, parameters = mapOf("clubName" to displayName)))
                            putExtra(Intent.EXTRA_TEXT, message)
                        }
                        context.startActivity(Intent.createChooser(intent, copy.text("clubInviteShare", language)))
                    },
                    size = BookclubButtonSize.Medium,
                    leadingIcon = Icons.Outlined.Share,
                )
            }
        }
        ClubMutationNotice(state, copy)
        BookclubButton(
            copy.text("cancelAction", language),
            onClick = actions.dismissSheet,
            variant = BookclubButtonVariant.Text,
            size = BookclubButtonSize.Medium,
            enabled = !state.product.clubs.isMutating,
        )
    }
}

@Composable
private fun InviteValue(title: String, value: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        Text(title, style = BookclubThemeValues.type.labelBold)
        Text(
            value,
            modifier = Modifier.clearAndSetSemantics { contentDescription = title },
            style = BookclubThemeValues.type.labelSmall,
        )
        Text(body, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
    }
}

@Composable
internal fun InvitationRevokeDialog(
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
