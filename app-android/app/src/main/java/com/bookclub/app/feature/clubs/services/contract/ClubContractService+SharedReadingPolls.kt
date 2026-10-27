package com.bookclub.app.feature.clubs.services.contract

import com.bookclub.app.core.network.*
import com.bookclub.app.core.product.mutationBody

suspend fun ClubContractService.listSharedReadingPolls(clubID: String): List<APISharedReadingPoll> {
    var page = 1; val polls = mutableListOf<APISharedReadingPoll>()
    while (true) {
        val response = decode<APISharedReadingPollsPage>(OperationId.LIST_SHARED_READING_POLLS, mapOf("clubId" to clubID), listOf("page" to page.toString(), "limit" to "100"))
        polls += response.polls; if (!response.hasNextPage) return polls; page++
    }
}
suspend fun ClubContractService.getSharedReadingPoll(clubID: String, pollID: String): APISharedReadingPoll = decode(OperationId.GET_SHARED_READING_POLL, mapOf("clubId" to clubID, "pollId" to pollID))
suspend fun ClubContractService.createSharedReadingPoll(clubID: String, clubBookIDs: List<String>, clientMutationID: String): APISharedReadingPoll {
    require(clubBookIDs.size in 2..4 && clubBookIDs.distinct().size == clubBookIDs.size)
    return decode(OperationId.CREATE_SHARED_READING_POLL, mapOf("clubId" to clubID), jsonBody = client.json.encodeToString(SharedReadingPollCreateRequest.serializer(), SharedReadingPollCreateRequest(clubBookIDs, clientMutationID)))
}
suspend fun ClubContractService.castSharedReadingPollVote(clubID: String, pollID: String, clubBookID: String, clientMutationID: String): APISharedReadingPoll =
    decode(OperationId.CAST_SHARED_READING_POLL_VOTE, mapOf("clubId" to clubID, "pollId" to pollID), jsonBody = client.json.encodeToString(SharedReadingPollVoteRequest.serializer(), SharedReadingPollVoteRequest(clubBookID, clientMutationID)))
suspend fun ClubContractService.cancelSharedReadingPoll(clubID: String, pollID: String, clientMutationID: String) = client.executeEmpty(OperationId.CANCEL_SHARED_READING_POLL, mapOf("clubId" to clubID, "pollId" to pollID), jsonBody = mutationBody(clientMutationID))
