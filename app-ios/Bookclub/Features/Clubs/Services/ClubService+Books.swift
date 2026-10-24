import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

extension ClubService {
    func clubBooksResult(
        clubID: String,
        loadGeneration: UInt64? = nil
    ) async throws -> ClubBooksResult {
        if loadGeneration == nil {
            _ = beginClubBookCollectionLoad(for: clubID)
        }
        var page = 1
        var clubBooks: [APIClubBook] = []
        var policy: ClubBookPolicy?
        while true {
            let response = try await client.get(
                path: "v1/clubs/\(clubID)/club-books",
                query: [
                    URLQueryItem(name: "page", value: String(page)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APIClubBooksPage.self,
                authenticated: true
            ).value
            clubBooks.append(contentsOf: response.clubBooks)
            if let responsePolicy = response.policy {
                policy = responsePolicy
            }
            guard response.hasNextPage else { break }
            page += 1
        }

        return ClubBooksResult(
            clubBooks: clubBooks,
            policy: policy
        )
    }

    /// Compatibility projection for existing callers that only render rows.
    func books(clubID: String) async throws -> [APIClubBook] {
        let result = try await clubBooksResult(clubID: clubID)
        return result.clubBooks
    }

    /// Operation-shaped compatibility alias for callers that only render rows.
    func listClubBooks(clubID: String) async throws -> [APIClubBook] {
        try await books(clubID: clubID)
    }

    /// What the Club said about one of its books.
    ///
    /// Ratings and progress come from `listClubBookShared`; the current contract keeps
    /// public note text on its own paginated `listClubBookAnnotations` operation. Join
    /// the two projections here so the view remains independent of transport details.
    func shared(clubID: String, clubBookID: String) async throws -> [APIClubBookShared] {
        let shared = try await client.get(
            path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/shared",
            response: [APIClubBookShared].self,
            authenticated: true
        ).value

        let annotations = try await listClubBookAnnotations(
            clubID: clubID,
            clubBookID: clubBookID
        )
        let sharedMemberships = Set(shared.map(\.membershipId))
        let annotationsByMembership = Dictionary(grouping: annotations) { $0.membershipId }

        var merged = shared.map { member in
            // The annotations endpoint may carry a fresher restriction projection than
            // the shared metadata response. Once the server masks a profile, discard
            // the identity that may still be present in the other response.
            let memberAnnotations = annotationsByMembership[member.membershipId] ?? []
            let profile = memberAnnotations.first(where: { $0.profileRestricted })?.user
                ?? memberAnnotations.first?.user
            let notesRestricted = member.notesRestricted
                || memberAnnotations.contains(where: { $0.notesRestricted })
            let notes = memberAnnotations
                .filter { !$0.notesRestricted }
                .compactMap(\.text)

            return APIClubBookShared(
                membershipId: member.membershipId,
                user: profile ?? member.user,
                rating: member.rating,
                notes: notes,
                trackedPages: member.trackedPages,
                notesRestricted: notesRestricted,
                annotations: memberAnnotations
            )
        }

        // An annotation author can be absent from the shared metadata projection
        // (for example, a restricted member with no active reading). Keep that public
        // note visible with the identity carried by the annotation, while leaving
        // rating/progress unknown instead of manufacturing values.
        var unknownMembershipOrder: [String] = []
        for annotation in annotations where !sharedMemberships.contains(annotation.membershipId)
            && !unknownMembershipOrder.contains(annotation.membershipId) {
            unknownMembershipOrder.append(annotation.membershipId)
        }
        for membershipID in unknownMembershipOrder {
            guard let memberAnnotations = annotationsByMembership[membershipID] else { continue }
            guard let first = memberAnnotations.first else { continue }
            let notes = memberAnnotations
                .filter { !$0.notesRestricted }
                .compactMap(\.text)
            merged.append(APIClubBookShared(
                membershipId: membershipID,
                user: memberAnnotations.first(where: { $0.profileRestricted })?.user ?? first.user,
                rating: nil,
                notes: notes,
                trackedPages: nil,
                notesRestricted: memberAnnotations.contains(where: { $0.notesRestricted }),
                annotations: memberAnnotations
            ))
        }

        return merged
    }

    /// Public note annotations for one ClubBook. Follow every page because the vault
    /// renders the complete server order and the endpoint defaults to only twenty rows.
    func listClubBookAnnotations(
        clubID: String,
        clubBookID: String,
        pageLimit: Int = 1_000
    ) async throws -> [APIClubBookAnnotation] {
        guard pageLimit > 0 else { throw APIPaginationError.invalidPageLimit }
        let maximumPages = min(pageLimit, 1_000)
        var page = 1
        var collected: [APIClubBookAnnotation] = []

        while page <= maximumPages {
            let response = try await client.get(
                path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/annotations",
                query: [
                    URLQueryItem(name: "page", value: String(page)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APIClubBookAnnotationsPage.self,
                authenticated: true
            ).value

            guard response.page == page else {
                throw ClubServiceError.malformedAnnotationsPage(
                    expected: page,
                    received: response.page
                )
            }
            let identities = response.items.map(\.annotationId)
            guard identities.allSatisfy({ !$0.isEmpty }),
                  Set(identities).count == identities.count,
                  collected.allSatisfy({ !identities.contains($0.annotationId) }) else {
                throw APIPaginationError.nonProgressingPage
            }
            collected.append(contentsOf: response.items)
            guard response.hasNextPage else { break }
            guard !response.items.isEmpty else {
                throw ClubServiceError.nonProgressingAnnotationsPage
            }
            guard page < maximumPages else {
                throw ClubServiceError.annotationPaginationLimitExceeded
            }
            page += 1
        }

        return collected
    }

    // MARK: PageReaction

    func createClubBook(clubID: String, source: String, externalID: String) async throws -> APIClubBook {
        try await command("createClubBook:\(clubID):\(externalID)") {
            try await client.post(
                path: "v1/clubs/\(clubID)/club-books",
                body: ClubBookMutationRequest(
                    source: source,
                    externalId: externalID,
                    clientMutationId: UUID().uuidString
                ),
                response: APIClubBook.self,
                authenticated: true
            ).value
        }
    }

    func readings(clubID: String) async throws -> [APIClubReading] {
        try await client.get(
            path: "v1/clubs/\(clubID)/readings",
            response: APIClubReadingsResponse.self,
            authenticated: true
        ).value.readings
    }

    /// Withdraws only the Club context. The caller owns the mutation ID so a
    /// connectivity retry repeats the same intent. The command gate is scoped to
    /// Club + reading, allowing unrelated Clubs/readings to proceed independently.
    /// The cached target supplies the expected membership and ClubBook identities;
    /// all three identities are checked before a response can reach a caller.
    func withdrawReading(
        clubID: String,
        readingID: String,
        mutationID: String
    ) async throws -> APIClubReading {
        try await command("withdrawClubReading:\(clubID):\(readingID)") {
            guard let snapshot = self.snapshots[clubID],
                  snapshot.club.id == clubID,
                  let expected = snapshot.readings.first(where: { $0.id == readingID }),
                  snapshot.viewerActiveReading(for: expected.clubBookId)?.id == readingID else {
                throw ClubServiceError.withdrawalTargetUnavailable
            }

            let returned = try await self.contractService.withdrawClubReading(
                clubID: clubID,
                readingID: readingID,
                clientMutationId: mutationID
            )

            guard returned.id == expected.id,
                  returned.clubMembershipId == expected.clubMembershipId,
                  returned.clubBookId == expected.clubBookId else {
                throw ClubServiceError.withdrawalResponseMismatch
            }
            return returned
        }
    }

    func createClubReading(
        clubID: String,
        clubBookID: String,
        selection: ClubReadingSelection,
        readingRecordID: String? = nil
    ) async throws -> APIClubReading {
        try await command("createClubReading:\(clubID):\(clubBookID)") {
            try await client.post(
                path: "v1/clubs/\(clubID)/readings",
                body: ClubReadingRequest(
                    selection: selection.rawValue,
                    clubBookId: clubBookID,
                    readingRecordId: readingRecordID,
                    clientMutationId: UUID().uuidString
                ),
                response: APIClubReading.self,
                authenticated: true
            ).value
        }
    }
}
