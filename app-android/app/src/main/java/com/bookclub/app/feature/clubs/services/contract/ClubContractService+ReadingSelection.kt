package com.bookclub.app.feature.clubs.services.contract

import com.bookclub.app.feature.clubs.services.ClubReadingSelection

import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.product.mutationBody
import com.bookclub.app.feature.clubs.models.APIClubReading

suspend fun ClubContractService.activateClubReading(clubID: String, readingID: String, clientMutationID: String): APIClubReading =
    decode(OperationId.ACTIVATE_CLUB_READING, mapOf("clubId" to clubID, "readingId" to readingID), jsonBody = mutationBody(clientMutationID))
suspend fun ClubContractService.selectPendingClubReading(clubID: String, readingID: String, selection: ClubReadingSelection, readingRecordID: String? = null, clientMutationID: String): APIClubReading {
    require((selection == ClubReadingSelection.StartNew && readingRecordID == null) || (selection == ClubReadingSelection.ImportExisting && !readingRecordID.isNullOrBlank()))
    return decode(OperationId.SELECT_PENDING_CLUB_READING, mapOf("clubId" to clubID, "readingId" to readingID), jsonBody = client.json.encodeToString(PendingClubReadingSelectionRequest.serializer(), PendingClubReadingSelectionRequest(selection.rawValue, readingRecordID, clientMutationID)))
}
