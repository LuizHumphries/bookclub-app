import Foundation

extension ClubContractService {
    func createPastReadClubBook(
        clubID: String,
        source: String,
        externalID: String,
        memberCompletion: String = "all_read",
        notReadMembershipIds: [String] = [],
        readOn: PartialDate? = nil,
        rereadMembershipIds: [String] = [],
        clientMutationId: String
    ) async throws -> APIClubBook {
        guard memberCompletion == "all_read" || memberCompletion == "some_not_read" else {
            throw APIClientError.invalidResponse
        }
        guard memberCompletion == "all_read" || !notReadMembershipIds.isEmpty else {
            throw APIClientError.invalidResponse
        }
        let safeClubID = try Self.pathComponent(clubID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/past-reads",
            body: PastReadClubBookRequest(
                source: source,
                externalId: externalID,
                readOn: readOn,
                memberCompletion: PastReadMemberCompletionRequest(
                    selection: memberCompletion,
                    notReadMembershipIds: memberCompletion == "some_not_read"
                        ? Self.stableUnique(notReadMembershipIds)
                        : []
                ),
                rereadMembershipIds: Self.stableUnique(rereadMembershipIds),
                clientMutationId: clientMutationId
            ),
            response: APIClubBook.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 || response.response.statusCode == 201 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func listPastReadReviews(
        clubID: String,
        pageLimit: Int = 1_000
    ) async throws -> [APIPastReadReview] {
        guard pageLimit > 0 else { throw APIPaginationError.invalidPageLimit }
        let maximumPages = min(pageLimit, 1_000)
        let safeClubID = try Self.pathComponent(clubID)
        var reviews: [APIPastReadReview] = []
        var page = 1

        while page <= maximumPages {
            let response = try await client.get(
                path: "v1/clubs/\(safeClubID)/past-read-reviews",
                query: [
                    URLQueryItem(name: "page", value: String(page)),
                    URLQueryItem(name: "limit", value: "100")
                ],
                response: APIPastReadReviewsPage.self,
                authenticated: true
            )
            guard response.response.statusCode == 200 else {
                throw APIClientError.invalidResponse
            }
            let value = response.value
            guard value.page == page else {
                throw APIPaginationError.malformedPage(expected: page, received: value.page)
            }
            reviews.append(contentsOf: value.reviews)
            guard value.hasNextPage else { break }
            guard !value.reviews.isEmpty else { throw APIPaginationError.nonProgressingPage }
            guard page < maximumPages else { throw APIPaginationError.safetyLimitExceeded }
            page += 1
        }

        return reviews
    }

    func resolvePastReadReview(
        clubID: String,
        clubBookID: String,
        outcome: String,
        clientMutationId: String
    ) async throws -> APIPastReadReview {
        guard outcome == "read" || outcome == "not_read" else {
            throw APIClientError.invalidResponse
        }
        let safeClubID = try Self.pathComponent(clubID)
        let safeBookID = try Self.pathComponent(clubBookID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/past-read-reviews/\(safeBookID)",
            body: ResolvePastReadReviewRequest(
                outcome: outcome,
                clientMutationId: clientMutationId
            ),
            response: APIPastReadReview.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func finishClubBook(
        clubID: String,
        clubBookID: String,
        clientMutationId: String
    ) async throws -> APIClubBook {
        let safeClubID = try Self.pathComponent(clubID)
        let safeBookID = try Self.pathComponent(clubBookID)
        return try await finishOrExtendClubBook(
            path: "v1/clubs/\(safeClubID)/club-books/\(safeBookID)/finish",
            clientMutationId: clientMutationId
        )
    }

    func extendClubBookGrace(
        clubID: String,
        clubBookID: String,
        clientMutationId: String
    ) async throws -> APIClubBook {
        let safeClubID = try Self.pathComponent(clubID)
        let safeBookID = try Self.pathComponent(clubBookID)
        return try await finishOrExtendClubBook(
            path: "v1/clubs/\(safeClubID)/club-books/\(safeBookID)/grace",
            clientMutationId: clientMutationId
        )
    }

    func withdrawClubReading(
        clubID: String,
        readingID: String,
        clientMutationId: String
    ) async throws -> APIClubReading {
        let safeClubID = try Self.pathComponent(clubID)
        let safeReadingID = try Self.pathComponent(readingID)
        let response = try await client.post(
            path: "v1/clubs/\(safeClubID)/readings/\(safeReadingID)/withdraw",
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            response: APIClubReading.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    func mutateClub(path: String, clientMutationId: String) async throws -> APIClub {
        let response = try await client.post(
            path: path,
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            response: APIClubSuccessResponse.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value.asAPIClub()
    }

    func mutateClubBook(path: String, clientMutationId: String) async throws -> APIClubBook {
        let response = try await client.post(
            path: path,
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            response: APIClubBook.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    private func finishOrExtendClubBook(path: String, clientMutationId: String) async throws -> APIClubBook {
        let response = try await client.post(
            path: path,
            body: ContractMutationRequest(clientMutationId: clientMutationId),
            response: APIClubBook.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }
}
