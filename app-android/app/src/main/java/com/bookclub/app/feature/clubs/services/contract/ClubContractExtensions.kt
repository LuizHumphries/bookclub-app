package com.bookclub.app.feature.clubs.services.contract

import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.invitations.models.APIClubInvitation

val APIClub.typedAvailableActions: List<ClubAction> get() = availableActions
fun APIClub.can(action: ClubAction): Boolean = action in typedAvailableActions
fun APIClub.canLifecycle(action: ClubAction): Boolean = when {
    state == ClubState.Open && action == ClubAction.Close -> can(action)
    state == ClubState.Closed && action == ClubAction.Reopen -> can(action)
    else -> false
}
val APIClub.isReadOnly: Boolean get() = state.isReadOnly
val APIClubMembership.typedAvailableActions: List<MembershipAction> get() = availableActions.orEmpty()
fun APIClubMembership.can(action: MembershipAction): Boolean = action in typedAvailableActions
val APIClubInvitation.typedStatus: InvitationStatus get() = InvitationStatus(status)
val APIClubInvitation.typedCloseReason: InvitationCloseReason? get() = closeReason?.let(::InvitationCloseReason)
val APIClubReading.typedOutcome: ClubReadingOutcome? get() = outcome?.let(::ClubReadingOutcome)
