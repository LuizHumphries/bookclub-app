package com.bookclub.app.feature.clubs.invitations.state

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.clubs.invitations.models.*
import com.bookclub.app.feature.clubs.models.APIClub
import kotlinx.coroutines.CancellationException

suspend fun ClubInvitationsCoordinator.load() {
    if (isDismissed || revokingInvitationID != null || (rows.isEmpty() && initialRequestInFlight)) return
    performLoad()
}
suspend fun ClubInvitationsCoordinator.refresh() {
    if (!isDismissed && revokingInvitationID == null) performLoad()
}
internal suspend fun ClubInvitationsCoordinator.performLoad() {
    val generation = ++loadGeneration
    val fence = mutationFence
    if (rows.isEmpty()) { initialRequestInFlight = true; phase = ClubInvitationsPhase.InitialLoading }
    else phase = ClubInvitationsPhase.Refreshing
    try {
        val incoming: List<APIClubInvitation>
        val loadedClub: APIClub?
        if (clubOperation != null) {
            incoming = try { listOperation() } catch (error: Throwable) {
                if (isConflict(error)) convergenceSuspended = true
                if (!isConflict(error)) throw error
                val authoritative = try { clubOperation.invoke() } catch (_: Throwable) { throw error }
                if (generation != loadGeneration || fence != mutationFence || isDismissed || revokingInvitationID != null) throw error
                adoptClub(authoritative)
                listOperation()
            }
            loadedClub = clubOperation.invoke()
        } else { incoming = listOperation(); loadedClub = null }
        if (generation != loadGeneration || fence != mutationFence || isDismissed || revokingInvitationID != null) return
        initialRequestInFlight = false
        loadedClub?.let(::adoptClub)
        rows = APIClubInvitation.newestFirst(incoming)
        if (convergenceSuspended && clubOperation != null && loadedClub != null) convergenceSuspended = false
        notice = null; phase = ClubInvitationsPhase.Loaded
    } catch (error: Throwable) {
        if (generation != loadGeneration || fence != mutationFence || isDismissed) return
        initialRequestInFlight = false
        when {
            error is CancellationException -> { notice = if (rows.isEmpty()) ClubInvitationsNotice.InitialFailure else null; phase = if (rows.isEmpty()) ClubInvitationsPhase.InitialFailure else ClubInvitationsPhase.Loaded }
            isForbidden(error) -> { notice = ClubInvitationsNotice.LostAccess; phase = ClubInvitationsPhase.AccessLost }
            isConflict(error) -> { convergenceSuspended = true; notice = ClubInvitationsNotice.Conflict; phase = ClubInvitationsPhase.Loaded }
            rows.isEmpty() -> { notice = ClubInvitationsNotice.InitialFailure; phase = ClubInvitationsPhase.InitialFailure }
            else -> { notice = ClubInvitationsNotice.RefreshFailure; phase = ClubInvitationsPhase.RefreshFailure }
        }
    }
}
internal suspend fun ClubInvitationsCoordinator.converge(notice: ClubInvitationsNotice) {
    this.notice = notice; refresh()
    revokeFailure = when (phase) {
        ClubInvitationsPhase.Loaded -> { this.notice = notice; null }
        ClubInvitationsPhase.RefreshFailure -> ClubInvitationRevokeFailure.Connectivity
        else -> null
    }
}
internal fun ClubInvitationsCoordinator.adoptClub(club: APIClub) { this.club = club; onClubUpdated(club) }
internal fun ClubInvitationsCoordinator.isForbidden(error: Throwable): Boolean = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.let { it.status == 403 || it.code?.rawValue == "FORBIDDEN" } == true
internal fun ClubInvitationsCoordinator.isConflict(error: Throwable): Boolean = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.let { it.status == 409 || it.code?.rawValue in setOf("CLUB_CLOSED", "CLUB_OWNERSHIP_TRANSFER_REQUIRED", "MEMBERSHIP_ROLE_CONFLICT", "MEMBERSHIP_NOT_ACTIVE", "MEMBERSHIP_NOT_FOUND", "OWNERSHIP_TRANSFER_REQUIRED") } == true
