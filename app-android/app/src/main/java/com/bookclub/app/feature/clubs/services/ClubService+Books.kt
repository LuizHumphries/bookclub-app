package com.bookclub.app.feature.clubs.services

import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.contract.*
import java.util.UUID
import kotlinx.serialization.encodeToString
import com.bookclub.app.feature.clubs.detail.models.ClubBookMutationRequest
import com.bookclub.app.feature.userbook.models.UserBookAnnotationKind

suspend fun ClubService.clubBooksResult(clubID: String, loadGeneration: Long? = null): ClubBooksResult {
    if (loadGeneration == null) beginClubBookCollectionLoad(clubID)
    var page = 1; val collected = mutableListOf<APIClubBook>(); var policy: ClubBookPolicy? = null
    while (true) {
        val response = contractService.decode<APIClubBooksPage>(com.bookclub.app.core.network.OperationId.LIST_CLUB_BOOKS,
            pathParameters = mapOf("clubId" to clubID), queryParameters = listOf("page" to page.toString(), "limit" to "100"))
        collected += response.clubBooks
        response.policy?.let { policy = it }
        if (!response.hasNextPage) break
        page++
    }
    return ClubBooksResult(collected, policy)
}
suspend fun ClubService.books(clubID: String): List<APIClubBook> = clubBooksResult(clubID).clubBooks
suspend fun ClubService.listClubBooks(clubID: String): List<APIClubBook> = books(clubID)
suspend fun ClubService.createClubBook(clubID: String, source: String, externalID: String): APIClubBook =
    command("createClubBook:$clubID:$externalID") { contractService.decode(com.bookclub.app.core.network.OperationId.CREATE_CLUB_BOOK, mapOf("clubId" to clubID), jsonBody = client.json.encodeToString(ClubBookMutationRequest(source, externalID, UUID.randomUUID().toString()))) }
suspend fun ClubService.readings(clubID: String): List<APIClubReading> = contractService.decode<APIClubReadingsResponse>(com.bookclub.app.core.network.OperationId.LIST_CLUB_READINGS, pathParameters = mapOf("clubId" to clubID)).readings
suspend fun ClubService.createClubReading(clubID: String, clubBookID: String, selection: ClubReadingSelection, readingRecordID: String? = null): APIClubReading =
    command("createClubReading:$clubID:$clubBookID") { contractService.decode(com.bookclub.app.core.network.OperationId.CREATE_CLUB_READING, mapOf("clubId" to clubID), jsonBody = kotlinx.serialization.json.buildJsonObject {
        put("selection", kotlinx.serialization.json.JsonPrimitive(selection.rawValue)); put("clubBookId", kotlinx.serialization.json.JsonPrimitive(clubBookID)); readingRecordID?.let { put("readingRecordId", kotlinx.serialization.json.JsonPrimitive(it)) }; put("clientMutationId", kotlinx.serialization.json.JsonPrimitive(UUID.randomUUID().toString()))
    }.toString()) }
suspend fun ClubService.withdrawReading(clubID: String, readingID: String, mutationID: String): APIClubReading =
    command("withdrawClubReading:$clubID:$readingID") {
        val snapshot = snapshots[clubID]
        val expected = snapshot?.readings?.firstOrNull { it.id == readingID }
        if (snapshot?.club?.id != clubID || expected == null || snapshot.viewerActiveReading(expected.clubBookId)?.id != readingID) throw ClubServiceError.withdrawalTargetUnavailable
        val returned = contractService.withdrawClubReading(clubID, readingID, mutationID)
        if (returned.id != expected.id || returned.clubMembershipId != expected.clubMembershipId || returned.clubBookId != expected.clubBookId) throw ClubServiceError.withdrawalResponseMismatch
        returned
    }
suspend fun ClubService.listClubBookAnnotations(clubID: String, clubBookID: String, pageLimit: Int = 1_000): List<APIClubBookAnnotation> {
    require(pageLimit > 0)
    val maximumPages = minOf(pageLimit, 1_000); var page = 1; val collected = mutableListOf<APIClubBookAnnotation>()
    while (page <= maximumPages) {
        val response = contractService.decode<APIClubBookAnnotationsPage>(com.bookclub.app.core.network.OperationId.LIST_CLUB_BOOK_ANNOTATIONS,
            pathParameters = mapOf("clubId" to clubID, "clubBookId" to clubBookID), queryParameters = listOf("page" to page.toString(), "limit" to "100"))
        if (response.page != page) throw ClubServiceError.malformedAnnotationsPage(page, response.page)
        val identities = response.items.map { it.annotationId }
        if (identities.any { it.isEmpty() } || identities.toSet().size != identities.size || collected.any { it.annotationId in identities }) throw com.bookclub.app.core.product.ProductPaginationException("Non-progressing annotation page")
        collected += response.items
        if (!response.hasNextPage) break
        if (response.items.isEmpty()) throw ClubServiceError.nonProgressingAnnotationsPage
        if (page == maximumPages) throw ClubServiceError.annotationPaginationLimitExceeded
        page++
    }
    return collected
}
suspend fun ClubService.shared(clubID: String, clubBookID: String): List<APIClubBookShared> {
    val shared = contractService.decode<List<APIClubBookShared>>(com.bookclub.app.core.network.OperationId.LIST_CLUB_BOOK_SHARED,
        pathParameters = mapOf("clubId" to clubID, "clubBookId" to clubBookID))
    val annotations = listClubBookAnnotations(clubID, clubBookID)
    val sharedMemberships = shared.map { it.membershipId }.toSet()
    val byMembership = annotations.groupBy { it.membershipId }
    val merged = shared.map { member ->
        val rows = byMembership[member.membershipId].orEmpty()
        val profile = rows.firstOrNull { it.profileRestricted }?.user ?: rows.firstOrNull()?.user
        APIClubBookShared(member.membershipId, profile ?: member.user, member.rating,
            rows.filterNot { it.notesRestricted }.mapNotNull { it.text }, member.trackedPages,
            member.notesRestricted || rows.any { it.notesRestricted }, rows)
    }.toMutableList()
    val unknownOrder = annotations.filter { it.membershipId !in sharedMemberships }.map { it.membershipId }.distinct()
    unknownOrder.forEach { id ->
        val rows = byMembership[id].orEmpty(); val first = rows.firstOrNull() ?: return@forEach
        merged += APIClubBookShared(id, rows.firstOrNull { it.profileRestricted }?.user ?: first.user, null,
            rows.filterNot { it.notesRestricted }.mapNotNull { it.text }, null, rows.any { it.notesRestricted }, rows)
    }
    return merged
}
