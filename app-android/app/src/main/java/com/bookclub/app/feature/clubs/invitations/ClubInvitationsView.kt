package com.bookclub.app.feature.clubs.invitations

import androidx.compose.material3.Text
import androidx.compose.runtime.*
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.clubs.invitations.components.*
import com.bookclub.app.feature.clubs.invitations.models.*
import com.bookclub.app.feature.clubs.invitations.state.*
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
internal fun ClubInvitationsView(clubID: String, service: ClubService, onClubUpdated: (APIClub) -> Unit = {}) {
    val copy = LocalProductCopy.current.bookclubCopy(LocalAppSettings.current.language)
    val dismiss = LocalDismiss.current
    val toasts = LocalBookclubToasts.current
    val coordinator = remember(clubID, service) { ClubInvitationsCoordinator(clubID, service, onClubUpdated) }
    val confirmation = remember { mutableStateOf<APIClubInvitation?>(null) }
    val scope = rememberCoroutineScope()
    fun reconcileConfirmation() {
        if (coordinator.convergenceSuspended || coordinator.revokingInvitationID != null) return
        val current = confirmation.value ?: return
        confirmation.value = coordinator.rows.firstOrNull { it.id == current.id && it.status == "open" && coordinator.canManageInvitations }
    }
    DisposableEffect(coordinator) { coordinator.markVisible(); onDispose { coordinator.markDismissed() } }
    LaunchedEffect(clubID) { coordinator.load() }
    BookclubDetailScaffold("", copy.text("backAction"), dismiss) {
        ClubInvitationsSheets(coordinator, copy, confirmation, { toasts.show(it) }, ::reconcileConfirmation) {
            BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.None, topPadding = BookclubSpace.zero,
                isRefreshing = coordinator.isRefreshing, onRefresh = { scope.launch { coordinator.refresh() } }) {
                Text(copy.text("clubInvitationsTitle"), style = BookclubThemeValues.type.headlineLarge)
                val noticeKey = when (coordinator.notice) {
                    ClubInvitationsNotice.NotFound -> "clubInvitationNoLongerAvailable"
                    ClubInvitationsNotice.Expired -> "clubInvitationExpiredNotice"
                    ClubInvitationsNotice.AlreadyRevoked -> "clubInvitationAlreadyRevokedNotice"
                    ClubInvitationsNotice.AlreadyAccepted -> "clubInvitationAlreadyAcceptedNotice"
                    ClubInvitationsNotice.Conflict -> "clubInvitationConflictNotice"
                    else -> null
                }
                noticeKey?.let { BookclubNotice(copy.text(it), false) }
                when {
                    coordinator.isInitialLoading -> ClubInvitationsLoadingState(copy.text("clubInvitationsLoading"))
                    coordinator.phase == ClubInvitationsPhase.AccessLost -> ClubInvitationsAccessLost(copy, dismiss)
                    coordinator.rows.isEmpty() -> {
                        val initialFailure = coordinator.phase == ClubInvitationsPhase.InitialFailure
                        val refreshFailure = coordinator.phase == ClubInvitationsPhase.RefreshFailure
                        ClubInvitationsEmptyState(copy.text(if (initialFailure) "clubInvitationsInitialFailed" else if (refreshFailure) "clubInvitationsRefreshFailedTitle" else "clubInvitationsEmptyTitle"),
                            copy.text(if (initialFailure) "clubInvitationsInitialFailureBody" else if (refreshFailure) "clubInvitationsRefreshFailed" else "clubInvitationsEmptyBody"),
                            copy.text("clubRetry"), if (initialFailure || refreshFailure) ({ scope.launch { if (initialFailure) coordinator.load() else coordinator.refresh() }; Unit }) else null)
                    }
                    else -> ClubInvitationsList(coordinator.rows, copy, coordinator.notice == ClubInvitationsNotice.RefreshFailure,
                        coordinator.canManageInvitations, coordinator::isRevoking) { invitation ->
                        if (coordinator.canManageInvitations && invitation.status == "open" && coordinator.revokingInvitationID == null) confirmation.value = invitation
                    }
                }
            }
        }
    }
}
