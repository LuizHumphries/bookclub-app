package com.bookclub.app.feature.clubs.services

import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.network.OperationId
import kotlinx.serialization.encodeToString
import com.bookclub.app.feature.clubs.detail.models.*
import com.bookclub.app.feature.clubs.detail.models.ClubLateJoinPolicy
import com.bookclub.app.feature.clubs.services.contract.ClubReadingMode
import java.util.UUID
import com.bookclub.app.core.network.executeEmpty
import com.bookclub.app.core.network.NullableUpdate

suspend fun ClubService.createClub(
    name: String, description: String?, avatarPreset: String? = null,
    readingMode: ClubReadingMode = ClubReadingMode.FreeChoice,
    sharedReadingDurationDays: Int? = null, lateJoinPolicy: ClubLateJoinPolicy? = null,
    allowsReadingImport: Boolean? = null,
): APIClub = command("createClub:$name") {
    contractService.decode<APICreateClubResponse>(OperationId.CREATE_CLUB, jsonBody = client.json.encodeToString(ClubMutationRequest(
        name, description, avatarPreset, UUID.randomUUID().toString(), readingMode.rawValue,
        sharedReadingDurationDays, lateJoinPolicy?.rawValue, allowsReadingImport,
    ))).asAPIClub()
}

suspend fun ClubService.closeClub(id: String, mutationID: String): APIClub = command("closeClub:$id") {
    contractService.closeClub(id, mutationID)
}

suspend fun ClubService.reopenClub(id: String, mutationID: String): APIClub = command("reopenClub:$id") {
    contractService.reopenClub(id, mutationID)
}

suspend fun ClubService.leaveClub(id: String, mutationID: String) = command("leaveClub:$id") {
    contractService.leaveClub(id, mutationID)
}

suspend fun ClubService.deleteClub(id: String) = command("deleteClub:$id") {
    client.executeEmpty(OperationId.DELETE_CLUB, mapOf("clubId" to id), jsonBody = client.json.encodeToString(ClubCommandRequest(UUID.randomUUID().toString())))
}

suspend fun ClubService.updateClub(
    id: String, name: String? = null, description: NullableUpdate<String> = NullableUpdate.Omit,
    avatarPreset: NullableUpdate<String> = NullableUpdate.Omit,
    allowsReadingImport: Boolean? = null, readingMode: ClubReadingMode? = null,
    sharedReadingDurationDays: Int? = null, lateJoinPolicy: ClubLateJoinPolicy? = null,
): APIClub = command("updateClub:$id") {
    contractService.decode<APIClubSuccessResponse>(OperationId.UPDATE_CLUB, pathParameters = mapOf("clubId" to id), jsonBody = client.json.encodeToString(ClubUpdateRequest(
        name, description, avatarPreset, allowsReadingImport, UUID.randomUUID().toString(),
        readingMode, sharedReadingDurationDays, lateJoinPolicy,
    ))).asAPIClub()
}

suspend fun ClubService.previewOwnershipTransfer(clubID: String, candidateMembershipID: String): OwnershipTransferPreview = contractService.previewOwnershipTransfer(clubID, candidateMembershipID)
suspend fun ClubService.transferOwnership(clubID: String, candidateMembershipID: String, mutationID: String): OwnershipTransferResult = command("ownershipTransfer:$clubID:$candidateMembershipID") { contractService.transferOwnership(clubID, candidateMembershipID, mutationID) }
suspend fun ClubService.previewClubOwnershipTransfer(clubID: String, candidateMembershipID: String) = previewOwnershipTransfer(clubID, candidateMembershipID)
suspend fun ClubService.transferClubOwnership(clubID: String, candidateMembershipID: String, clientMutationId: String) = transferOwnership(clubID, candidateMembershipID, clientMutationId)
