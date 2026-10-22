import Foundation
import XCTest
@testable import Bookclub

extension AccountTests {
    func testAccountExportStatusUsesAuthenticatedNoStoreGetAndRestoresServerCooldown() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-1")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let expectedBody = Data(#"{"request":{"id":"10000000-0000-4000-8000-000000000001","format":"csv","status":"sent","requestedAt":"2026-10-21T10:00:00Z","nextAllowedAt":"2026-10-22T10:00:00Z","completedAt":"2026-10-21T10:00:02Z","failureCode":null}}"#.utf8)
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "GET")
            XCTAssertEqual(request.url?.path, "/v1/account/data-export")
            XCTAssertEqual(request.value(forHTTPHeaderField: "Authorization"), "Bearer session-1")
            let response = try XCTUnwrap(HTTPURLResponse(
                url: try XCTUnwrap(request.url),
                statusCode: 200,
                httpVersion: nil,
                headerFields: ["Cache-Control": "no-store"]
            ))
            return (response, expectedBody)
        }
        defer { MockURLProtocol.requestHandler = nil }

        let result = try await AccountExportService(client: authService.apiClient).getStatus()
        let request = try XCTUnwrap(result)

        XCTAssertEqual(request.status, "sent")
        XCTAssertEqual(request.format, "csv")
        XCTAssertEqual(request.nextAllowedDate, ISO8601DateFormatter().date(from: "2026-10-22T10:00:00Z"))
    }

    func testAccountExportPostHasOnlyFormatAndMutationId() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-1")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let mutationID = "10000000-0000-4000-8000-000000000002"
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/account/data-export")
            XCTAssertEqual(request.value(forHTTPHeaderField: "Authorization"), "Bearer session-1")
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: String])
            XCTAssertEqual(Set(json.keys), ["format", "clientMutationId"])
            XCTAssertEqual(json["format"], "json")
            XCTAssertEqual(json["clientMutationId"], mutationID)
            let response = try XCTUnwrap(HTTPURLResponse(
                url: try XCTUnwrap(request.url), statusCode: 200, httpVersion: nil, headerFields: nil
            ))
            return (response, Data(#"{"request":null}"#.utf8))
        }
        defer { MockURLProtocol.requestHandler = nil }

        let response = try await AccountExportService(client: authService.apiClient).request(
            format: "json",
            mutationID: mutationID
        )

        XCTAssertNil(response)
    }

    func testRestoredCooldownPreventsRequestsInEitherFormat() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-1")
        let authService = try makeAuthService(tokenStore: tokenStore)
        authService.currentUser = AuthUser(
            id: "reader-1",
            name: "A Reader",
            email: "reader@example.test",
            emailVerified: true,
            image: nil
        )
        let model = AccountTabViewModel(authService: authService)
        var postCount = 0
        MockURLProtocol.requestHandler = { request in
            if request.httpMethod == "POST" { postCount += 1 }
            else { XCTAssertEqual(request.httpMethod, "GET") }
            let response = try XCTUnwrap(HTTPURLResponse(
                url: try XCTUnwrap(request.url),
                statusCode: 200,
                httpVersion: nil,
                headerFields: ["Cache-Control": "no-store"]
            ))
            return (response, Data(#"{"request":{"id":"10000000-0000-4000-8000-000000000003","format":"csv","status":"sent","requestedAt":"2026-10-22T10:00:00Z","nextAllowedAt":"2999-01-01T00:00:00Z","completedAt":"2026-10-22T10:00:02Z","failureCode":null}}"#.utf8))
        }
        defer { MockURLProtocol.requestHandler = nil }

        await model.loadAccountExportStatus()
        model.requestAccountExport(format: "csv")
        model.requestAccountExport(format: "json")

        XCTAssertEqual(model.accountExportRequest?.status, "sent")
        XCTAssertEqual(model.accountExportRequest?.nextAllowedDate, ISO8601DateFormatter().date(from: "2999-01-01T00:00:00Z"))
        XCTAssertEqual(postCount, 0)
        XCTAssertFalse(model.isRequestingAccountExport)
    }

    func testSigningOutClearsRestoredExportStateWithoutAnUnauthenticatedReload() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-1")
        let authService = try makeAuthService(tokenStore: tokenStore)
        authService.currentUser = AuthUser(
            id: "reader-1",
            name: "A Reader",
            email: "reader@example.test",
            emailVerified: true,
            image: nil
        )
        let model = AccountTabViewModel(authService: authService)
        let expectedBody = Data(#"{"request":{"id":"10000000-0000-4000-8000-000000000004","format":"json","status":"sent","requestedAt":"2026-10-22T10:00:00Z","nextAllowedAt":"2026-10-23T10:00:00Z","completedAt":"2026-10-22T10:00:02Z","failureCode":null}}"#.utf8)
        var getCount = 0
        MockURLProtocol.requestHandler = { request in
            getCount += 1
            XCTAssertEqual(request.httpMethod, "GET")
            let response = try XCTUnwrap(HTTPURLResponse(
                url: try XCTUnwrap(request.url), statusCode: 200, httpVersion: nil, headerFields: nil
            ))
            return (response, expectedBody)
        }
        defer { MockURLProtocol.requestHandler = nil }

        await model.loadAccountExportStatus()
        XCTAssertEqual(model.accountExportRequest?.id, "10000000-0000-4000-8000-000000000004")

        authService.expireSessionForAuthentication()
        await model.loadAccountExportStatus()

        XCTAssertNil(model.accountExportRequest)
        XCTAssertEqual(getCount, 1)
    }
}
