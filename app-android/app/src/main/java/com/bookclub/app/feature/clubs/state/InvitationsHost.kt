package com.bookclub.app.feature.clubs.state

import com.bookclub.app.app.*
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*

internal interface InvitationsHost {
    fun showSheet(sheet: ProductSheet)
    fun closeAllSheets()
    fun loadProduct(force: Boolean = false)
    fun updateClubsState(transform: (ClubsUiState) -> ClubsUiState): Unit
    fun upsertClub(clubs: List<Club>, club: Club, front: Boolean = false): List<Club>
    var pendingInvitationToken: String?
    fun loadClub(clubId: String, force: Boolean = false)
    fun setClubMutation(active: Boolean)
    fun setClubFailure(error: Throwable?, fallbackKey: String)
    val clubRemovalGenerations: MutableMap<String, Long>
    val invitationAuthenticationHandoffs: MutableSet<String>
}
