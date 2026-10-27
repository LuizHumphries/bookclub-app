package com.bookclub.app.feature.clubs.services.contract

import com.bookclub.app.core.network.*
import com.bookclub.app.core.product.mutationBody
import com.bookclub.app.feature.clubs.models.*
import kotlinx.serialization.json.*

suspend fun ClubContractService.closeClub(clubID: String, clientMutationId: String): APIClub = decode<APIClubSuccessResponse>(OperationId.CLOSE_CLUB, mapOf("clubId" to clubID), jsonBody = mutationBody(clientMutationId)).asAPIClub()
suspend fun ClubContractService.reopenClub(clubID: String, clientMutationId: String): APIClub = decode<APIClubSuccessResponse>(OperationId.REOPEN_CLUB, mapOf("clubId" to clubID), jsonBody = mutationBody(clientMutationId)).asAPIClub()
suspend fun ClubContractService.previewOwnershipTransfer(clubID: String, candidateMembershipID: String): OwnershipTransferPreview = decode(OperationId.PREVIEW_CLUB_OWNERSHIP_TRANSFER,
    mapOf("clubId" to clubID), jsonBody = client.json.encodeToString(ContractOwnershipPreviewRequest.serializer(), ContractOwnershipPreviewRequest(candidateMembershipID)))
suspend fun ClubContractService.transferOwnership(clubID: String, candidateMembershipID: String, mutationID: String): OwnershipTransferResult = decode(OperationId.TRANSFER_CLUB_OWNERSHIP,
    mapOf("clubId" to clubID), jsonBody = client.json.encodeToString(ContractOwnershipTransferRequest.serializer(), ContractOwnershipTransferRequest(candidateMembershipID, mutationID)))
suspend fun ClubContractService.previewClubOwnershipTransfer(clubID: String, candidateMembershipID: String) = previewOwnershipTransfer(clubID, candidateMembershipID)
suspend fun ClubContractService.transferClubOwnership(clubID: String, candidateMembershipID: String, clientMutationId: String) = transferOwnership(clubID, candidateMembershipID, clientMutationId)
suspend fun ClubContractService.leaveClub(clubID: String, clientMutationId: String) = client.executeEmpty(OperationId.LEAVE_CLUB, mapOf("clubId" to clubID), jsonBody = mutationBody(clientMutationId))
suspend fun ClubContractService.archiveClubBook(clubID: String, clubBookID: String, clientMutationId: String): APIClubBook = decode(OperationId.ARCHIVE_CLUB_BOOK, mapOf("clubId" to clubID, "clubBookId" to clubBookID), jsonBody = mutationBody(clientMutationId))
suspend fun ClubContractService.unarchiveClubBook(clubID: String, clubBookID: String, clientMutationId: String): APIClubBook = decode(OperationId.UNARCHIVE_CLUB_BOOK, mapOf("clubId" to clubID, "clubBookId" to clubBookID), jsonBody = mutationBody(clientMutationId))
suspend fun ClubContractService.deleteClubBook(clubID: String, clubBookID: String, clientMutationId: String) = client.executeEmpty(OperationId.DELETE_CLUB_BOOK, mapOf("clubId" to clubID, "clubBookId" to clubBookID), jsonBody = mutationBody(clientMutationId))
