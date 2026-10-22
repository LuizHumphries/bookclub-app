import Foundation
import XCTest
@testable import Bookclub

extension AuthTests {
    func testAuthServiceCapturesTokenAndRestoresSession() async throws {
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://bookclub-api-staging.vercel.app",
            "APP_LINK_BASE_URL": "https://bookclub-api-staging.vercel.app"
        ])
        let tokenStore = InMemoryTokenStore()

        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]
        let session = URLSession(configuration: sessionConfiguration)
        let userJSON = Data("""
        {"user":{"id":"user-1","name":"Alex Reader","email":"reader@example.com","emailVerified":false,"image":null}}
        """.utf8)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/auth/sign-in")
            XCTAssertNil(request.value(forHTTPHeaderField: "Authorization"))

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(
                JSONSerialization.jsonObject(with: body) as? [String: Any]
            )
            XCTAssertEqual(json["email"] as? String, "reader@example.com")
            XCTAssertEqual(json["password"] as? String, "correct-horse")

            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: ["set-auth-token": "session-token-1"]
                )),
                userJSON
            )
        }

        let service = AuthService(
            configuration: configuration,
            session: session,
            tokenStore: tokenStore
        )
        let signedInUser = try await service.signIn(
            email: "reader@example.com",
            password: "correct-horse"
        )

        XCTAssertEqual(signedInUser.id, "user-1")
        XCTAssertEqual(try tokenStore.read(), "session-token-1")

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "GET")
            XCTAssertEqual(request.url?.path, "/v1/auth/me")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-1"
            )

            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                userJSON
            )
        }

        service.currentUser = nil
        try await service.restoreSession()
        XCTAssertEqual(service.currentUser?.email, "reader@example.com")

        MockURLProtocol.requestHandler = nil
    }

    func testActiveSceneRefetchesVerifiedAccountAfterExternalConfirmation() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-foreground-refresh")
        let service = try makeAuthService(tokenStore: tokenStore)
        service.currentUser = AuthUser(
            id: "user-1",
            name: "Alex Reader",
            email: "reader@example.com",
            emailVerified: false,
            image: nil
        )
        let requestCounter = RequestCounter()

        MockURLProtocol.asyncRequestHandler = { request in
            let requestNumber = await requestCounter.next()
            XCTAssertEqual(requestNumber, 1)
            XCTAssertEqual(request.httpMethod, "GET")
            XCTAssertEqual(request.url?.path, "/v1/auth/me")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-foreground-refresh"
            )
            XCTAssertEqual(request.cachePolicy, .reloadIgnoringLocalCacheData)
            return (
                try Self.emptyResponse(for: request, status: 200),
                Data(#"{"user":{"id":"user-1","name":"Alex Reader","email":"reader@example.com","emailVerified":true,"image":null}}"#.utf8)
            )
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        await AuthSessionLifecycle(authService: service).scenePhaseDidChange(
            to: .active,
            afterInitialRestore: true
        )

        let completedRequestCount = await requestCounter.count()
        XCTAssertEqual(completedRequestCount, 1)
        XCTAssertEqual(service.currentUser?.emailVerified, true)
        XCTAssertFalse(service.isRestoringSession)
    }

    func testSessionLifecycleDoesNotRefetchBeforeRestoreWhileInactiveOrSignedOut() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-no-refresh")
        let service = try makeAuthService(tokenStore: tokenStore)
        let lifecycle = AuthSessionLifecycle(authService: service)
        let requestCounter = RequestCounter()

        MockURLProtocol.asyncRequestHandler = { request in
            _ = await requestCounter.next()
            return (try Self.emptyResponse(for: request, status: 500), Data())
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        service.currentUser = AuthUser(
            id: "user-1",
            name: "Alex Reader",
            email: "reader@example.com",
            emailVerified: false,
            image: nil
        )
        await lifecycle.scenePhaseDidChange(to: .inactive, afterInitialRestore: true)
        await lifecycle.scenePhaseDidChange(to: .active, afterInitialRestore: false)
        service.currentUser = nil
        await lifecycle.scenePhaseDidChange(to: .active, afterInitialRestore: true)

        let completedRequestCount = await requestCounter.count()
        XCTAssertEqual(completedRequestCount, 0)
    }

    func testActiveSceneClearsAnExpiredSessionDuringTheRefetch() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("expired-foreground-token")
        let service = try makeAuthService(tokenStore: tokenStore)
        service.currentUser = AuthUser(
            id: "user-1",
            name: "Alex Reader",
            email: "reader@example.com",
            emailVerified: false,
            image: nil
        )

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.url?.path, "/v1/auth/me")
            return (
                try Self.emptyResponse(for: request, status: 401),
                Data(#"{"code":"UNAUTHORIZED","message":"Session expired."}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        await AuthSessionLifecycle(authService: service).scenePhaseDidChange(
            to: .active,
            afterInitialRestore: true
        )

        XCTAssertNil(service.currentUser)
        XCTAssertNil(try tokenStore.read())
    }

    func testNewestSessionRefetchWinsWhenAnOlderResponseArrivesLast() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-overlapping-refresh")
        let service = try makeAuthService(tokenStore: tokenStore)
        service.currentUser = AuthUser(
            id: "user-1",
            name: "Alex Reader",
            email: "reader@example.com",
            emailVerified: false,
            image: nil
        )
        let requestCounter = RequestCounter()
        let firstRequestGate = InvitationAcceptanceGate()
        let firstRequestStarted = expectation(description: "older session refresh started")

        MockURLProtocol.asyncRequestHandler = { request in
            let requestNumber = await requestCounter.next()
            if requestNumber == 1 {
                firstRequestStarted.fulfill()
                await firstRequestGate.wait()
            }
            let isVerified = requestNumber > 1
            return (
                try Self.emptyResponse(for: request, status: 200),
                Data("""
                {"user":{"id":"user-1","name":"Alex Reader","email":"reader@example.com","emailVerified":\(isVerified),"image":null}}
                """.utf8)
            )
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let olderRefresh = Task { try await service.refreshCurrentUser() }
        await fulfillment(of: [firstRequestStarted], timeout: 1)
        try await service.refreshCurrentUser()
        await firstRequestGate.open()
        try await olderRefresh.value

        let completedRequestCount = await requestCounter.count()
        XCTAssertEqual(completedRequestCount, 2)
        XCTAssertEqual(service.currentUser?.emailVerified, true)
    }

    func testAuthServiceCreatesAccountWithStagingContract() async throws {
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://bookclub-api-staging.vercel.app",
            "APP_LINK_BASE_URL": "https://bookclub-api-staging.vercel.app"
        ])
        let tokenStore = InMemoryTokenStore()
        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]
        let session = URLSession(configuration: sessionConfiguration)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/auth/sign-up")
            XCTAssertNil(request.value(forHTTPHeaderField: "Authorization"))

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(
                JSONSerialization.jsonObject(with: body) as? [String: Any]
            )
            XCTAssertEqual(json["name"] as? String, "New Reader")
            XCTAssertEqual(json["email"] as? String, "new@example.com")
            XCTAssertEqual(json["password"] as? String, "correct-horse")
            XCTAssertEqual(json["confirmPassword"] as? String, "correct-horse")
            XCTAssertEqual(json["acceptedTerms"] as? Bool, true)
            XCTAssertEqual(json["acceptedTermsVersion"] as? String, String(repeating: "a", count: 64))
            XCTAssertEqual(json["termsSource"] as? String, "ios")
            XCTAssertEqual(json["termsLocale"] as? String, "en-US")

            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 202,
                    httpVersion: nil,
                    headerFields: nil
                )),
                Data()
            )
        }

        let service = AuthService(
            configuration: configuration,
            session: session,
            tokenStore: tokenStore
        )
        try await service.signUp(
            name: "New Reader",
            email: "new@example.com",
            password: "correct-horse",
            confirmPassword: "correct-horse",
            acceptedTermsVersion: String(repeating: "a", count: 64),
            termsLocale: .englishUS
        )

        XCTAssertNil(service.currentUser)
        XCTAssertFalse(service.isAuthenticated)
        XCTAssertNil(try tokenStore.read())
        MockURLProtocol.requestHandler = nil
    }

    func testCurrentTermsPolicyRequiresLocalizedVersionedDocumentLink() async throws {
        let service = try makeAuthService()
        let version = String(repeating: "b", count: 64)
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "GET")
            XCTAssertEqual(request.url?.path, "/v1/auth/terms")
            let body = try JSONSerialization.data(withJSONObject: [
                "version": version,
                "documentSha256": version,
                "effectiveDate": "2026-10-22",
                "url": "https://bookclub.example/terms/en?version=\(String(repeating: "c", count: 64))",
            ])
            return (try Self.emptyResponse(for: request, status: 200), body)
        }
        defer { MockURLProtocol.requestHandler = nil }

        do {
            _ = try await service.currentTermsPolicy(language: .englishUS)
            XCTFail("Expected a document URL with a mismatched version to be rejected")
        } catch {
            XCTAssertTrue(error is APIClientError)
        }
    }

    func testCurrentTermsPolicyAcceptsAnHTTPSDocumentFromAnHTTPSAPI() async throws {
        let service = try makeAuthService()
        let version = String(repeating: "d", count: 64)
        MockURLProtocol.requestHandler = { request in
            let body = try JSONSerialization.data(withJSONObject: [
                "version": version,
                "documentSha256": version,
                "effectiveDate": "2026-10-22",
                "url": "https://bookclub-api-staging.vercel.app/terms/en?version=\(version)",
            ])
            return (try Self.emptyResponse(for: request, status: 200), body)
        }
        defer { MockURLProtocol.requestHandler = nil }

        let policy = try await service.currentTermsPolicy(language: .englishUS)

        XCTAssertEqual(policy.version, version)
        XCTAssertEqual(policy.url.scheme, "https")
    }

    func testCurrentTermsPolicyRejectsHTTPDocumentFromAnHTTPSAPI() async throws {
        let service = try makeAuthService()
        let version = String(repeating: "e", count: 64)
        MockURLProtocol.requestHandler = { request in
            let body = try JSONSerialization.data(withJSONObject: [
                "version": version,
                "documentSha256": version,
                "effectiveDate": "2026-10-22",
                "url": "http://bookclub-api-staging.vercel.app/terms/en?version=\(version)",
            ])
            return (try Self.emptyResponse(for: request, status: 200), body)
        }
        defer { MockURLProtocol.requestHandler = nil }

        do {
            _ = try await service.currentTermsPolicy(language: .englishUS)
            XCTFail("An HTTPS API must not publish a cleartext Terms document")
        } catch {
            XCTAssertTrue(error is APIClientError)
        }
    }

    #if DEBUG
    func testCurrentTermsPolicyAllowsHTTPDocumentOnLocalDebugOrigin() async throws {
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "http://localhost:3000",
            "APP_LINK_BASE_URL": "https://bookclub-api-staging.vercel.app",
        ])
        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]
        let service = AuthService(
            configuration: configuration,
            session: URLSession(configuration: sessionConfiguration),
            tokenStore: InMemoryTokenStore()
        )
        let version = String(repeating: "f", count: 64)
        MockURLProtocol.requestHandler = { request in
            let body = try JSONSerialization.data(withJSONObject: [
                "version": version,
                "documentSha256": version,
                "effectiveDate": "2026-10-22",
                "url": "http://localhost:3000/terms/en?version=\(version)",
            ])
            return (try Self.emptyResponse(for: request, status: 200), body)
        }
        defer { MockURLProtocol.requestHandler = nil }

        let policy = try await service.currentTermsPolicy(language: .englishUS)

        XCTAssertEqual(policy.version, version)
        XCTAssertEqual(policy.url.scheme, "http")
        XCTAssertEqual(policy.url.host, "localhost")
        XCTAssertEqual(policy.url.port, 3000)
    }
    #endif

    func testAuthServicePatchesNameAndImageAndRefreshesTheUser() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-3")
        let service = try makeAuthService(tokenStore: tokenStore)
        let userJSON = Data(#"{"user":{"id":"user-3","name":"New Name","email":"reader@example.com","emailVerified":true,"image":"data:image/jpeg;base64,abc"}}"#.utf8)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "PATCH")
            XCTAssertEqual(request.url?.path, "/v1/auth/account")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-3"
            )

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            XCTAssertEqual(json["name"] as? String, "New Name")
            XCTAssertEqual(json["image"] as? String, "data:image/jpeg;base64,abc")

            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                userJSON
            )
        }

        let user = try await service.updateAccount(
            name: "New Name",
            image: .some("data:image/jpeg;base64,abc")
        )

        XCTAssertEqual(user.name, "New Name")
        XCTAssertEqual(service.currentUser?.image, "data:image/jpeg;base64,abc")
        MockURLProtocol.requestHandler = nil
    }

    func testAuthServiceConfirmsEmailWithTokenOnly() async throws {
        let service = try makeAuthService()

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/auth/email-verification/confirm")
            XCTAssertNil(request.value(forHTTPHeaderField: "Authorization"))

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(
                JSONSerialization.jsonObject(with: body) as? [String: String]
            )
            XCTAssertEqual(json["token"], "verification-token")
            return (try Self.emptyResponse(for: request, status: 204), Data())
        }

        try await service.confirmEmailVerification(token: "verification-token")
        MockURLProtocol.requestHandler = nil
    }

    func testAuthServiceAcceptsContractStatusesForRecoveryMutations() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-recovery")
        let service = try makeAuthService(tokenStore: tokenStore)
        service.currentUser = AuthUser(
            id: "user-recovery",
            name: "Reader",
            email: "reader@example.com",
            emailVerified: false,
            image: nil
        )

        MockURLProtocol.requestHandler = { request in
            switch request.url?.path {
            case "/v1/auth/password-reset", "/v1/auth/email-verification":
                return (try Self.emptyResponse(for: request, status: 202), Data())
            case "/v1/auth/password-reset/confirm":
                return (try Self.emptyResponse(for: request, status: 204), Data())
            default:
                XCTFail("Unexpected auth request: \(request.url?.path ?? "missing")")
                throw URLError(.badServerResponse)
            }
        }
        defer { MockURLProtocol.requestHandler = nil }

        try await service.requestPasswordReset(email: "reader@example.com")
        try await service.requestEmailVerification()
        try await service.resetPassword(
            token: "reset-token",
            newPassword: "new-password",
            confirmPassword: "new-password"
        )

        XCTAssertNil(service.currentUser)
        XCTAssertNil(try tokenStore.read())
    }
}
