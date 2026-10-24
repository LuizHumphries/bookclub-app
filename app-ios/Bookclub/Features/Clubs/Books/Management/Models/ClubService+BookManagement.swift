import Foundation
import Observation
import SwiftUI

/// The focused ClubBook transport seam. Callers own the mutation ID so an
/// ambiguous result can be replayed with the exact same id. The command key is
/// scoped to operation + club + book, so a duplicate tap cannot create a second
/// request while a different action remains independent.
@MainActor
extension ClubService {
    func createPastReadClubBook(
        clubID: String,
        source: String,
        externalID: String,
        memberCompletion: String = "all_read",
        notReadMembershipIds: [String] = [],
        readOn: PartialDate? = nil,
        rereadMembershipIds: [String] = [],
        mutationID: String
    ) async throws -> APIClubBook {
        let payloadKey = [
            memberCompletion,
            notReadMembershipIds.joined(separator: ","),
            readOn.map { "\($0.wireValue)/\($0.precision.rawValue)" } ?? "",
            rereadMembershipIds.joined(separator: ",")
        ].joined(separator: "|")
        return try await command("createPastReadClubBook:\(clubID):\(externalID):\(payloadKey)") {
            try await self.contractService.createPastReadClubBook(
                clubID: clubID,
                source: source,
                externalID: externalID,
                memberCompletion: memberCompletion,
                notReadMembershipIds: notReadMembershipIds,
                readOn: readOn,
                rereadMembershipIds: rereadMembershipIds,
                clientMutationId: mutationID
            )
        }
    }

    func listPastReadReviews(clubID: String) async throws -> [APIPastReadReview] {
        try await contractService.listPastReadReviews(clubID: clubID)
    }

    func resolvePastReadReview(
        clubID: String,
        clubBookID: String,
        outcome: String,
        mutationID: String
    ) async throws -> APIPastReadReview {
        try await command("resolvePastReadReview:\(clubID):\(clubBookID):\(outcome)") {
            try await self.contractService.resolvePastReadReview(
                clubID: clubID,
                clubBookID: clubBookID,
                outcome: outcome,
                clientMutationId: mutationID
            )
        }
    }

    func finishClubBook(
        clubID: String,
        clubBookID: String,
        mutationID: String
    ) async throws -> APIClubBook {
        try await command("finishClubBook:\(clubID):\(clubBookID)") {
            try await self.contractService.finishClubBook(
                clubID: clubID,
                clubBookID: clubBookID,
                clientMutationId: mutationID
            )
        }
    }

    func extendClubBookGrace(
        clubID: String,
        clubBookID: String,
        mutationID: String
    ) async throws -> APIClubBook {
        try await command("extendClubBookGrace:\(clubID):\(clubBookID)") {
            try await self.contractService.extendClubBookGrace(
                clubID: clubID,
                clubBookID: clubBookID,
                clientMutationId: mutationID
            )
        }
    }

    func archiveClubBook(
        clubID: String,
        clubBookID: String,
        mutationID: String
    ) async throws -> APIClubBook {
        try await command("archiveClubBook:\(clubID):\(clubBookID)") {
            try await self.contractService.archiveClubBook(
                clubID: clubID,
                clubBookID: clubBookID,
                clientMutationId: mutationID
            )
        }
    }

    func unarchiveClubBook(
        clubID: String,
        clubBookID: String,
        mutationID: String
    ) async throws -> APIClubBook {
        try await command("unarchiveClubBook:\(clubID):\(clubBookID)") {
            try await self.contractService.unarchiveClubBook(
                clubID: clubID,
                clubBookID: clubBookID,
                clientMutationId: mutationID
            )
        }
    }

    func deleteClubBook(
        clubID: String,
        clubBookID: String,
        mutationID: String
    ) async throws {
        try await command("deleteClubBook:\(clubID):\(clubBookID)") {
            try await self.contractService.deleteClubBook(
                clubID: clubID,
                clubBookID: clubBookID,
                clientMutationId: mutationID
            )
        }
    }
}
