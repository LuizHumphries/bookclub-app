package com.bookclub.app.feature.clubs.models

import kotlinx.serialization.Serializable


data class ClubBooksResult(val clubBooks: List<APIClubBook>, val policy: ClubBookPolicy?)

@Serializable
data class ClubBookPolicy(
    val maxAvailableClubBooks: Int? = null,
    val availableClubBooks: Int? = null,
) {
    /** A partial policy keeps the server-enforced fallback for older responses. */
    val isAtCapacity: Boolean
        get() = maxAvailableClubBooks != null &&
            availableClubBooks != null &&
            availableClubBooks >= maxAvailableClubBooks
}

@Serializable
data class APIClubBooksResponse(val clubBooks: List<APIClubBook>, val policy: ClubBookPolicy? = null)
@Serializable
data class APIClubBooksPage(val clubBooks: List<APIClubBook>, val policy: ClubBookPolicy? = null, val page: Int, val limit: Int, val hasNextPage: Boolean)
