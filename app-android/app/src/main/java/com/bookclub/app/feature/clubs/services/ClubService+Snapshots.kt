package com.bookclub.app.feature.clubs.services

import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.detail.models.ClubSummaryFetch
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.contract.decode
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.feature.clubs.models.ClubBookConnection
import com.bookclub.app.feature.clubs.models.ClubMembershipsResult
import com.bookclub.app.feature.clubs.models.ClubReading
import com.bookclub.app.feature.clubs.models.ClubSummary
import com.bookclub.app.feature.library.models.BookSummary
import com.bookclub.app.feature.userbook.models.APIBook
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

suspend fun ClubService.fetchClubSummaries(): ClubSummaryFetch {
    val values = contractService.decode<List<APIClubListItemResponse>>(OperationId.LIST_CLUBS).map { it.asSummary() }
    return ClubSummaryFetch(values, emptyMap())
}

suspend fun ClubService.listClubSummaries(): List<ClubSummary> = fetchClubSummaries().summaries
suspend fun ClubService.listClubs(): List<APIClub> = contractService.decode<List<APIClubSuccessResponse>>(OperationId.LIST_CLUBS).map { it.asAPIClub() }
fun ClubService.snapshot(clubID: String): ClubSnapshot? = snapshots[clubID]

fun ClubService.loadedSnapshotIDs(book: APIBook): List<String> = snapshots.filter { (id, snapshot) ->
    id !in invalidatedSnapshotIDs && snapshot.books.any {
        it.book.id == book.id || (it.book.source == book.source && !it.book.externalId.isNullOrEmpty() && it.book.externalId == book.externalId)
    }
}.keys.sorted()

suspend fun ClubService.fetchSnapshot(clubID: String, force: Boolean = false): ClubSnapshot {
    if (force) { snapshotTasks.remove(clubID)?.cancel(); snapshotTaskGenerations.remove(clubID) }
    else snapshotTasks[clubID]?.let { return it.await() }
    val taskGeneration = ++nextSnapshotTaskGeneration
    val loadGeneration = beginClubBookCollectionLoad(clubID)
    val task = scope.async { fetchSnapshotUncoalesced(clubID, loadGeneration) }
    snapshotTasks[clubID] = task
    snapshotTaskGenerations[clubID] = taskGeneration
    try { return task.await() } finally {
        if (snapshotTaskGenerations[clubID] == taskGeneration) {
            snapshotTasks.remove(clubID); snapshotTaskGenerations.remove(clubID)
        }
    }
}

internal suspend fun ClubService.fetchSnapshotUncoalesced(clubID: String, requestedLoadGeneration: Long): ClubSnapshot = coroutineScope {
    val generation = sessionGeneration
    val epoch = clubBookMutationEpochs[clubID] ?: 0L
    val club = async { club(clubID) }
    val members = async { memberships(clubID) }
    val books = async { clubBooksResult(clubID, requestedLoadGeneration) }
    val readings = async { readings(clubID) }
    val membershipResult = members.await()
    val bookResult = books.await()
    val value = ClubSnapshot(club.await(), membershipResult.memberships,
        membershipResult.policy, bookResult.policy, epoch, requestedLoadGeneration,
        bookResult.clubBooks, readings.await())
    if (sessionGeneration != generation || clubID in invalidatedSnapshotIDs) throw CancellationException("Club projection invalidated")
    value
}

suspend fun ClubService.refreshSnapshot(clubID: String, force: Boolean = false): ClubSnapshot = store(fetchSnapshot(clubID, force))
suspend fun ClubService.club(id: String): APIClub = contractService.decode<APIClubSuccessResponse>(OperationId.GET_CLUB, pathParameters = mapOf("clubId" to id)).asAPIClub()
suspend fun ClubService.memberships(clubID: String): ClubMembershipsResult = contractService.decode<APIClubMembershipsResponse>(OperationId.LIST_CLUB_MEMBERSHIPS,
    pathParameters = mapOf("clubId" to clubID)).let { ClubMembershipsResult(it.memberships, it.policy) }

fun ClubService.storeSnapshots(values: Map<String, ClubSnapshot>) { values.values.forEach { store(it) } }
fun ClubService.forgetSnapshot(clubID: String) {
    invalidatedSnapshotIDs.add(clubID); snapshots.remove(clubID)
    snapshotTasks.remove(clubID)?.cancel(); snapshotTaskGenerations.remove(clubID)
}
fun ClubService.allowSnapshot(clubID: String) { invalidatedSnapshotIDs.remove(clubID) }
