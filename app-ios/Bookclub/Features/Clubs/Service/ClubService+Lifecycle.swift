import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

extension ClubService {
    /// Lifecycle mutations retain their caller-owned id all the way to the contract
    /// adapter. Close and reopen deliberately use separate command keys so a stale
    /// close cannot suppress a later, explicit reopen intent.
    func closeClub(id: String, mutationID: String) async throws -> APIClub {
        try await command("closeClub:\(id)") {
            try await self.hydrateClubImage(
                self.contractService.closeClub(
                    clubID: id,
                    clientMutationId: mutationID
                )
            )
        }
    }

    func reopenClub(id: String, mutationID: String) async throws -> APIClub {
        try await command("reopenClub:\(id)") {
            try await self.hydrateClubImage(
                self.contractService.reopenClub(
                    clubID: id,
                    clientMutationId: mutationID
                )
            )
        }
    }

    /// Label-compatible aliases for callers that use the transport vocabulary. The
    /// public lifecycle seam remains `id`/`mutationID`, while older feature seams can
    /// migrate without generating a second mutation key or UUID.
    func closeClub(clubID: String, clientMutationId: String) async throws -> APIClub {
        try await closeClub(id: clubID, mutationID: clientMutationId)
    }

    func reopenClub(clubID: String, clientMutationId: String) async throws -> APIClub {
        try await reopenClub(id: clubID, mutationID: clientMutationId)
    }

    /// Permanent departure is keyed only by Club ID. The caller owns the mutation ID
    /// so a connectivity retry can replay the exact same intent; `command` suppresses
    /// duplicate taps while the request is active without manufacturing a replacement
    /// UUID.
    func leaveClub(id: String, mutationID: String) async throws {
        try await command("leaveClub:\(id)") {
            try await self.contractService.leaveClub(
                clubID: id,
                clientMutationId: mutationID
            )
        }
    }

    /// Operation-ID-shaped spelling retained for transport-facing callers.
    func leaveClub(clubID: String, clientMutationId: String) async throws {
        try await leaveClub(id: clubID, mutationID: clientMutationId)
    }

    /// Ownership preview is read-only evidence at one point in time. It must not
    /// share the mutation cooldown: selecting a different candidate needs an
    /// independent request even when another preview just completed.
    func previewOwnershipTransfer(
        clubID: String,
        candidateMembershipID: String
    ) async throws -> OwnershipTransferPreview {
        try await contractService.previewOwnershipTransfer(
            clubID: clubID,
            candidateMembershipID: candidateMembershipID
        )
    }

    /// The caller owns the mutation ID so an ambiguous connectivity retry can
    /// replay the same intent. Duplicate suppression is scoped to Club/candidate,
    /// while a different candidate remains a distinct command.
    func transferOwnership(
        clubID: String,
        candidateMembershipID: String,
        mutationID: String
    ) async throws -> OwnershipTransferResult {
        try await command("ownershipTransfer:\(clubID):\(candidateMembershipID)") {
            try await self.contractService.transferOwnership(
                clubID: clubID,
                candidateMembershipID: candidateMembershipID,
                mutationID: mutationID
            )
        }
    }

    /// Operation-ID aliases for feature callers that still use the contract's
    /// `previewClubOwnershipTransfer` / `transferClubOwnership` naming.
    func previewClubOwnershipTransfer(
        clubID: String,
        candidateMembershipID: String
    ) async throws -> OwnershipTransferPreview {
        try await previewOwnershipTransfer(
            clubID: clubID,
            candidateMembershipID: candidateMembershipID
        )
    }

    func transferClubOwnership(
        clubID: String,
        candidateMembershipID: String,
        clientMutationId: String
    ) async throws -> OwnershipTransferResult {
        try await transferOwnership(
            clubID: clubID,
            candidateMembershipID: candidateMembershipID,
            mutationID: clientMutationId
        )
    }

    func createClub(name: String, description: String?, image: String? = nil, readingMode: ClubReadingMode = .freeChoice, sharedReadingDurationDays: Int? = nil, lateJoinPolicy: ClubLateJoinPolicy? = nil, allowsReadingImport: Bool? = nil) async throws -> APIClub {
        try await command("createClub:\(name)") {
            let response = try await client.post(
                path: "v1/clubs",
                body: ClubMutationRequest(
                    name: name,
                    description: description,
                    image: image,
                    clientMutationId: UUID().uuidString,
                    readingMode: readingMode.rawValue,
                    sharedReadingDurationDays: sharedReadingDurationDays,
                    lateJoinPolicy: lateJoinPolicy?.rawValue,
                    allowsReadingImport: allowsReadingImport
                ),
                response: APICreateClubResponse.self,
                authenticated: true
            )
            return try await self.hydrateClubImage(response.value.asAPIClub())
        }
    }

    func updateClub(
        id: String,
        name: String? = nil,
        description: String?? = nil,
        image: String?? = nil,
        allowsReadingImport: Bool? = nil,
        readingMode: ClubReadingMode? = nil,
        sharedReadingDurationDays: Int? = nil,
        lateJoinPolicy: ClubLateJoinPolicy? = nil
    ) async throws -> APIClub {
        try await command("updateClub:\(id)") {
            let updated = try await client.patch(
                path: "v1/clubs/\(id)",
                body: ClubUpdateRequest(
                    name: name,
                    description: description,
                    image: image,
                    allowsReadingImport: allowsReadingImport,
                    clientMutationId: UUID().uuidString,
                    readingMode: readingMode,
                    sharedReadingDurationDays: sharedReadingDurationDays,
                    lateJoinPolicy: lateJoinPolicy
                ),
                response: APIClubSuccessResponse.self,
                authenticated: true
            ).value.asAPIClub()
            return try await self.hydrateClubImage(updated)
        }
    }

    func deleteClub(id: String) async throws {
        try await command("deleteClub:\(id)") {
            _ = try await client.delete(
                path: "v1/clubs/\(id)",
                body: ClubCommandRequest(clientMutationId: UUID().uuidString),
                authenticated: true
            )
        }
    }
}
