package com.bookclub.app.feature.home

import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.core.product.clubs.ClubReading
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.core.product.clubs.ClubSummary

internal data class HomeClubProjection(
    val club: Club,
    val summary: ClubSummary?,
    val snapshot: ClubSnapshot?,
    val viewerReading: ClubReading?,
    val viewerBook: ClubBook?,
    val viewerPage: Int,
    val readerCount: Int,
)

internal fun homeClubProjections(
    clubs: List<Club>,
    summaries: Map<String, ClubSummary>,
    snapshots: Map<String, ClubSnapshot>,
): List<HomeClubProjection> = clubs.map { club ->
    val summary = summaries[club.id]
    val snapshot = snapshots[club.id]
    val latestByMember = snapshot?.readings.orEmpty()
        .filter(ClubReading::isOpen)
        .groupBy(ClubReading::clubMembershipId)
        .mapValues { (_, rows) -> rows.maxByOrNull { it.startedAt.orEmpty() }!! }
    val snapshotViewerReading = club.viewerMembership?.id?.let(latestByMember::get)
    val viewerReading = snapshotViewerReading ?: summary?.viewerReading?.let { reading ->
        ClubReading(
            id = "summary:${club.id}:${reading.clubBookId}",
            clubMembershipId = club.viewerMembership?.id.orEmpty(),
            clubBookId = reading.clubBookId,
            trackedPages = reading.trackedPages,
            lifecycle = "active",
        )
    }
    val viewerBook = snapshotViewerReading?.let { reading ->
        snapshot?.books?.firstOrNull { it.id == reading.clubBookId }
    } ?: summary?.viewerReading?.let { reading ->
        ClubBook(
            id = reading.clubBookId,
            clubId = club.id,
            state = "available",
            book = reading.book,
        )
    }
    HomeClubProjection(
        club = club,
        summary = summary,
        snapshot = snapshot,
        viewerReading = viewerReading,
        viewerBook = viewerBook,
        viewerPage = viewerReading?.trackedPages ?: 0,
        readerCount = summary?.viewerReading?.readerCount?.coerceAtLeast(1)
            ?: viewerBook?.let { book -> latestByMember.values.count { it.clubBookId == book.id }.coerceAtLeast(1) }
            ?: 1,
    )
}

/** Keep the Club that is behind first, then preserve the loaded Club order. */
internal fun homeClubProjectionOrder(
    projections: List<HomeClubProjection>,
): List<HomeClubProjection> {
    val focus = projections.firstOrNull { projection ->
        projection.viewerReading != null &&
            projection.viewerBook?.let { book -> projection.viewerPage < book.book.pageCount } == true
    } ?: projections.firstOrNull()
    return focus?.let { selected -> listOf(selected) + projections.filter { it.club.id != selected.club.id } }
        .orEmpty()
}
