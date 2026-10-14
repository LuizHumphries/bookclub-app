import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

extension ClubService {
    /// Club reactions use the same complete, bounded pagination contract as personal
    /// reactions. The route returns public projections; restricted content stays nil and
    /// is never reconstructed from the legacy annotation endpoint.
    func listClubBookReactions(
        clubID: String,
        clubBookID: String,
        pageLimit: Int = 1_000
    ) async throws -> [APIPageReaction] {
        guard pageLimit > 0 else { throw APIPaginationError.invalidPageLimit }
        let maximumPages = min(pageLimit, 1_000)
        var page = 1
        var collected: [APIPageReaction] = []
        var seenIDs = Set<String>()
        while page <= maximumPages {
            let pageResponse = try await client.get(
                path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/reactions",
                query: [
                    URLQueryItem(name: "page", value: String(page)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APIPage<APIPageReaction>.self,
                authenticated: true
            )
            guard pageResponse.response.statusCode == 200 else {
                throw APIClientError.invalidResponse
            }
            let response = pageResponse.value
            guard response.page == page else {
                throw APIPaginationError.malformedPage(expected: page, received: response.page)
            }
            let ids = response.items.map(\.reactionId)
            guard ids.allSatisfy({ !$0.isEmpty }),
                  Set(ids).count == ids.count,
                  ids.allSatisfy({ seenIDs.insert($0).inserted }) else {
                throw APIPaginationError.nonProgressingPage
            }
            collected.append(contentsOf: response.items)
            guard response.hasNextPage else { break }
            guard !response.items.isEmpty else { throw APIPaginationError.nonProgressingPage }
            guard page < maximumPages else { throw APIPaginationError.safetyLimitExceeded }
            page += 1
        }
        return collected
    }

    func createClubBookPageReaction(
        clubID: String,
        clubBookID: String,
        page: Int,
        pageEnd: Int? = nil,
        content: PageReactionContent,
        visibility: PageReactionVisibility = .club,
        clubBookIDs: [String] = [],
        mutationID: String
    ) async throws -> APIPageReaction {
        guard page > 0, pageEnd.map({ $0 >= page && $0 > 0 }) ?? true else {
            throw UserBookAnnotationServiceError.invalidContent
        }
        let targets = visibility == .club && clubBookIDs.isEmpty ? [clubBookID] : clubBookIDs
        try validatePageReactionInput(
            page: page,
            pageEnd: pageEnd,
            content: content,
            visibility: visibility,
            clubBookIDs: targets
        )
        let response = try await client.post(
            path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/pages/\(page)/reactions",
            body: CreatePageReactionRequest(
                content: content,
                bookPageEnd: pageEnd,
                visibility: visibility,
                clubBookIds: targets,
                clientMutationId: mutationID
            ),
            response: APIPageReaction.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 || response.response.statusCode == 201 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func listClubBookPageReactions(
        clubID: String,
        clubBookID: String,
        page: Int,
        pageLimit: Int = 100
    ) async throws -> [APIPageReaction] {
        guard page > 0 else { throw UserBookAnnotationServiceError.invalidContent }
        guard pageLimit > 0 else { throw APIPaginationError.invalidPageLimit }
        let maximumPages = min(pageLimit, 1_000)
        var requestPage = 1
        var collected: [APIPageReaction] = []
        while requestPage <= maximumPages {
            let pageResponse = try await client.get(
                path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/pages/\(page)/reactions",
                query: [
                    URLQueryItem(name: "page", value: String(requestPage)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APIPage<APIPageReaction>.self,
                authenticated: true
            )
            guard pageResponse.response.statusCode == 200 else {
                throw APIClientError.invalidResponse
            }
            let response = pageResponse.value
            guard response.page == requestPage else {
                throw APIPaginationError.malformedPage(expected: requestPage, received: response.page)
            }
            let ids = response.items.map(\.reactionId)
            guard ids.allSatisfy({ !$0.isEmpty }),
                  Set(ids).count == ids.count,
                  collected.allSatisfy({ !ids.contains($0.reactionId) }) else {
                throw APIPaginationError.nonProgressingPage
            }
            collected.append(contentsOf: response.items)
            guard response.hasNextPage else { break }
            guard !response.items.isEmpty else { throw APIPaginationError.nonProgressingPage }
            guard requestPage < maximumPages else { throw APIPaginationError.safetyLimitExceeded }
            requestPage += 1
        }
        return collected
    }

    func updateClubBookPageReaction(
        clubID: String,
        clubBookID: String,
        page: Int,
        reactionID: String,
        content: PageReactionContent? = nil,
        visibility: PageReactionVisibility? = nil,
        clubBookIDs: [String]? = nil,
        mutationID: String
    ) async throws -> APIPageReaction {
        guard page > 0 else { throw UserBookAnnotationServiceError.invalidContent }
        guard content != nil || visibility != nil || clubBookIDs != nil else {
            throw UserBookAnnotationServiceError.invalidContent
        }
        try validatePageReactionPatch(
            content: content,
            visibility: visibility,
            clubBookIDs: clubBookIDs
        )
        let response = try await client.patch(
            path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/pages/\(page)/reactions/\(reactionID)",
            body: UpdatePageReactionRequest(
                content: content,
                visibility: visibility,
                clubBookIds: clubBookIDs,
                clientMutationId: mutationID
            ),
            response: APIPageReaction.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else { throw APIClientError.invalidResponse }
        return response.value
    }

    func deleteClubBookPageReaction(
        clubID: String,
        clubBookID: String,
        page: Int,
        reactionID: String,
        mutationID: String
    ) async throws {
        guard page > 0 else { throw UserBookAnnotationServiceError.invalidContent }
        let response = try await client.delete(
            path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/pages/\(page)/reactions/\(reactionID)",
            body: PageReactionDeleteRequest(clientMutationId: mutationID),
            authenticated: true
        )
        guard response.statusCode == 204 else { throw APIClientError.invalidResponse }
    }

    func getClubBookPageReactionMedia(
        clubID: String,
        clubBookID: String,
        page: Int,
        reactionID: String
    ) async throws -> APIResponse<Data> {
        guard page > 0 else { throw UserBookAnnotationServiceError.invalidContent }
        return try await client.getData(
            path: "v1/clubs/\(clubID)/club-books/\(clubBookID)/pages/\(page)/reactions/\(reactionID)/media",
            authenticated: true
        )
    }
}
