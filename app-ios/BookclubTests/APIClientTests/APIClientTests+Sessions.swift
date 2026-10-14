import Foundation
import XCTest
@testable import Bookclub

extension APIClientTests {
    func testAPIClientRejectsResponseCookiesAndScopesLegacyCookieCleanup() async throws {
        let baseURL = URL(string: "https://bookclub-api-staging.vercel.app")!
        let unrelatedURL = URL(string: "https://unrelated.example")!
        let storage = HTTPCookieStorage.shared
        let legacyCookie = try XCTUnwrap(HTTPCookie(properties: [
            .domain: baseURL.host!,
            .path: "/",
            .name: "legacy-session",
            .value: "remove-me"
        ]))
        let unrelatedCookie = try XCTUnwrap(HTTPCookie(properties: [
            .domain: unrelatedURL.host!,
            .path: "/",
            .name: "unrelated-session",
            .value: "keep-me"
        ]))
        storage.setCookie(legacyCookie)
        storage.setCookie(unrelatedCookie)
        defer {
            storage.deleteCookie(legacyCookie)
            storage.deleteCookie(unrelatedCookie)
            storage.cookies?.filter { $0.name == "response-session" }.forEach(storage.deleteCookie)
            MockURLProtocol.requestHandler = nil
        }

        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]
        sessionConfiguration.httpCookieStorage = storage
        sessionConfiguration.httpShouldSetCookies = true
        sessionConfiguration.httpCookieAcceptPolicy = .always
        let client = APIClient(
            baseURL: baseURL,
            session: URLSession(configuration: sessionConfiguration),
            tokenStore: InMemoryTokenStore()
        )

        XCTAssertFalse(
            storage.cookies(for: baseURL)?.contains { $0.name == "legacy-session" } == true
        )
        XCTAssertTrue(
            storage.cookies(for: unrelatedURL)?.contains { $0.name == "unrelated-session" } == true
        )

        var requestCount = 0
        var cookieHeaders: [String?] = []
        MockURLProtocol.requestHandler = { request in
            requestCount += 1
            cookieHeaders.append(request.value(forHTTPHeaderField: "Cookie"))
            let headers = requestCount == 1
                ? ["Set-Cookie": "response-session=must-not-leak; Path=/"]
                : nil
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: headers
                )),
                Data("true".utf8)
            )
        }

        _ = try await client.get(path: "v1/auth/me", response: Bool.self)
        _ = try await client.get(path: "v1/auth/me", response: Bool.self)

        XCTAssertEqual(requestCount, 2)
        XCTAssertTrue(cookieHeaders.allSatisfy { $0 == nil })
    }

    func testAPIClientDiscardsLateUnauthorizedResponseAfterSessionReplacement() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("old-session")
        let gate = InvitationAcceptanceGate()
        let responseStarted = expectation(description: "old response started")
        var invalidationCount = 0
        let invalidation = APIClientSessionInvalidation()
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://bookclub-api-staging.vercel.app",
            "APP_LINK_BASE_URL": "https://bookclub-api-staging.vercel.app"
        ])
        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]
        let client = APIClient(
            baseURL: configuration.apiBaseURL,
            session: URLSession(configuration: sessionConfiguration),
            tokenStore: tokenStore,
            sessionInvalidation: invalidation
        )
        invalidation.handler = { _ in invalidationCount += 1 }
        MockURLProtocol.asyncRequestHandler = { request in
            XCTAssertEqual(request.value(forHTTPHeaderField: "Authorization"), "Bearer old-session")
            responseStarted.fulfill()
            await gate.wait()
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 401,
                    httpVersion: nil,
                    headerFields: nil
                )),
                Data(#"{"code":"UNAUTHORIZED","message":"expired"}"#.utf8)
            )
        }
        defer {
            MockURLProtocol.asyncRequestHandler = nil
            MockURLProtocol.requestHandler = nil
        }

        let pending = Task {
            _ = try await client.get(
                path: "v1/auth/me",
                response: AuthUser.self,
                authenticated: true
            )
        }
        await fulfillment(of: [responseStarted], timeout: 1)
        try tokenStore.save("new-session")
        await gate.open()

        do {
            _ = try await pending.value
            XCTFail("A response from the old bearer must be cancelled")
        } catch is CancellationError {
            // Expected: the response is stale before 401 handling can run.
        }
        XCTAssertEqual(invalidationCount, 0)
        XCTAssertEqual(try tokenStore.read(), "new-session")
    }

    func testAPIClientDiscardsLateSuccessBeforeDecodingAfterSessionReplacement() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("old-session")
        let gate = InvitationAcceptanceGate()
        let responseStarted = expectation(description: "old response started")
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://bookclub-api-staging.vercel.app",
            "APP_LINK_BASE_URL": "https://bookclub-api-staging.vercel.app"
        ])
        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]
        let client = APIClient(
            baseURL: configuration.apiBaseURL,
            session: URLSession(configuration: sessionConfiguration),
            tokenStore: tokenStore
        )
        MockURLProtocol.asyncRequestHandler = { request in
            responseStarted.fulfill()
            await gate.wait()
            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                Data("this is deliberately not JSON".utf8)
            )
        }
        defer {
            MockURLProtocol.asyncRequestHandler = nil
            MockURLProtocol.requestHandler = nil
        }

        let pending = Task {
            _ = try await client.get(
                path: "v1/auth/me",
                response: AuthUser.self,
                authenticated: true
            )
        }
        await fulfillment(of: [responseStarted], timeout: 1)
        try tokenStore.save("new-session")
        await gate.open()

        do {
            _ = try await pending.value
            XCTFail("A success from the old bearer must be cancelled")
        } catch is CancellationError {
            // Expected: stale success is rejected before body decoding.
        } catch {
            XCTFail("Expected cancellation, got \(error)")
        }
    }
}
