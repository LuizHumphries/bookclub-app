import Foundation
import XCTest
@testable import Bookclub

@MainActor
final class PageReactionTransportTests: XCTestCase {
    func testInputCodecOmitsSinglePageEndAndPreservesCaption() throws {
        let input = PageReactionContentInput.image(
            dataURL: "data:image/png;base64,aGk=",
            altText: "A blue mark",
            caption: "A caption"
        )
        let body = try JSONEncoder().encode(
            CreatePageReactionRequest(
                content: input,
                bookPageEnd: nil,
                visibility: .allClubs,
                clubBookIds: [],
                clientMutationId: "mutation-1"
            )
        )
        let object = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
        let content = try XCTUnwrap(object["content"] as? [String: Any])

        XCTAssertNil(object["bookPageEnd"])
        XCTAssertEqual(content["kind"] as? String, "image")
        XCTAssertEqual(content["dataUrl"] as? String, "data:image/png;base64,aGk=")
        XCTAssertEqual(content["altText"] as? String, "A blue mark")
        XCTAssertEqual(content["text"] as? String, "A caption")
        XCTAssertEqual(object["visibility"] as? String, "all_clubs")
    }

    func testResponseCodecUsesProtectedMediaURLAndKeepsRestrictionFlags() throws {
        let data = Data(#"""
        {
          "reactionId":"reaction-1",
          "ownerUserBookId":"book-1",
          "bookPage":4,
          "bookPageEnd":6,
          "content":{"kind":"image","mediaUrl":"v1/user-books/book-1/pages/4/reactions/reaction-1/media","mimeType":"image/png","byteSize":2,"altText":"Cover","text":"Caption"},
          "visibility":"club",
          "clubBookIds":["club-book-1"],
          "createdAt":"2026-09-01T00:00:00Z",
          "updatedAt":"2026-09-01T00:00:00Z",
          "contentRestricted":true,
          "profileRestricted":true
        }
        """#.utf8)

        let reaction = try JSONDecoder().decode(APIUserBookPageReaction.self, from: data)
        XCTAssertEqual(reaction.bookPageEnd, 6)
        XCTAssertTrue(reaction.contentRestricted)
        XCTAssertTrue(reaction.profileRestricted)
        guard case let .image(dataURL, altText, caption) = reaction.content else {
            return XCTFail("Expected image content")
        }
        XCTAssertEqual(dataURL, "v1/user-books/book-1/pages/4/reactions/reaction-1/media")
        XCTAssertEqual(altText, "Cover")
        XCTAssertEqual(caption, "Caption")
    }

    func testSafetyReportPageReactionTargetEncodesOnlyContractIdentifiers() throws {
        let target = SafetyReportTarget.pageReaction(
            clubID: "club-1",
            clubBookID: "club-book-1",
            membershipID: "membership-1",
            reactionID: "reaction-1"
        )
        let object = try XCTUnwrap(JSONSerialization.jsonObject(
            with: JSONEncoder().encode(target)
        ) as? [String: Any])

        XCTAssertEqual(Set(object.keys), ["type", "clubId", "clubBookId", "membershipId", "reactionId"])
        XCTAssertEqual(object["type"] as? String, "page_reaction")
        XCTAssertEqual(object["reactionId"] as? String, "reaction-1")
    }

    func testValidatorRejectsOrdinarySingleCharacterEmojiAndUsesSameAudienceRules() {
        XCTAssertThrowsError(try validatePageReactionInput(
            page: 1,
            pageEnd: nil,
            content: .emoji("1"),
            visibility: .private,
            clubBookIDs: []
        ))
        XCTAssertThrowsError(try validatePageReactionInput(
            page: 1,
            pageEnd: 2,
            content: .text("hello"),
            visibility: .club,
            clubBookIDs: []
        ))
        XCTAssertNoThrow(try validatePageReactionInput(
            page: 1,
            pageEnd: 2,
            content: .text("hello"),
            visibility: .club,
            clubBookIDs: ["club-book-1"]
        ))
    }

    func testOwnerPagePaginationFollowsChainAndRejectsNoProgress() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-1")
        let client = try makeClient(tokenStore: tokenStore)
        let service = UserBookService(client: client)
        var requestedPages: [String] = []
        defer { MockURLProtocol.asyncRequestHandler = nil }
        MockURLProtocol.asyncRequestHandler = { request in
            requestedPages.append(URLComponents(url: try XCTUnwrap(request.url), resolvingAgainstBaseURL: false)?
                .queryItems?.first(where: { $0.name == "page" })?.value ?? "missing")
            XCTAssertEqual(request.value(forHTTPHeaderField: "Authorization"), "Bearer session-1")
            let page = requestedPages.count
            let hasNext = page == 1
            let body = """
            {"items":[{"reactionId":"reaction-\(page)","bookPage":4,"visibility":"private","clubBookIds":[],"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}],"page":\(page),"limit":100,"hasNextPage":\(hasNext ? "true" : "false")}
            """
            return (try makePageReactionResponse(for: request, status: 200), Data(body.utf8))
        }

        let reactions = try await service.listUserBookPageReactions(
            userBookId: "book-1",
            page: 4,
            pageLimit: 2
        )
        XCTAssertEqual(requestedPages, ["1", "2"])
        XCTAssertEqual(reactions.map(\.reactionId), ["reaction-1", "reaction-2"])
    }

    func testOwnerPagePaginationRejectsDuplicateIdentityAcrossPages() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-1")
        let client = try makeClient(tokenStore: tokenStore)
        let service = UserBookService(client: client)
        var requestCount = 0
        defer { MockURLProtocol.asyncRequestHandler = nil }
        MockURLProtocol.asyncRequestHandler = { request in
            requestCount += 1
            let body = """
            {"items":[{"reactionId":"same-reaction","bookPage":4,"visibility":"private","clubBookIds":[],"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}],"page":\(requestCount),"limit":100,"hasNextPage":\(requestCount == 1 ? "true" : "false")}
            """
            return (try makePageReactionResponse(for: request, status: 200), Data(body.utf8))
        }

        do {
            _ = try await service.listUserBookReactions(userBookId: "book-1", pageLimit: 2)
            XCTFail("Expected duplicate reaction identity to fail closed")
        } catch let error as APIPaginationError {
            XCTAssertEqual(error, .nonProgressingPage)
        }
    }

    func testProtectedMediaIsDiscardedWhenSessionChangesDuringBodyRead() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("old-session")
        let client = try makeClient(tokenStore: tokenStore)
        let service = UserBookService(client: client)
        let gate = MediaResponseGate()
        defer { MockURLProtocol.asyncRequestHandler = nil }
        MockURLProtocol.asyncRequestHandler = { request in
            XCTAssertEqual(request.value(forHTTPHeaderField: "Authorization"), "Bearer old-session")
            await gate.started()
            await gate.wait()
            return (try makePageReactionResponse(for: request, status: 200, headers: ["Content-Type": "image/png"]), Data([1, 2, 3]))
        }

        let pending = Task<Void, Error> {
            try await service.getUserBookPageReactionMedia(
                userBookId: "book-1",
                page: 4,
                reactionID: "reaction-1"
            )
        }
        await gate.waitUntilStarted()
        try tokenStore.save("new-session")
        await gate.open()

        do {
            _ = try await pending.value
            XCTFail("Expected a session fence cancellation")
        } catch is CancellationError {
            // Expected: the bytes were read after the old session ended.
        }
    }

    func testProtectedMediaRejectsNonPageReactionRoutes() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-1")
        let client = try makeClient(tokenStore: tokenStore)

        do {
            _ = try await client.getData(
                path: "v1/user-books/book-1/cover",
                authenticated: true
            )
            XCTFail("Expected the binary helper to reject a non-PageReaction route")
        } catch {
            XCTAssertTrue(error is APIClientError)
        }
    }

    private func makeClient(tokenStore: any AuthTokenStore) throws -> APIClient {
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://bookclub-api-staging.vercel.app",
            "APP_LINK_BASE_URL": "https://bookclub-api-staging.vercel.app"
        ])
        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]
        return APIClient(
            baseURL: configuration.apiBaseURL,
            session: URLSession(configuration: sessionConfiguration),
            tokenStore: tokenStore
        )
    }

}

private func makePageReactionResponse(
    for request: URLRequest,
    status: Int,
    headers: [String: String]? = nil
) throws -> HTTPURLResponse {
    guard let url = request.url,
          let response = HTTPURLResponse(
              url: url,
              statusCode: status,
              httpVersion: nil,
              headerFields: headers
          ) else {
        throw APIClientError.invalidResponse
    }
    return response
}

private actor MediaResponseGate {
    private var didStart = false
    private var startWaiters: [CheckedContinuation<Void, Never>] = []
    private var isOpen = false
    private var waiters: [CheckedContinuation<Void, Never>] = []

    func started() {
        didStart = true
        let pending = startWaiters
        startWaiters.removeAll()
        pending.forEach { $0.resume() }
    }

    func waitUntilStarted() async {
        if didStart { return }
        await withCheckedContinuation { startWaiters.append($0) }
    }

    func wait() async {
        if isOpen { return }
        await withCheckedContinuation { waiters.append($0) }
    }

    func open() {
        isOpen = true
        let pending = waiters
        waiters.removeAll()
        pending.forEach { $0.resume() }
    }
}
