package com.bookclub.app.feature.library.store

import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.models.ClubSummary
import com.bookclub.app.feature.clubs.services.storeSnapshots

/** Reserves a generation before any Library or Club refresh suspends. */
internal fun LibraryStore.beginReload(): Long {
    reloadGeneration += 1L
    return reloadGeneration
}

/** Reserves one token for a reconciliation's affected Clubs. */
internal fun LibraryStore.beginClubDataRefresh(forClubIDs: List<String>): Long? {
    if (forClubIDs.isEmpty()) return null
    nextClubDataRefreshGeneration += 1L
    val generation = nextClubDataRefreshGeneration
    forClubIDs.forEach { clubDataRefreshGenerations[it] = generation }
    return generation
}

/** Publishes only the latest result for each Club touched by a personal mutation. */
internal fun LibraryStore.publishClubDataRefresh(
    clubIDs: Set<String>,
    failedClubIDs: Set<String>,
    generation: Long?,
) {
    val publishedIDs = clubIDs.filterTo(mutableSetOf()) { clubID ->
        generation == null || clubDataRefreshGenerations[clubID] == generation
    }
    if (generation == null || clubIDs.isEmpty() || publishedIDs.isNotEmpty()) {
        updateState { current ->
            current.copy(
                clubDataRefreshClubIDs = publishedIDs,
                clubDataRefreshFailures = publishedIDs.intersect(failedClubIDs),
                clubDataRefreshRevisions = current.clubDataRefreshRevisions +
                    publishedIDs.associateWith { id -> (current.clubDataRefreshRevisions[id] ?: 0L) + 1L },
                clubDataRefreshFailureStates = current.clubDataRefreshFailureStates +
                    publishedIDs.associateWith { id -> id in failedClubIDs },
            )
        }
    }
    updateState { it.copy(clubDataRevision = it.clubDataRevision + 1L) }
}

/** Publishes a successful list response while preserving accepted mutations and removals. */
internal fun LibraryStore.applyClubSnapshot(
    fetched: List<ClubSummary>,
    snapshots: Map<String, ClubSnapshot> = emptyMap(),
    generation: Long,
) {
    if (generation != reloadGeneration) return
    val unique = fetched.distinctBy(ClubSummary::id)
    val fetchedIDs = unique.mapTo(mutableSetOf(), ClubSummary::id)

    val removed = clubRemovalTombstones.filter { (id, removalGeneration) ->
        generation > removalGeneration && id !in fetchedIDs
    }.keys
    removed.forEach(clubRemovalTombstones::remove)
    val visible = unique.filterNot { it.id in clubRemovalTombstones }.toMutableList()

    val retainedAcceptances = mutableListOf<ClubSummary>()
    acceptedClubOverlayOrder.toList().forEach { id ->
        val overlay = acceptedClubOverlays[id] ?: return@forEach
        val index = visible.indexOfFirst { it.id == id }
        if (index >= 0 && generation >= overlay.minimumReconcileGeneration) {
            acceptedClubOverlays.remove(id)
            acceptedClubOverlayOrder.remove(id)
        } else if (index >= 0) {
            visible[index] = overlay.summary
        } else {
            retainedAcceptances += overlay.summary
        }
    }

    val retainedAuthoritative = mutableListOf<ClubSummary>()
    val authoritativeStillNeeded = mutableSetOf<String>()
    authoritativeClubOverlayOrder.toList().forEach { id ->
        val overlay = authoritativeClubOverlays[id] ?: return@forEach
        val converged = generation >= overlay.minimumReconcileGeneration &&
            snapshots[id]?.club?.matchesOverlay(overlay.club) == true
        if (converged) {
            authoritativeClubOverlays.remove(id)
            authoritativeClubOverlayOrder.remove(id)
        } else {
            authoritativeStillNeeded += id
            val index = visible.indexOfFirst { it.id == id }
            if (index >= 0) visible[index] = overlay.summary else retainedAuthoritative += overlay.summary
        }
    }

    updateState { it.copy(clubs = retainedAuthoritative + retainedAcceptances + visible) }
    clubService?.storeSnapshots(snapshots.filterKeys { it !in authoritativeStillNeeded })
}

private fun APIClub.matchesOverlay(other: APIClub): Boolean =
    state == other.state && availableActions.toSet() == other.availableActions.toSet() && closedAt == other.closedAt
