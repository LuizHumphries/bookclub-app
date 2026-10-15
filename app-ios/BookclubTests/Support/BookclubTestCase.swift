import Foundation
import XCTest
@testable import Bookclub

@MainActor
class BookclubTestCase: XCTestCase {
    static func userBookResponseData(externalID: String) -> Data {
        Data("""
        {"id":"user-book-\(externalID)","origin":"personal","rating":null,"notes":[],"createdAt":"2026-08-01T00:00:00Z","updatedAt":"2026-08-01T00:00:00Z","book":{"id":"catalogue-\(externalID)","source":"google_books","externalId":"\(externalID)","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"coverImageUrl":null,"language":"en","averageRating":null,"ratingsCount":null}}
        """.utf8)
    }

    static func clubResponseJSON(id: String) -> Data {
        Data("""
        {"id":"\(id)","name":"Thursday readers","description":null,"image":null,"state":"open","allowsReadingImport":true,"closedAt":null,"createdAt":"2026-08-19T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z","viewerMembership":{"id":"membership-\(id)","role":"member","state":"active","joinedAt":"2026-08-20T00:00:00Z","blockedAt":null,"createdAt":"2026-08-20T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z"},"availableActions":[],"summary":{"memberCount":0,"bookCount":0,"bookConnections":[],"viewerReading":null}}
        """.utf8)
    }

    func makeAuthService(
        tokenStore: any AuthTokenStore = InMemoryTokenStore()
    ) throws -> AuthService {
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://bookclub-api-staging.vercel.app",
            "APP_LINK_BASE_URL": "https://bookclub-api-staging.vercel.app"
        ])
        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]

        return AuthService(
            configuration: configuration,
            session: URLSession(configuration: sessionConfiguration),
            tokenStore: tokenStore
        )
    }

    static func emptyResponse(
        for request: URLRequest,
        status: Int
    ) throws -> HTTPURLResponse {
        try XCTUnwrap(HTTPURLResponse(
            url: try XCTUnwrap(request.url),
            statusCode: status,
            httpVersion: nil,
            headerFields: nil
        ))
    }

    func jsonData(_ object: [String: Any]) throws -> Data {
        try JSONSerialization.data(withJSONObject: object, options: [])
    }

    func waitForAcceptanceToSettle(_ coordinator: AppLinkCoordinator) async {
        let clock = ContinuousClock()
        let deadline = clock.now.advanced(by: .seconds(10))
        while clock.now < deadline {
            if coordinator.activeAcceptCount == 0 { return }
            try? await Task.sleep(for: .milliseconds(10))
        }
        if coordinator.activeAcceptCount == 0 { return }
        XCTFail("Invitation acceptance did not settle")
    }
}
