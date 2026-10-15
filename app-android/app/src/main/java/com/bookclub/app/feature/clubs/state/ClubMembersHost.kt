package com.bookclub.app.feature.clubs.state

import com.bookclub.app.app.*
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*

internal interface ClubMembersHost {
    fun closeAllSheets()
    fun updateClubsState(transform: (ClubsUiState) -> ClubsUiState): Unit
    fun setClubMutation(active: Boolean): Unit
    fun setClubFailure(error: Throwable?, fallbackKey: String): Unit
    fun installClubProjection(club: Club)
    fun publishMembershipChange(clubId: String, membershipId: String, updated: ClubMembership?)
    fun refreshClubAfterAcceptedMutation(clubId: String)
    fun replaceMembership(clubId: String, membership: ClubMembership)
}
