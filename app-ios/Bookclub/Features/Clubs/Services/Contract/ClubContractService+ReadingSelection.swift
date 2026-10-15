import Foundation

extension ClubContractService {
    func selectPendingClubReading(
        clubID: String,
        readingID: String,
        selection: ClubReadingSelection,
        readingRecordID: String? = nil,
        clientMutationID: String
    ) async throws -> APIClubReading {
        let safeClubID = try Self.pathComponent(clubID)
        let safeReadingID = try Self.pathComponent(readingID)
        let safeRecordID = try readingRecordID.map(Self.pathComponent)
        switch selection {
        case .startNew where safeRecordID == nil:
            break
        case .importExisting where safeRecordID != nil:
            break
        default:
            throw APIClientError.invalidResponse
        }
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/readings/\(safeReadingID)/select",
            body: PendingClubReadingSelectionRequest(
                selection: selection.rawValue,
                readingRecordId: safeRecordID,
                clientMutationId: clientMutationID
            ),
            response: APIClubReading.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func activateClubReading(
        clubID: String,
        readingID: String,
        clientMutationID: String
    ) async throws -> APIClubReading {
        let safeClubID = try Self.pathComponent(clubID)
        let safeReadingID = try Self.pathComponent(readingID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/readings/\(safeReadingID)/activate",
            body: ContractMutationRequest(clientMutationId: clientMutationID),
            response: APIClubReading.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }
}
