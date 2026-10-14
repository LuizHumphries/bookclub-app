package com.bookclub.app.feature.clubs.invitations

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.clubs.detail.models.clubCapabilities
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop

@Composable
fun ClubInvitationsScreen(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val rows = state.product.clubs.invitationRows[clubId]
    val snapshot = state.product.clubs.snapshots[clubId]
    val canRevoke = snapshot?.let(::clubCapabilities)?.canManageInvitations == true
    LaunchedEffect(clubId) {
        actions.loadClub(clubId, false)
        actions.loadInvitations(clubId)
    }
    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.None,
        isRefreshing = clubId in state.product.clubs.invitationLoadingClubIds && rows != null,
        onRefresh = { actions.loadInvitations(clubId) },
    ) {
        BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
        Text(copy.text("clubInvitationsTitle", language), style = BookclubThemeValues.type.headlineLarge)
        val isLoading = clubId in state.product.clubs.invitationLoadingClubIds
        val loadNotice = state.product.clubs.invitationNotices[clubId]
        if (!rows.isNullOrEmpty() && loadNotice != null) {
            BookclubNotice(loadNotice, true)
        }
        when {
            rows == null && isLoading -> ClubInvitationsLoadingState(copy.text("clubInvitationsLoading", language))
            rows == null && loadNotice != null -> BookclubEmptyState(
                copy.text("clubInvitationsInitialFailed", language),
                copy.text("clubInvitationsInitialFailureBody", language),
                Icons.Outlined.Email,
                accent = BookclubThemeValues.accents.lagoon,
                action = copy.text("clubRetry", language),
                onAction = { actions.loadInvitations(clubId) },
            )
            rows == null -> ClubInvitationsLoadingState(copy.text("clubInvitationsLoading", language))
            rows.isEmpty() && loadNotice != null -> BookclubEmptyState(
                copy.text("clubInvitationsRefreshFailedTitle", language),
                loadNotice,
                Icons.Outlined.Email,
                accent = BookclubThemeValues.accents.lagoon,
                action = copy.text("clubRetry", language),
                onAction = { actions.loadInvitations(clubId) },
            )
            rows.isEmpty() -> BookclubEmptyState(
                // intentionally no CTA: invitation creation stays in the Club detail Invite action; this screen only lists and revokes invitations.
                copy.text("clubInvitationsEmptyTitle", language),
                copy.text("clubInvitationsEmptyBody", language),
                Icons.Outlined.Email,
                accent = BookclubThemeValues.accents.lagoon,
            )
            else -> BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
                rows.forEachIndexed { index, invitation ->
                    ClubInvitationRow(invitation, canRevoke, copy, language) {
                        actions.showSheet(ProductSheet.InvitationRevoke(clubId, invitation.id))
                    }
                    if (index != rows.lastIndex) BookclubDivider()
                }
            }
        }
    }
}
