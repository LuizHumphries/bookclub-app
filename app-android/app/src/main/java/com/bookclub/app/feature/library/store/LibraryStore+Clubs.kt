package com.bookclub.app.feature.library.store

import com.bookclub.app.feature.clubs.detail.models.ClubLateJoinPolicy
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.models.ClubJoinFeedback
import com.bookclub.app.feature.clubs.models.ClubServiceError
import com.bookclub.app.feature.clubs.models.ClubSummary
import com.bookclub.app.feature.clubs.services.allowSnapshot
import com.bookclub.app.feature.clubs.services.applyUpdatedClub
import com.bookclub.app.feature.clubs.services.createClub as createClubWithService
import com.bookclub.app.feature.clubs.services.acceptInvitation
import com.bookclub.app.feature.clubs.services.forgetSnapshot
import com.bookclub.app.feature.clubs.services.contract.ClubReadingMode
import java.util.UUID

/** Creates a Club and publishes the accepted response to the shared Library projection. */
suspend fun LibraryStore.createClub(
    name: String,
    description: String?,
    avatarPreset: String? = null,
    readingMode: ClubReadingMode = ClubReadingMode.FreeChoice,
    sharedReadingDurationDays: Int? = null,
    lateJoinPolicy: ClubLateJoinPolicy? = null,
    allowsReadingImport: Boolean? = null,
): ClubSummary? {
    val service = clubService ?: return null
    val club = service.createClubWithService(
        name = name,
        description = description,
        avatarPreset = avatarPreset,
        readingMode = readingMode,
        sharedReadingDurationDays = sharedReadingDurationDays,
        lateJoinPolicy = lateJoinPolicy,
        allowsReadingImport = allowsReadingImport,
    )
    val summary = ClubSummary(apiClub = club, memberCount = 1, reading = null)
    updateState { current ->
        current.copy(clubs = listOf(summary) + current.clubs.filterNot { it.id == summary.id })
    }
    return summary
}

/** Returns an accepted invitation without publishing until its intent fence has accepted it. */
suspend fun LibraryStore.acceptClubInvitation(
    token: String,
    clientMutationID: String? = null,
): APIClub {
    val service = clubService ?: throw ClubServiceError.unavailable
    return service.acceptInvitation(token, clientMutationID)
}

/** Installs the accepted Club before any eventually consistent list refresh. */
fun LibraryStore.upsertAcceptedClub(club: APIClub) {
    clubRemovalTombstones.remove(club.id)
    clubService?.allowSnapshot(club.id)
    val existing = clubs.firstOrNull { it.id == club.id }
    val summary = ClubSummary(
        apiClub = club,
        memberCount = existing?.memberCount ?: 1,
        reading = existing?.reading,
        bookCount = existing?.bookCount ?: 0,
        bookConnections = existing?.bookConnections.orEmpty(),
    )
    acceptedClubOverlays[club.id] = LibraryStore.AcceptedClubOverlay(
        summary = summary,
        minimumReconcileGeneration = reloadGeneration + 1L,
    )
    acceptedClubOverlayOrder.remove(club.id)
    acceptedClubOverlayOrder.add(0, club.id)
    updateState { current ->
        current.copy(
            clubs = listOf(summary) + current.clubs.filterNot { it.id == club.id },
            clubJoinFeedback = ClubJoinFeedback(club.id, UUID.randomUUID()),
        )
    }
}

fun LibraryStore.updateClubMemberCount(id: String, count: Int) {
    updateState { current ->
        if (current.clubs.none { it.id == id }) current
        else current.copy(clubs = current.clubs.map { if (it.id == id) it.withMemberCount(count) else it })
    }
}

fun LibraryStore.consumeClubJoinFeedback(feedback: ClubJoinFeedback) {
    updateState { current ->
        if (current.clubJoinFeedback == feedback) current.copy(clubJoinFeedback = null) else current
    }
}

/** Keeps list-only fields while installing an authoritative lifecycle response. */
fun LibraryStore.updateClubProjection(club: APIClub) {
    clubService?.applyUpdatedClub(club)
    val existing = clubs.firstOrNull { it.id == club.id } ?: return
    val summary = ClubSummary(
        apiClub = club,
        memberCount = existing.memberCount,
        reading = existing.reading,
        bookCount = existing.bookCount,
        bookConnections = existing.bookConnections,
    )
    val visible = clubs.map { if (it.id == club.id) summary else it }
    authoritativeClubOverlays[club.id] = LibraryStore.AuthoritativeClubOverlay(
        club = club,
        summary = summary,
        minimumReconcileGeneration = reloadGeneration + 1L,
    )
    authoritativeClubOverlayOrder.remove(club.id)
    authoritativeClubOverlayOrder.add(0, club.id)
    updateState { it.copy(clubs = visible) }
}

fun LibraryStore.applyUpdatedClub(club: APIClub) = updateClubProjection(club)

fun LibraryStore.removeClub(id: String) {
    val removalGeneration = beginReload()
    clubRemovalTombstones[id] = removalGeneration
    acceptedClubOverlays.remove(id)
    acceptedClubOverlayOrder.remove(id)
    authoritativeClubOverlays.remove(id)
    authoritativeClubOverlayOrder.remove(id)
    updateState { current ->
        current.copy(
            clubs = current.clubs.filterNot { it.id == id },
            isLoading = false,
        )
    }
    clubService?.forgetSnapshot(id)
}
