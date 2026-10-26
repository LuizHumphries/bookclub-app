package com.bookclub.app.feature.clubs.detail.models

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.feature.clubs.models.APIClubMembership
import com.bookclub.app.feature.clubs.models.APIClubReading
import com.bookclub.app.feature.clubs.lifecycle.models.ClubLifecycleEvent
import com.bookclub.app.feature.clubs.models.ClubBookPolicy
import com.bookclub.app.feature.clubs.models.ClubMembershipPolicy

class ClubDetailProjection(snapshot: ClubSnapshot? = null) {
    var club: APIClub? by mutableStateOf(snapshot?.club)
    var memberships: List<APIClubMembership> by mutableStateOf(snapshot?.memberships.orEmpty())
    var membershipPolicy: ClubMembershipPolicy? by mutableStateOf(snapshot?.membershipPolicy)
    var clubBookPolicy: ClubBookPolicy? by mutableStateOf(snapshot?.clubBookPolicy)
    var books: List<APIClubBook> by mutableStateOf(snapshot?.books.orEmpty())
    var readings: List<APIClubReading> by mutableStateOf(snapshot?.readings.orEmpty())
    var isLoading: Boolean by mutableStateOf(false)
    var loadError: String? by mutableStateOf(null)
    var lastLifecycleEvent: ClubLifecycleEvent? by mutableStateOf(null)
        private set
    var lifecycleEventRevision: Long by mutableStateOf(0L)
        private set

    fun recordLifecycleEvent(event: ClubLifecycleEvent) {
        lastLifecycleEvent = event
        lifecycleEventRevision++
    }

    fun apply(snapshot: ClubSnapshot) {
        club = snapshot.club; memberships = snapshot.memberships
        membershipPolicy = snapshot.membershipPolicy; clubBookPolicy = snapshot.clubBookPolicy
        books = snapshot.books; readings = snapshot.readings; isLoading = false; loadError = null
    }

    fun applyReturnedClub(club: APIClub) { this.club = club; isLoading = false; loadError = null }
}
