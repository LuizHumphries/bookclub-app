package com.bookclub.app.feature.clubs.invitations.state

import androidx.compose.runtime.*
import com.bookclub.app.feature.clubs.invitations.models.*
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.models.ClubAccess
import com.bookclub.app.feature.clubs.models.ClubState
import com.bookclub.app.feature.clubs.services.*

class ClubInvitationsCoordinator(val clubID: String,
    internal val listOperation: suspend () -> List<APIClubInvitation>,
    internal val revokeOperation: suspend (String, String) -> APIClubInvitation,
    internal val clubOperation: (suspend () -> APIClub)? = null,
    internal val onClubUpdated: (APIClub) -> Unit = {}) {
    constructor(clubID: String, service: ClubService, onClubUpdated: (APIClub) -> Unit = {}) : this(
        clubID, { service.listInvitations(clubID) }, { id, mutation -> service.revokeInvitation(clubID, id, mutation) },
        { service.club(clubID) }, onClubUpdated)
    var rows by mutableStateOf<List<APIClubInvitation>>(emptyList()); internal set
    var club by mutableStateOf<APIClub?>(null); internal set
    var phase by mutableStateOf<ClubInvitationsPhase>(ClubInvitationsPhase.InitialLoading); internal set
    var notice by mutableStateOf<ClubInvitationsNotice?>(null); internal set
    var revokingInvitationID by mutableStateOf<String?>(null); internal set
    var revokeFailure by mutableStateOf<ClubInvitationRevokeFailure?>(null); internal set
    var convergenceSuspended by mutableStateOf(false); internal set
    internal var loadGeneration = 0L
    internal var mutationFence = 0L
    internal var initialRequestInFlight = false
    internal val mutationIDs = mutableMapOf<String, String>()
    internal var isDismissed = false
    val isInitialLoading: Boolean get() = phase == ClubInvitationsPhase.InitialLoading
    val isRefreshing: Boolean get() = phase == ClubInvitationsPhase.Refreshing
    val canManageInvitations: Boolean get() = !convergenceSuspended && (clubOperation == null ||
        (club?.state == ClubState.Open && ClubAccess.canManageInvitations(club)))
    fun isRevoking(invitationID: String): Boolean = revokingInvitationID == invitationID
    fun mutationID(invitationID: String): String? = mutationIDs[invitationID]
    fun markVisible() { isDismissed = false }
    fun markDismissed() { isDismissed = true; loadGeneration++; initialRequestInFlight = false }
}
