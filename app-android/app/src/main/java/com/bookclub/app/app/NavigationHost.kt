package com.bookclub.app.app

import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.coroutines.Job

internal interface NavigationHost {
    fun loadBadges(force: Boolean = false): Unit
    fun abandonBookPickerMutation()
    fun loadClub(clubId: String, force: Boolean = false): Unit
    fun loadSharedReadingRounds(clubId: String, force: Boolean = false): Unit
    fun presentQueuedInvitationIfPossible()
    fun updateClubsState(transform: (ClubsUiState) -> ClubsUiState): Unit
    var authorSearchGeneration: Long
    fun hydrateUserBook(userBookId: String, allowWhenNotVisible: Boolean = false)
    fun loadClubBookReactions(clubId: String, clubBookId: String, force: Boolean = false)
    fun loadUserBookReactions(userBookId: String, force: Boolean = false)
    fun loadInvitations(clubId: String)
    fun loadSharedClubBook(clubId: String, clubBookId: String, force: Boolean = false)
    var authScreenGeneration: Int
    var passwordResetRequestInFlight: Boolean
    val authorSearchJob: Job?
    var clubBookSearchJob: Job?
    var clubBookSearchGeneration: Long
    val clubBookSearchGate: ClubBookSearchRequestGate
    val invitationAuthenticationHandoffs: MutableSet<String>
}
