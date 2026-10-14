import Foundation
import XCTest
@testable import Bookclub

extension AuthTests {
    func testResilientStoreKeepsTheSessionInMemoryWhenTheKeychainRefuses() throws {
        let store = ResilientTokenStore(persistent: RefusingTokenStore())

        // A keychain that will not take the token must not turn a good sign-in into
        // a failed one.
        try store.save("session-token-9")

        XCTAssertEqual(try store.read(), "session-token-9")
        XCTAssertTrue(store.isMemoryOnly)

        XCTAssertThrowsError(try store.delete())
        XCTAssertFalse(store.isMemoryOnly)
        XCTAssertNil(try store.read())
    }

    func testSignInSurvivesAKeychainThatRefusesAndSaysTheSessionIsMemoryOnly() async throws {
        let store = ResilientTokenStore(persistent: RefusingTokenStore())
        let service = try makeAuthService(tokenStore: store)

        MockURLProtocol.requestHandler = { request in
            (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: ["set-auth-token": "session-token-9"]
                )),
                Data(#"{"user":{"id":"user-9","name":"Alex Reader","email":"reader@example.com","emailVerified":true,"image":null}}"#.utf8)
            )
        }

        let user = try await service.signIn(
            email: "reader@example.com",
            password: "correct-horse"
        )

        XCTAssertEqual(user.email, "reader@example.com")
        XCTAssertTrue(service.isAuthenticated)
        // The reader gets in, and the account tab tells them the session ends with
        // this launch.
        XCTAssertTrue(service.sessionIsMemoryOnly)
        MockURLProtocol.requestHandler = nil
    }
}
