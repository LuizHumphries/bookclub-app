package com.bookclub.app.feature.clubs.detail.models

import com.bookclub.app.feature.clubs.models.ClubBookPolicy
import com.bookclub.app.feature.clubs.models.ClubMembershipPolicy
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.feature.clubs.models.APIClubMembership
import com.bookclub.app.feature.clubs.models.APIClubReading
import com.bookclub.app.feature.clubs.models.ClubBookConnection
import com.bookclub.app.feature.clubs.models.ClubReading
import com.bookclub.app.feature.clubs.models.ClubState
import com.bookclub.app.feature.clubs.models.ClubSummary
import com.bookclub.app.feature.library.models.BookSummary

data class ClubSnapshot(
    val club: APIClub,
    val memberships: List<APIClubMembership>,
    val membershipPolicy: ClubMembershipPolicy?,
    val clubBookPolicy: ClubBookPolicy? = null,
    val clubBookLoadEpoch: Long? = null,
    val clubBookLoadGeneration: Long? = null,
    val books: List<APIClubBook>,
    val readings: List<APIClubReading>,
) {
    val activeMemberCount: Int get() = memberships.count { it.state == "active" }

    fun viewerActiveReading(clubBookID: String): APIClubReading? {
        val viewer = club.viewerMembership ?: return null
        if (club.state != ClubState.Open || viewer.role !in setOf("owner", "admin", "member") || viewer.state != "active") return null
        val roster = memberships.filter { it.id == viewer.id }.singleOrNull() ?: return null
        if (roster.role != viewer.role || roster.state != "active") return null
        return readings.firstOrNull {
            it.clubBookId == clubBookID && it.clubMembershipId == viewer.id && it.outcome == null && it.isLifecycleActive
        }
    }

    fun replacingClubReading(returned: APIClubReading, matching: APIClubReading): ClubSnapshot? {
        if (!matches(returned, matching)) return null
        val index = readings.indexOfFirst { matches(it, matching) }
        if (index < 0) return null
        return copy(readings = readings.toMutableList().also { it[index] = returned })
    }

    fun installingClubReading(returned: APIClubReading, matching: APIClubReading): ClubSnapshot? {
        if (!matches(returned, matching)) return null
        val index = readings.indexOfFirst { matches(it, matching) }
        return copy(readings = readings.toMutableList().also { if (index < 0) it.add(returned) else it[index] = returned })
    }

    fun replacingClubBook(returned: APIClubBook, matching: String): ClubSnapshot? {
        if (returned.id != matching || returned.clubId != club.id) return null
        val index = books.indexOfFirst { it.id == matching }
        if (index < 0) return null
        val before = books[index].state == "available"
        val after = returned.state == "available"
        val policy = if (before == after) clubBookPolicy else clubBookPolicy?.let { policy ->
            policy.copy(availableClubBooks = policy.availableClubBooks?.let { (it + if (after) 1 else -1).coerceAtLeast(0) })
        }
        return copy(books = books.toMutableList().also { it[index] = returned }, clubBookPolicy = policy)
    }

    fun insertingClubBook(returned: APIClubBook): ClubSnapshot? {
        if (returned.clubId != club.id || books.any { it.id == returned.id }) return null
        val policy = clubBookPolicy?.let { policy ->
            if (returned.state != "available" || policy.availableClubBooks == null) policy else {
                val next = policy.availableClubBooks + 1
                policy.copy(availableClubBooks = policy.maxAvailableClubBooks?.let { next.coerceAtMost(it) } ?: next)
            }
        }
        return copy(books = listOf(returned) + books, clubBookPolicy = policy)
    }

    fun removingClubBook(id: String): ClubSnapshot = copy(books = books.filterNot { it.id == id })

    private val latestOpenReadingByMember: Map<String, APIClubReading>
        get() = readings.filter { it.outcome == null && it.isLifecycleActive }
            .groupBy(APIClubReading::clubMembershipId)
            .mapValues { (_, rows) -> rows.maxBy { it.startedAt.orEmpty() } }

    val viewerReading: APIClubReading? get() = club.viewerMembership?.id?.let { latestOpenReadingByMember[it] }

    val summary: ClubSummary
        get() {
            val reading = viewerReading
            val book = reading?.let { row -> books.firstOrNull { it.id == row.clubBookId } }
            val readerCount = book?.let { row -> latestOpenReadingByMember.values.count { it.clubBookId == row.id }.coerceAtLeast(1) } ?: 1
            val viewerBooks = readings.filter {
                it.clubMembershipId == club.viewerMembership?.id && it.lifecycle != "pending" && it.outcome != "withdrawn"
            }.mapTo(mutableSetOf(), APIClubReading::clubBookId)
            return ClubSummary(
                apiClub = club, memberCount = activeMemberCount,
                reading = book?.let { ClubReading(BookSummary(it.book), it.book.pageCount.toLong(), reading?.trackedPages ?: 0L, readerCount) },
                bookCount = books.size,
                bookConnections = books.map { ClubBookConnection(it.book.id, it.book.externalId, it.id in viewerBooks) },
            )
        }

    private fun matches(a: APIClubReading, b: APIClubReading): Boolean =
        a.id == b.id && a.clubBookId == b.clubBookId && a.clubMembershipId == b.clubMembershipId
}
