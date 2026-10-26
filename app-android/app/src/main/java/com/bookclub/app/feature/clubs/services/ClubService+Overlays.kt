package com.bookclub.app.feature.clubs.services

import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.feature.clubs.models.APIClubMembership
import com.bookclub.app.feature.clubs.models.APIClubReading

fun ClubService.clubBookLoadEpoch(clubID: String): Long = clubBookMutationEpochs[clubID] ?: 0L
fun ClubService.clubBookLoadGeneration(clubID: String): Long = clubBookLoadGenerations[clubID] ?: 0L
fun ClubService.beginClubBookCollectionLoad(clubID: String): Long =
    (clubBookLoadGeneration(clubID) + 1L).also { clubBookLoadGenerations[clubID] = it }

fun ClubService.acceptsClubBookLoad(snapshot: ClubSnapshot): Boolean =
    snapshot.clubBookLoadGeneration?.let { it >= clubBookLoadGeneration(snapshot.club.id) } ?: true

fun ClubService.store(snapshot: ClubSnapshot): ClubSnapshot {
    if (!acceptsClubBookLoad(snapshot) || snapshot.club.id in invalidatedSnapshotIDs) return snapshots[snapshot.club.id] ?: snapshot
    reconcilePostMutationCollection(snapshot)
    val reconciled = applyingMemberOverlays(applyingClubBookOverlays(snapshot))
    snapshots[snapshot.club.id] = reconciled
    return reconciled
}

fun ClubService.storeAuthoritative(snapshot: ClubSnapshot, reconciledClubBookID: String? = null,
                                   deletedClubBookID: String? = null): ClubSnapshot {
    if (!acceptsClubBookLoad(snapshot) || snapshot.club.id in invalidatedSnapshotIDs) return snapshots[snapshot.club.id] ?: snapshot
    if (reconciledClubBookID != null && snapshot.books.any { it.id == reconciledClubBookID }) {
        val key = bookKey(snapshot.club.id, reconciledClubBookID)
        clubBookOverlays.remove(key); clubBookOverlayEpochs.remove(key)
    }
    if (deletedClubBookID != null && snapshot.books.none { it.id == deletedClubBookID }) {
        val key = bookKey(snapshot.club.id, deletedClubBookID)
        clubBookTombstones.remove(key); clubBookTombstoneEpochs.remove(key)
        clubBookOverlays.remove(key); clubBookOverlayEpochs.remove(key)
    }
    return store(snapshot)
}

fun ClubService.adoptReturnedClubBook(returned: APIClubBook, clubID: String): ClubSnapshot? {
    if (returned.clubId != clubID) return null
    val next = snapshots[clubID]?.replacingClubBook(returned, returned.id) ?: return null
    val key = bookKey(clubID, returned.id)
    clubBookTombstones.remove(key); clubBookTombstoneEpochs.remove(key)
    clubBookOverlays[key] = returned
    clubBookOverlayEpochs[key] = advanceClubBookMutationEpoch(clubID)
    snapshots[clubID] = next
    return next
}

fun ClubService.adoptCreatedClubBook(returned: APIClubBook, clubID: String): ClubSnapshot? {
    if (returned.clubId != clubID) return null
    val next = snapshots[clubID]?.insertingClubBook(returned) ?: return null
    val key = bookKey(clubID, returned.id)
    clubBookOverlays[key] = returned; clubBookOverlayEpochs[key] = advanceClubBookMutationEpoch(clubID)
    clubBookTombstones.remove(key); clubBookTombstoneEpochs.remove(key)
    snapshots[clubID] = next
    return next
}

fun ClubService.adoptReturnedClubReading(returned: APIClubReading, matching: APIClubReading, clubID: String): ClubSnapshot? {
    val next = snapshots[clubID]?.installingClubReading(returned, matching) ?: return null
    snapshots[clubID] = next
    return next
}

fun ClubService.adoptDeletedClubBook(clubID: String, clubBookID: String): ClubSnapshot? {
    val current = snapshots[clubID] ?: return null
    val key = bookKey(clubID, clubBookID)
    clubBookTombstones.add(key); clubBookTombstoneEpochs[key] = advanceClubBookMutationEpoch(clubID)
    clubBookOverlays.remove(key); clubBookOverlayEpochs.remove(key)
    return current.removingClubBook(clubBookID).also { snapshots[clubID] = it }
}

internal fun ClubService.bookKey(clubID: String, clubBookID: String): String = "$clubID:$clubBookID"
internal fun ClubService.advanceClubBookMutationEpoch(clubID: String): Long =
    (clubBookLoadEpoch(clubID) + 1L).also { clubBookMutationEpochs[clubID] = it }

internal fun ClubService.reconcilePostMutationCollection(snapshot: ClubSnapshot) {
    val epoch = snapshot.clubBookLoadEpoch ?: return
    val prefix = "${snapshot.club.id}:"
    clubBookOverlayEpochs.entries.filter { (key, value) ->
        key.startsWith(prefix) && value <= epoch && snapshot.books.any { it.id == key.removePrefix(prefix) }
    }.map { it.key }.forEach { clubBookOverlays.remove(it); clubBookOverlayEpochs.remove(it) }
    clubBookTombstoneEpochs.entries.filter { (key, value) ->
        key.startsWith(prefix) && value <= epoch && snapshot.books.none { it.id == key.removePrefix(prefix) }
    }.map { it.key }.forEach { clubBookTombstones.remove(it); clubBookTombstoneEpochs.remove(it) }
}

internal fun ClubService.applyingClubBookOverlays(snapshot: ClubSnapshot): ClubSnapshot = snapshot.copy(
    books = snapshot.books.filterNot { bookKey(snapshot.club.id, it.id) in clubBookTombstones }
        .map { clubBookOverlays[bookKey(snapshot.club.id, it.id)] ?: it },
)

fun ClubService.applyUpdatedClub(club: APIClub) {
    val current = snapshots[club.id]
    store(ClubSnapshot(club, current?.memberships.orEmpty(), current?.membershipPolicy,
        current?.clubBookPolicy, current?.clubBookLoadEpoch, current?.clubBookLoadGeneration,
        current?.books.orEmpty(), current?.readings.orEmpty()))
}

fun ClubService.applyMemberChange(clubID: String, membershipID: String, updated: APIClubMembership?): ClubSnapshot? {
    val current = snapshots[clubID] ?: return null
    if (updated != null && current.memberships.none { it.id == updated.id }) return current
    memberOverlays[bookKey(clubID, membershipID)] = updated
    return applyingMemberOverlays(current).also { snapshots[clubID] = it }
}

internal fun ClubService.applyingMemberOverlays(snapshot: ClubSnapshot): ClubSnapshot {
    val prefix = "${snapshot.club.id}:"
    val members = snapshot.memberships.toMutableList()
    var policy = snapshot.membershipPolicy
    memberOverlays.toMap().filterKeys { it.startsWith(prefix) }.forEach { (key, overlay) ->
        val index = members.indexOfFirst { it.id == key.removePrefix(prefix) }
        when {
            index < 0 -> memberOverlays.remove(key)
            overlay == null -> {
                members.removeAt(index)
                policy = policy?.let { it.copy(totalMemberships = it.totalMemberships?.minus(1)?.coerceAtLeast(0)) }
            }
            members[index].role == overlay.role && members[index].state == overlay.state -> memberOverlays.remove(key)
            else -> members[index] = overlay
        }
    }
    return snapshot.copy(memberships = members, membershipPolicy = policy)
}
