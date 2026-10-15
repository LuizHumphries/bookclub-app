import Foundation
import XCTest
@testable import Bookclub

extension AuthTests {
    func testAuthServiceRejectsMismatched2xxBeforePublishingOrClearingSession() async throws {
        let signInTokenStore = InMemoryTokenStore()
        let signInService = try makeAuthService(tokenStore: signInTokenStore)
        let userJSON = Data(#"{"user":{"id":"user-1","name":"Reader","email":"reader@example.com","emailVerified":true,"image":null}}"#.utf8)

        MockURLProtocol.requestHandler = { request in
            guard request.url?.path == "/v1/auth/sign-in" else {
                XCTFail("Unexpected sign-in request: \(request.url?.path ?? "missing")")
                throw URLError(.badServerResponse)
            }
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 201,
                    httpVersion: nil,
                    headerFields: ["set-auth-token": "unexpected-token"]
                )),
                userJSON
            )
        }
        do {
            _ = try await signInService.signIn(email: "reader@example.com", password: "password")
            XCTFail("sign-in must reject a non-200 success status")
        } catch APIClientError.invalidResponse { }
        XCTAssertNil(signInService.currentUser)
        XCTAssertNil(try signInTokenStore.read())

        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-guarded")
        let service = try makeAuthService(tokenStore: tokenStore)
        let originalUser = AuthUser(
            id: "user-original",
            name: "Original",
            email: "reader@example.com",
            emailVerified: false,
            image: nil
        )
        service.currentUser = originalUser

        MockURLProtocol.requestHandler = { request in
            switch request.url?.path {
            case "/v1/auth/account" where request.httpMethod == "DELETE":
                return (try Self.emptyResponse(for: request, status: 200), Data())
            case "/v1/auth/password-reset":
                return (try Self.emptyResponse(for: request, status: 204), Data())
            case "/v1/auth/email-verification":
                return (try Self.emptyResponse(for: request, status: 204), Data())
            case "/v1/auth/email-verification/confirm":
                return (try Self.emptyResponse(for: request, status: 200), Data())
            case "/v1/auth/password-reset/confirm":
                return (try Self.emptyResponse(for: request, status: 200), Data())
            case "/v1/auth/account" where request.httpMethod == "PATCH":
                return (try Self.emptyResponse(for: request, status: 201), userJSON)
            case "/v1/auth/me":
                return (try Self.emptyResponse(for: request, status: 201), userJSON)
            case "/v1/auth/sign-out":
                return (try Self.emptyResponse(for: request, status: 204), Data())
            default:
                XCTFail("Unexpected auth request: \(request.httpMethod ?? "missing") \(request.url?.path ?? "missing")")
                throw URLError(.badServerResponse)
            }
        }
        defer { MockURLProtocol.requestHandler = nil }

        do {
            try await service.deleteAccount(password: "password")
            XCTFail("delete-account must reject a non-204 success status")
        } catch APIClientError.invalidResponse { }
        XCTAssertEqual(try tokenStore.read(), "session-token-guarded")
        XCTAssertEqual(service.currentUser, originalUser)

        do {
            try await service.requestPasswordReset(email: "reader@example.com")
            XCTFail("password-reset request must reject a non-202 success status")
        } catch APIClientError.invalidResponse { }

        do {
            try await service.requestEmailVerification()
            XCTFail("email-verification request must reject a non-202 success status")
        } catch APIClientError.invalidResponse { }

        do {
            try await service.confirmEmailVerification(token: "verification-token")
            XCTFail("email-verification confirmation must reject a non-204 success status")
        } catch APIClientError.invalidResponse { }

        do {
            try await service.resetPassword(
                token: "reset-token",
                newPassword: "new-password",
                confirmPassword: "new-password"
            )
            XCTFail("password-reset confirmation must reject a non-204 success status")
        } catch APIClientError.invalidResponse { }
        XCTAssertEqual(try tokenStore.read(), "session-token-guarded")
        XCTAssertEqual(service.currentUser, originalUser)

        do {
            _ = try await service.updateAccount(name: "Updated")
            XCTFail("account update must reject a non-200 success status")
        } catch APIClientError.invalidResponse { }
        XCTAssertEqual(service.currentUser, originalUser)

        do {
            try await service.restoreSession()
            XCTFail("session restore must reject a non-200 success status")
        } catch APIClientError.invalidResponse { }
        XCTAssertEqual(service.currentUser, originalUser)

        do {
            try await service.signOut()
            XCTFail("sign-out must reject a non-200 success status")
        } catch APIClientError.invalidResponse { }
        XCTAssertEqual(try tokenStore.read(), "session-token-guarded")
        XCTAssertEqual(service.currentUser, originalUser)
    }

    func testAuthServiceRequiresJSONForSignInUpdateAndSessionRestore() async throws {
        let signInTokenStore = InMemoryTokenStore()
        let signInService = try makeAuthService(tokenStore: signInTokenStore)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.url?.path, "/v1/auth/sign-in")
            return (try Self.emptyResponse(for: request, status: 200), Data())
        }
        do {
            _ = try await signInService.signIn(email: "reader@example.com", password: "password")
            XCTFail("sign-in must reject an empty JSON response")
        } catch APIClientError.emptyResponse { }
        XCTAssertNil(signInService.currentUser)
        XCTAssertNil(try signInTokenStore.read())

        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-json")
        let service = try makeAuthService(tokenStore: tokenStore)
        let originalUser = AuthUser(
            id: "user-original",
            name: "Original",
            email: "reader@example.com",
            emailVerified: true,
            image: nil
        )
        service.currentUser = originalUser

        MockURLProtocol.requestHandler = { request in
            switch (request.httpMethod, request.url?.path) {
            case ("PATCH", "/v1/auth/account"), ("GET", "/v1/auth/me"):
                return (try Self.emptyResponse(for: request, status: 200), Data())
            default:
                XCTFail("Unexpected auth request: \(request.httpMethod ?? "missing") \(request.url?.path ?? "missing")")
                throw URLError(.badServerResponse)
            }
        }

        do {
            _ = try await service.updateAccount(name: "Updated")
            XCTFail("account update must reject an empty JSON response")
        } catch APIClientError.emptyResponse { }
        XCTAssertEqual(service.currentUser, originalUser)

        do {
            try await service.restoreSession()
            XCTFail("session restore must reject an empty JSON response")
        } catch APIClientError.emptyResponse { }
        XCTAssertEqual(service.currentUser, originalUser)
        XCTAssertEqual(try tokenStore.read(), "session-token-json")
        MockURLProtocol.requestHandler = nil
    }

    func testAuthServicePreservesAPIErrorMapping() async throws {
        let service = try makeAuthService()
        MockURLProtocol.requestHandler = { request in
            (
                try Self.emptyResponse(for: request, status: 422),
                Data(#"{"code":"INVALID_BODY","message":"Server validation detail."}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        do {
            try await service.requestPasswordReset(email: "reader@example.com")
            XCTFail("Expected API error")
        } catch let error as APIClientError {
            XCTAssertEqual(error.errorCode?.rawValue, "INVALID_BODY")
            XCTAssertEqual(error.serverMessage, "Server validation detail.")
        }
    }
}
