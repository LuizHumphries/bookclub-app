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

    func testUnknownExpiredStatusFailsClosedUntilAnAuthoritativeRefresh() async throws {
        var getCount = 0
        let service = FakeAccountExportService(
            get: {
                getCount += 1
                if getCount == 1 {
                    return self.exportRequest(
                        id: "10000000-0000-4000-8000-000000000025",
                        status: "future_server_status",
                        nextAllowedAt: "2000-01-01T00:00:00Z"
                    )
                }
                return self.exportRequest(
                    id: "10000000-0000-4000-8000-000000000026",
                    status: "failed",
                    nextAllowedAt: "2000-01-01T00:00:00Z"
                )
            },
            request: { _, _ in
                self.exportRequest(
                    id: "10000000-0000-4000-8000-000000000027",
                    status: "sent",
                    nextAllowedAt: "2999-01-01T00:00:00Z"
                )
            }
        )
        let model = AccountTabViewModel(
            authService: try verifiedExportAuthService(),
            accountExportService: service
        )

        await model.loadAccountExportStatus()
        XCTAssertEqual(model.accountExportRequest?.status, "future_server_status")
        XCTAssertTrue(model.needsAccountExportStatusRefresh)

        // The request owner must fail closed even if a stale UI flag is cleared.
        model.needsAccountExportStatusRefresh = false
        model.requestAccountExport(format: "json")
        XCTAssertTrue(service.requestCalls.isEmpty)

        await model.loadAccountExportStatus()
        XCTAssertEqual(model.accountExportRequest?.status, "failed")
        XCTAssertFalse(model.needsAccountExportStatusRefresh)

        model.requestAccountExport(format: "json")
        await waitForExportIdle(model)
        XCTAssertEqual(service.requestCalls.count, 1)
        XCTAssertEqual(model.accountExportRequest?.status, "sent")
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

    func testFailedPostAndFailedReconciliationKeepOneAttemptUntilStatusRefreshSucceeds() async throws {
        var getCount = 0
        let requestFailedStatus = expectation(description: "ambiguous POST reconciliation finished")
        let service = FakeAccountExportService(
            get: {
                getCount += 1
                switch getCount {
                case 1: return nil
                case 2:
                    requestFailedStatus.fulfill()
                    throw URLError(.notConnectedToInternet)
                default:
                    return self.exportRequest(
                        id: "10000000-0000-4000-8000-000000000020",
                        status: "sent",
                        nextAllowedAt: "2999-01-01T00:00:00Z"
                    )
                }
            },
            request: { _, _ in throw URLError(.notConnectedToInternet) }
        )
        let model = AccountTabViewModel(
            authService: try verifiedExportAuthService(),
            accountExportService: service
        )

        await model.loadAccountExportStatus()
        model.requestAccountExport(format: "json")
        await fulfillment(of: [requestFailedStatus], timeout: 1)
        await waitForExportIdle(model)

        XCTAssertTrue(model.needsAccountExportStatusRefresh)
        XCTAssertEqual(service.requestCalls.count, 1)
        let firstMutationID = try XCTUnwrap(service.requestCalls.first?.mutationID)
        XCTAssertNotNil(UUID(uuidString: firstMutationID))

        model.requestAccountExport(format: "csv")
        XCTAssertEqual(service.requestCalls.count, 1, "an unresolved attempt must not create a new UUID")

        await model.loadAccountExportStatus()
        XCTAssertEqual(model.accountExportRequest?.id, "10000000-0000-4000-8000-000000000020")
        XCTAssertFalse(model.needsAccountExportStatusRefresh)
        XCTAssertEqual(service.requestCalls.map(\.mutationID), [firstMutationID])
    }

    func testInitialStatusFailureRequiresAStatusReadBeforeCreatingAnExport() async throws {
        var getCount = 0
        let requestFinished = expectation(description: "request sent after recovered status")
        let service = FakeAccountExportService(
            get: {
                getCount += 1
                if getCount == 1 { throw URLError(.notConnectedToInternet) }
                if getCount == 2 { return nil }
                return self.exportRequest(
                    id: "10000000-0000-4000-8000-000000000021",
                    status: "sent",
                    nextAllowedAt: "2999-01-01T00:00:00Z"
                )
            },
            request: { _, _ in
                requestFinished.fulfill()
                return self.exportRequest(
                    id: "10000000-0000-4000-8000-000000000021",
                    status: "sent",
                    nextAllowedAt: "2999-01-01T00:00:00Z"
                )
            }
        )
        let model = AccountTabViewModel(
            authService: try verifiedExportAuthService(),
            accountExportService: service
        )

        await model.loadAccountExportStatus()
        XCTAssertTrue(model.needsAccountExportStatusRefresh)
        model.requestAccountExport(format: "csv")
        XCTAssertTrue(service.requestCalls.isEmpty)

        await model.loadAccountExportStatus()
        XCTAssertFalse(model.needsAccountExportStatusRefresh)
        model.requestAccountExport(format: "csv")
        await fulfillment(of: [requestFinished], timeout: 1)
        await waitForExportIdle(model)

        XCTAssertEqual(service.requestCalls.count, 1)
        XCTAssertEqual(model.accountExportRequest?.status, "sent")
    }

    func testDelayedProcessingReadCannotOverwriteNewerSentPost() async throws {
        let oldReadStarted = expectation(description: "old status read started")
        let postFinished = expectation(description: "POST returned sent")
        let gate = ExportStatusGate()
        var getCount = 0
        let service = FakeAccountExportService(
            get: {
                getCount += 1
                if getCount == 1 { return nil }
                if getCount == 2 {
                    oldReadStarted.fulfill()
                    return await gate.wait()
                }
                return nil
            },
            request: { _, _ in
                postFinished.fulfill()
                return self.exportRequest(
                    id: "10000000-0000-4000-8000-000000000022",
                    status: "sent",
                    nextAllowedAt: "2999-01-01T00:00:00Z"
                )
            }
        )
        let model = AccountTabViewModel(
            authService: try verifiedExportAuthService(),
            accountExportService: service
        )

        await model.loadAccountExportStatus()
        let oldLoad = Task { await model.loadAccountExportStatus() }
        await fulfillment(of: [oldReadStarted], timeout: 1)
        model.requestAccountExport(format: "json")
        await fulfillment(of: [postFinished], timeout: 1)
        await waitForExportIdle(model)
        gate.resume(self.exportRequest(
            id: "10000000-0000-4000-8000-000000000023",
            status: "processing",
            nextAllowedAt: "2999-01-01T00:00:00Z"
        ))
        await oldLoad.value

        XCTAssertEqual(model.accountExportRequest?.id, "10000000-0000-4000-8000-000000000022")
        XCTAssertEqual(model.accountExportRequest?.status, "sent")
        XCTAssertFalse(model.needsAccountExportStatusRefresh)
    }

    func testManualStatusRefreshMovesProcessingToUnknownWithoutAnotherPost() async throws {
        var getCount = 0
        let service = FakeAccountExportService(
            get: {
                getCount += 1
                return self.exportRequest(
                    id: "10000000-0000-4000-8000-000000000024",
                    status: getCount == 1 ? "processing" : "delivery_unknown",
                    nextAllowedAt: "2999-01-01T00:00:00Z"
                )
            }
        )
        let model = AccountTabViewModel(
            authService: try verifiedExportAuthService(),
            accountExportService: service
        )

        await model.loadAccountExportStatus()
        XCTAssertTrue(model.needsAccountExportStatusRefresh)
        await model.loadAccountExportStatus()

        XCTAssertEqual(model.accountExportRequest?.status, "delivery_unknown")
        XCTAssertFalse(model.needsAccountExportStatusRefresh)
        XCTAssertTrue(service.requestCalls.isEmpty)
    }

    private func verifiedExportAuthService() throws -> AuthService {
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
        return authService
    }

    private func exportRequest(id: String, status: String, nextAllowedAt: String) -> AccountExportRequest {
        AccountExportRequest(
            id: id,
            format: "json",
            status: status,
            requestedAt: "2026-10-22T10:00:00Z",
            nextAllowedAt: nextAllowedAt,
            completedAt: status == "sent" ? "2026-10-22T10:00:02Z" : nil,
            failureCode: nil
        )
    }

    private func waitForExportIdle(_ model: AccountTabViewModel) async {
        for _ in 0..<100 where model.isRequestingAccountExport {
            await Task.yield()
        }
    }
}

@MainActor
private final class FakeAccountExportService: AccountExportServicing {
    typealias Get = () async throws -> AccountExportRequest?
    typealias Request = (String, String) async throws -> AccountExportRequest?

    var get: Get
    var requestHandler: Request
    private(set) var requestCalls: [(format: String, mutationID: String)] = []

    init(
        get: @escaping Get = { nil },
        request: @escaping Request = { _, _ in nil }
    ) {
        self.get = get
        self.requestHandler = request
    }

    func getStatus() async throws -> AccountExportRequest? {
        try await get()
    }

    func request(format: String, mutationID: String) async throws -> AccountExportRequest? {
        requestCalls.append((format, mutationID))
        return try await requestHandler(format, mutationID)
    }
}

@MainActor
private final class ExportStatusGate {
    private var continuation: CheckedContinuation<AccountExportRequest?, Never>?

    func wait() async -> AccountExportRequest? {
        await withCheckedContinuation { continuation = $0 }
    }

    func resume(_ request: AccountExportRequest?) {
        continuation?.resume(returning: request)
        continuation = nil
    }
}
