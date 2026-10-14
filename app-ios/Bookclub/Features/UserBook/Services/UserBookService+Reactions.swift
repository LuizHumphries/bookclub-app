import Foundation

extension UserBookService {
    func listUserBookReactions(userBookId: String, pageLimit: Int = 1_000) async throws -> [APIPageReaction] {
        try await allPageReactions(path: "v1/user-books/\(userBookId)/reactions", pageLimit: pageLimit)
    }

    func listUserBookPageReactions(userBookId: String, page: Int, pageLimit: Int = 100) async throws -> [APIPageReaction] {
        guard page > 0 else { throw UserBookAnnotationServiceError.invalidContent }
        return try await allPageReactions(
            path: "v1/user-books/\(userBookId)/pages/\(page)/reactions",
            pageLimit: pageLimit
        )
    }

    func allPageReactions(
        path: String,
        pageLimit: Int
    ) async throws -> [APIPageReaction] {
        guard pageLimit > 0 else { throw APIPaginationError.invalidPageLimit }
        let maximumPages = min(pageLimit, 1_000)
        var page = 1
        var collected: [APIPageReaction] = []
        var seenIDs = Set<String>()
        while page <= maximumPages {
            let pageResponse = try await client.get(
                path: path,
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
            guard response.hasNextPage else { return collected }
            guard !response.items.isEmpty else { throw APIPaginationError.nonProgressingPage }
            guard page < maximumPages else { throw APIPaginationError.safetyLimitExceeded }
            page += 1
        }
        throw APIPaginationError.safetyLimitExceeded
    }

    func createUserBookPageReaction(
        userBookId: String,
        page: Int,
        pageEnd: Int? = nil,
        content: PageReactionContent,
        visibility: PageReactionVisibility,
        clubBookIDs: [String] = [],
        mutationID: String
    ) async throws -> APIPageReaction {
        try validatePageReactionInput(
            page: page,
            pageEnd: pageEnd,
            content: content,
            visibility: visibility,
            clubBookIDs: clubBookIDs
        )
        let response = try await client.post(
            path: "v1/user-books/\(userBookId)/pages/\(page)/reactions",
            body: CreatePageReactionRequest(
                content: content,
                bookPageEnd: pageEnd,
                visibility: visibility,
                clubBookIds: clubBookIDs,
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

    func updateUserBookPageReaction(
        userBookId: String,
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
            path: "v1/user-books/\(userBookId)/pages/\(page)/reactions/\(reactionID)",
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

    func deleteUserBookPageReaction(userBookId: String, page: Int, reactionID: String, mutationID: String) async throws {
        guard page > 0 else { throw UserBookAnnotationServiceError.invalidContent }
        let response = try await client.delete(
            path: "v1/user-books/\(userBookId)/pages/\(page)/reactions/\(reactionID)",
            body: PageReactionDeleteRequest(clientMutationId: mutationID),
            authenticated: true
        )
        guard response.statusCode == 204 else { throw APIClientError.invalidResponse }
    }

    func getUserBookPageReactionMedia(userBookId: String, page: Int, reactionID: String) async throws -> APIResponse<Data> {
        guard page > 0 else { throw UserBookAnnotationServiceError.invalidContent }
        return try await client.getData(
            path: "v1/user-books/\(userBookId)/pages/\(page)/reactions/\(reactionID)/media",
            authenticated: true
        )
    }
}
