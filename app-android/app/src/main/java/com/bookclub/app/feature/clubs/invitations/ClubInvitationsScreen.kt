package com.bookclub.app.feature.clubs.invitations

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.clubs.detail.models.clubCapabilities
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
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
            rows == null && loadNotice != null -> ClubInvitationsEmptyState(
                title = copy.text("clubInvitationsInitialFailed", language),
                message = copy.text("clubInvitationsInitialFailureBody", language),
                retryLabel = copy.text("clubRetry", language),
                onRetry = { actions.loadInvitations(clubId) },
            )
            rows == null -> ClubInvitationsLoadingState(copy.text("clubInvitationsLoading", language))
            rows.isEmpty() && loadNotice != null -> ClubInvitationsEmptyState(
                title = copy.text("clubInvitationsRefreshFailedTitle", language),
                message = loadNotice,
                retryLabel = copy.text("clubRetry", language),
                onRetry = { actions.loadInvitations(clubId) },
            )
            rows.isEmpty() -> ClubInvitationsEmptyState(
                // intentionally no CTA: invitation creation stays in the Club detail Invite action; this screen only lists and revokes invitations.
                title = copy.text("clubInvitationsEmptyTitle", language),
                message = copy.text("clubInvitationsEmptyBody", language),
                retryLabel = copy.text("clubRetry", language),
                onRetry = null,
            )
            else -> ClubInvitationsList(
                rows = rows,
                copy = copy,
                language = language,
                canRevoke = canRevoke,
                onRevoke = { invitation ->
                    actions.showSheet(ProductSheet.InvitationRevoke(clubId, invitation.id))
                },
            )
        }
    }
}
