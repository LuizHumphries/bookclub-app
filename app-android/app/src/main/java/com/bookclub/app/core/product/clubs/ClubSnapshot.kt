package com.bookclub.app.core.product.clubs

import com.bookclub.app.core.product.sharedreading.SharedReadingRound

data class ClubSnapshot(
    val club: Club,
    val memberships: List<ClubMembership>,
    val membershipPolicy: ClubMembershipPolicy?,
    val books: List<ClubBook>,
    val bookPolicy: ClubBookPolicy?,
    val readings: List<ClubReading>,
    val sharedReadingRounds: List<SharedReadingRound> = emptyList(),
)
