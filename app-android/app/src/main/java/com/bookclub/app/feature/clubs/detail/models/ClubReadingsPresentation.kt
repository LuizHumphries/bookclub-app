package com.bookclub.app.feature.clubs.detail.models

import androidx.compose.runtime.key
import androidx.compose.ui.semantics.role
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.core.product.clubs.ClubBookAudienceOption
import com.bookclub.app.core.product.clubs.ClubMembership
import com.bookclub.app.core.product.clubs.ClubReading
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.feature.clubs.models.ClubCapabilities
import com.bookclub.app.feature.clubs.detail.models.ClubLeaderboardProjection
import com.bookclub.app.feature.clubs.detail.models.ClubLeaderboardRow

internal fun clubLeaderboardProjection(
    books: List<ClubBook>,
    readings: List<ClubReading>,
    memberships: List<ClubMembership>,
    scope: String?,
): ClubLeaderboardProjection {
    val open = latestOpenReadings(readings).values.toList()
    val pagesByMember = open.filter { scope == null || it.clubBookId == scope }
        .groupBy(ClubReading::clubMembershipId)
        .mapValues { (_, values) -> values.sumOf { it.trackedPages ?: 0 } }
    val hasActiveReaders = pagesByMember.isNotEmpty()
    val rows = when {
        hasActiveReaders -> pagesByMember.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { ClubLeaderboardRow(membershipId = it.key, pages = it.value) }
        books.isEmpty() -> emptyList()
        else -> memberships
            .filter { it.state == "active" }
            .sortedBy(ClubMembership::id)
            .map { ClubLeaderboardRow(membershipId = it.id, pages = 0) }
    }
    return ClubLeaderboardProjection(
        scopes = books,
        rows = rows,
        hasActiveReaders = hasActiveReaders,
    )
}

internal fun clubCapabilities(snapshot: ClubSnapshot): ClubCapabilities {
    val club = snapshot.club
    val viewer = club.viewerMembership
    val roster = viewer?.let { projection -> snapshot.memberships.filter { it.id == projection.id } }
    val coherent = roster?.singleOrNull()?.takeIf {
        it.role == viewer.role && it.state == viewer.state && viewer.role in setOf("owner", "admin", "member")
    }
    val active = coherent?.state == "active"
    val manager = coherent != null && active && coherent.role in setOf("owner", "admin")
    val open = club.state == "open"
    val candidates = if (viewer?.role == "owner" && viewer.state == "active") {
        snapshot.memberships.filter {
            it.id != viewer.id && it.availableActions?.contains("transfer_ownership") == true
        }
    } else emptyList()
    val canManageBooks = manager && open
    return ClubCapabilities(
        canInvite = active && manager && open,
        canManageInvitations = active && manager && open,
        canManageBooks = canManageBooks,
        canAddBook = canManageBooks && snapshot.bookPolicy?.isAtCapacity != true,
        canAddPastRead = canManageBooks,
        canStartReading = active && open,
        canViewSharedReadingDetails = active && club.state != "unknown" && coherent.role == "member",
        canSettings = active && open && "edit_club" in club.availableActions,
        canManageMembers = manager && open,
        canDelete = active && open && "delete_club" in club.availableActions,
        canClose = active && "close_club" in club.availableActions,
        canReopen = active && "reopen_club" in club.availableActions,
        canLeave = club.state != "unknown" && coherent?.state in setOf("active", "blocked") &&
            coherent?.availableActions?.contains("leave_club") == true,
        canTransfer = active && candidates.isNotEmpty(),
    )
}

internal fun latestOpenReadings(readings: List<ClubReading>): Map<String, ClubReading> = readings
    .filter(ClubReading::isOpen)
    .groupBy(ClubReading::clubMembershipId)
    .mapValues { (_, rows) ->
        rows.maxWithOrNull(compareBy<ClubReading>({ it.startedAt.orEmpty() }, { it.id }))!!
    }

internal fun latestViewerReading(snapshot: ClubSnapshot?): ClubReading? {
    snapshot ?: return null
    val viewerId = snapshot.club.viewerMembership?.id ?: return null
    return latestOpenReadings(snapshot.readings)[viewerId]
}

/** ClubVault's contextual default is narrow only when this exact ClubBook is writable. */
internal fun defaultClubVaultNoteAudience(
    options: List<ClubBookAudienceOption>,
    currentClubBookId: String,
): UserBookAnnotationAudience = if (options.any { it.clubBookId == currentClubBookId }) {
    UserBookAnnotationAudience.selectedClubs(listOf(currentClubBookId))
} else {
    UserBookAnnotationAudience.AllClubs
}

internal fun membershipRole(copy: ProductCopy, language: ProductLanguage, role: String): String = copy.text(
    "clubMemberRole",
    language,
    variant = when (role) { "owner" -> 1; "admin" -> 2; else -> 3 },
)

internal fun clubReadingOutcome(copy: ProductCopy, language: ProductLanguage, reading: ClubReading): String = copy.text(
    when (reading.outcome) {
        null -> "clubReading"
        "read", "completed" -> "clubReadingRead"
        "abandoned" -> "clubReadingAbandoned"
        "withdrawn" -> "clubReadingWithdrawn"
        else -> "clubReadingUnavailable"
    },
    language,
)
