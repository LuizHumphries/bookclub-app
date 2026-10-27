package com.bookclub.app.feature.clubs.books.management.models

import com.bookclub.app.core.product.ClubBookMutation
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.feature.clubs.services.contract.*

suspend fun ClubService.createPastReadClubBook(clubID: String, source: String, externalID: String,
    memberCompletion: String = "all_read", notReadMembershipIds: List<String> = emptyList(), readOn: PartialDate? = null,
    rereadMembershipIds: List<String> = emptyList(), mutationID: String): APIClubBook {
    val payloadKey = listOf(memberCompletion, notReadMembershipIds.joinToString(","), readOn?.let { "${it.wireValue}/${it.precision.wireValue}" }.orEmpty(), rereadMembershipIds.joinToString(",")).joinToString("|")
    return command("createPastReadClubBook:$clubID:$externalID:$payloadKey") {
        contractService.createPastReadClubBook(clubID, source, externalID, memberCompletion, notReadMembershipIds, readOn, rereadMembershipIds, mutationID)
    }
}
suspend fun ClubService.listPastReadReviews(clubID: String): List<APIPastReadReview> = contractService.listPastReadReviews(clubID)
suspend fun ClubService.resolvePastReadReview(clubID: String, clubBookID: String, outcome: String, mutationID: String): APIPastReadReview =
    command("resolvePastReadReview:$clubID:$clubBookID:$outcome") { contractService.resolvePastReadReview(clubID, clubBookID, outcome, mutationID) }
suspend fun ClubService.finishClubBook(clubID: String, clubBookID: String, mutationID: String): APIClubBook =
    command("finishClubBook:$clubID:$clubBookID") { contractService.finishClubBook(clubID, clubBookID, mutationID) }
suspend fun ClubService.extendClubBookGrace(clubID: String, clubBookID: String, mutationID: String): APIClubBook =
    command("extendClubBookGrace:$clubID:$clubBookID") { contractService.extendClubBookGrace(clubID, clubBookID, mutationID) }
suspend fun ClubService.archiveClubBook(clubID: String, clubBookID: String, mutationID: String): APIClubBook =
    command("archiveClubBook:$clubID:$clubBookID") { contractService.archiveClubBook(clubID, clubBookID, mutationID) }
suspend fun ClubService.unarchiveClubBook(clubID: String, clubBookID: String, mutationID: String): APIClubBook =
    command("unarchiveClubBook:$clubID:$clubBookID") { contractService.unarchiveClubBook(clubID, clubBookID, mutationID) }
suspend fun ClubService.deleteClubBook(clubID: String, clubBookID: String, mutationID: String) =
    command("deleteClubBook:$clubID:$clubBookID") { contractService.deleteClubBook(clubID, clubBookID, mutationID) }
