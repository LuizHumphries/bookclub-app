package com.bookclub.app.core.product.clubs

import com.bookclub.app.core.product.badges.*
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.streak.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

internal class ClubSnapshotRepository(
    private val clubs: ClubsApi,
    private val books: ClubBooksApi,
    private val readings: ClubReadingsApi,
    private val images: ClubImageHydrator,
) : ClubSnapshotApi {
    override suspend fun getClubSnapshot(id: String): ClubSnapshot = coroutineScope {
        val club = async { clubs.getClub(id) }
        val memberships = async { clubs.listClubMemberships(id) }
        val books = async { books.listClubBooks(id) }
        val readings = async { readings.listClubReadings(id) }
        val membershipResult = memberships.await()
        val bookResult = books.await()
        ClubSnapshot(
            club = club.await(),
            memberships = membershipResult.memberships,
            membershipPolicy = membershipResult.policy,
            books = bookResult.clubBooks,
            bookPolicy = bookResult.policy,
            readings = readings.await(),
        )
    }

    /**
     * Mirrors the iOS club-list fan-out: the list response remains useful even when one
     * of its supporting member/book/reading requests fails. Detail refreshes stay strict
     * through [getClubSnapshot].
     */
    override suspend fun getClubSummarySnapshot(club: Club): ClubSnapshot = coroutineScope {
        val hydratedClub = images.hydrateClubImage(club)
        val memberships = async { runCatching { clubs.listClubMemberships(club.id) } }
        val books = async { runCatching { books.listClubBooks(club.id) } }
        val readings = async { runCatching { readings.listClubReadings(club.id) } }
        val membershipResult = memberships.await().getOrNull()
        val bookResult = books.await().getOrNull()
        ClubSnapshot(
            club = hydratedClub,
            memberships = membershipResult?.memberships.orEmpty(),
            membershipPolicy = membershipResult?.policy,
            books = bookResult?.clubBooks.orEmpty(),
            bookPolicy = bookResult?.policy,
            readings = readings.await().getOrDefault(emptyList()),
        )
    }
}
