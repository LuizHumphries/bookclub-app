import Foundation
import XCTest
@testable import Bookclub

@MainActor
final class PageReactionTransportTests: XCTestCase {
    func testInputCodecEncodesTextWithOneEmojiAndClientMutationId() throws {
        let body = try JSONEncoder().encode(
            CreatePageReactionRequest(
                content: .text("A caption", emoji: "🔥"),
                bookPageEnd: nil,
                visibility: .allClubs,
                clubBookIds: [],
                clientMutationId: "mutation-1"
            )
        )
        let object = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
        let content = try XCTUnwrap(object["content"] as? [String: Any])

        XCTAssertNil(object["bookPageEnd"])
        XCTAssertEqual(object["clientMutationId"] as? String, "mutation-1")
        XCTAssertEqual(content["kind"] as? String, "text")
        XCTAssertEqual(content["text"] as? String, "A caption")
        XCTAssertEqual(content["emoji"] as? String, "🔥")
        XCTAssertEqual(object["visibility"] as? String, "all_clubs")
    }

    func testEmojiOnlyContentEncodesWithoutText() throws {
        let data = try JSONEncoder().encode(PageReactionContent.emoji("🎉"))
        let object = try XCTUnwrap(JSONSerialization.jsonObject(with: data) as? [String: Any])
        XCTAssertEqual(object["kind"] as? String, "emoji")
        XCTAssertEqual(object["emoji"] as? String, "🎉")
        XCTAssertNil(object["text"])
    }

    func testResponseCodecReadsAvatarPresetAndKeepsRestrictionFlags() throws {
        let data = Data(#"""
        {
          "reactionId":"reaction-1",
          "ownerUserBookId":"book-1",
          "bookPage":4,
          "content":{"kind":"text","text":"Caption","emoji":"❤️"},
          "visibility":"club",
          "clubBookIds":["club-book-1"],
          "author":{"membershipId":"m-1","profile":{"userId":"u-1","displayName":"Ana","image":null,"avatarPreset":"lagoon"}},
          "createdAt":"2026-09-01T00:00:00Z",
          "updatedAt":"2026-09-01T00:00:00Z",
          "contentRestricted":true,
          "profileRestricted":true
        }
        """#.utf8)

        let reaction = try JSONDecoder().decode(APIUserBookPageReaction.self, from: data)
        XCTAssertTrue(reaction.contentRestricted)
        XCTAssertTrue(reaction.profileRestricted)
        XCTAssertEqual(reaction.author?.profile?.avatarPreset, "lagoon")
        XCTAssertEqual(reaction.content, .text("Caption", emoji: "❤️"))
    }

    func testValidatorCountsTextAndEmojiAgainstTwoHundredCharacters() {
        XCTAssertEqual(PageReactionLimit.characters, 200)
        XCTAssertNoThrow(try validatePageReactionInput(
            page: 1, pageEnd: nil,
            content: .text(String(repeating: "a", count: 199), emoji: "🔥"),
            visibility: .private, clubBookIDs: []
        ))
        XCTAssertThrowsError(try validatePageReactionInput(
            page: 1, pageEnd: nil,
            content: .text(String(repeating: "a", count: 200), emoji: "🔥"),
            visibility: .private, clubBookIDs: []
        ))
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
            content: .text("hello", emoji: nil),
            visibility: .club,
            clubBookIDs: []
        ))
        XCTAssertNoThrow(try validatePageReactionInput(
            page: 1,
            pageEnd: 2,
            content: .text("hello", emoji: nil),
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
