package com.bookclub.app.feature.clubs.detail.models

import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.books.models.latestOpenClubReadingsByMembership

data class ClubLeaderboardProjection(val scopes: List<APIClubBook> = emptyList(), val rows: List<Row> = emptyList(), val hasActiveReaders: Boolean = false) {
    data class Row(val id: String, val pages: Long, val membership: APIClubMembership?)
    fun displayedRank(index: Int): Int = if (hasActiveReaders) index + 1 else 0
    companion object {
        fun resolve(books: List<APIClubBook>, readings: List<APIClubReading>, memberships: List<APIClubMembership>, scope: String?): ClubLeaderboardProjection {
            val open = latestOpenClubReadingsByMembership(readings).values
            val pagesByMember = open.filter { scope == null || it.clubBookId == scope }.groupBy { it.clubMembershipId }.mapValues { (_, rows) -> rows.sumOf { it.trackedPages ?: 0L } }
            val membersByID = memberships.groupBy { it.id }.mapValues { it.value.first() }
            val active = pagesByMember.isNotEmpty()
            val rows = if (active) pagesByMember.map { (id, pages) -> Row(id, pages, membersByID[id]) }.sortedWith(compareByDescending<Row> { it.pages }.thenBy { it.id })
                else if (books.isEmpty()) emptyList() else memberships.filter { it.state == "active" }.sortedBy { it.id }.map { Row(it.id, 0L, it) }
            return ClubLeaderboardProjection(books, rows, active)
        }
    }
}
