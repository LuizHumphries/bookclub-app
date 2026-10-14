import Foundation
import XCTest
@testable import Bookclub

extension AuthTests {
    func testEmailVerificationTerminalAndConnectivityStatesGateRetry() async throws {
        let authService = try makeAuthService()
        let model = AccountViewModel(authService: authService)
        defer { MockURLProtocol.requestHandler = nil }

        for (token, code, expectedState) in [
            ("expired-token", "TOKEN_EXPIRED", AuthLinkResultState.terminalExpiredOrUsed),
            ("malformed-token", "INVALID_TOKEN", AuthLinkResultState.terminalMalformed)
        ] {
            MockURLProtocol.requestHandler = { request in
                let response = try Self.emptyResponse(for: request, status: 400)
                return (response, Data("{\"code\":\"\(code)\",\"message\":\"opaque\"}".utf8))
            }
            let operationID = model.replaceEmailVerification(token: token)
            await model.confirmEmailVerification(token: token, operationID: operationID)
            XCTAssertEqual(model.emailConfirmationResultState, expectedState)
            XCTAssertFalse(model.emailConfirmationResultState == .retryableConnectivity)
        }

        MockURLProtocol.requestHandler = { _ in
            throw URLError(.notConnectedToInternet)
        }
        let operationID = model.replaceEmailVerification(token: "offline-token")
        await model.confirmEmailVerification(token: "offline-token", operationID: operationID)
        XCTAssertEqual(model.emailConfirmationResultState, .retryableConnectivity)
    }

    func testValidVerificationLinkSucceedsForColdAndWarmSessions() async throws {
        for warmSession in [false, true] {
            let tokenStore = InMemoryTokenStore()
            let authService = try makeAuthService(tokenStore: tokenStore)
            if warmSession {
                try tokenStore.save("session-token-warm")
                authService.currentUser = AuthUser(
                    id: "user-warm",
                    name: "Reader",
                    email: "reader@example.com",
                    emailVerified: false,
                    image: nil
                )
            }

            MockURLProtocol.requestHandler = { request in
                switch request.url?.path {
                case "/v1/auth/email-verification/confirm":
                    XCTAssertNil(request.value(forHTTPHeaderField: "Authorization"))
                    return (try Self.emptyResponse(for: request, status: 204), Data())
                case "/v1/auth/me" where warmSession:
                    XCTAssertEqual(
                        request.value(forHTTPHeaderField: "Authorization"),
                        "Bearer session-token-warm"
                    )
                    return (
                        try Self.emptyResponse(for: request, status: 200),
                        Data(#"{"user":{"id":"user-warm","name":"Reader","email":"reader@example.com","emailVerified":true,"image":null}}"#.utf8)
                    )
                default:
                    XCTFail("Unexpected auth request: \(request.url?.path ?? "missing")")
                    throw URLError(.badServerResponse)
                }
            }
            let model = AccountViewModel(authService: authService)
            let operationID = model.replaceEmailVerification(token: "opaque-verification-token")
            await model.confirmEmailVerification(
                token: "opaque-verification-token",
                operationID: operationID
            )

            XCTAssertEqual(model.emailConfirmationResultState, .succeeded)
            XCTAssertTrue(model.emailConfirmationSucceeded)
            XCTAssertEqual(authService.isAuthenticated, warmSession)

            let duplicateOperationID = model.beginEmailVerification(token: "opaque-verification-token")
            XCTAssertEqual(duplicateOperationID, operationID)
            await model.confirmEmailVerification(
                token: "opaque-verification-token",
                operationID: duplicateOperationID
            )
            XCTAssertEqual(model.emailConfirmationResultState, .succeeded)
        }
        MockURLProtocol.requestHandler = nil
    }

    func testAuthLinkRetryAndRecoveryActionsExposeOnlyTheAllowedRoutes() {
        XCTAssertTrue(authLinkRetryIsAvailable(.retryableConnectivity))
        XCTAssertFalse(authLinkRetryIsAvailable(.terminalExpiredOrUsed))
        XCTAssertFalse(authLinkRetryIsAvailable(.terminalMalformed))
        XCTAssertFalse(authLinkRetryIsAvailable(.failed))
        XCTAssertTrue(authLinkNeedsRecovery(.terminalExpiredOrUsed))
        XCTAssertTrue(authLinkNeedsRecovery(.terminalMalformed))
        XCTAssertFalse(authLinkNeedsRecovery(.retryableConnectivity))
        XCTAssertEqual(
            accountRecoveryRoute(for: .verifyEmail(token: "opaque-token")),
            .verificationRecovery
        )
        XCTAssertEqual(
            accountRecoveryRoute(for: .passwordReset(token: "opaque-token")),
            .forgotPassword
        )
        XCTAssertEqual(authLinkBackRoute(), .signIn)
    }

    func testRegistrationAcceptedKeepsEmailAndClearsPasswordsWithoutSession() async throws {
        let tokenStore = InMemoryTokenStore()
        let service = try makeAuthService(tokenStore: tokenStore)
        MockURLProtocol.requestHandler = { request in
            (try Self.emptyResponse(for: request, status: 202), Data())
        }
        defer { MockURLProtocol.requestHandler = nil }
        let model = AccountViewModel(authService: service)
        model.name = "New Reader"
        model.email = "new@example.com"
        model.password = "provisional-password"
        model.confirmPassword = model.password
        let accepted = await model.createAccount()
        XCTAssertTrue(accepted)
        XCTAssertEqual(model.email, "new@example.com")
        XCTAssertEqual(model.password, "")
        XCTAssertEqual(model.confirmPassword, "")
        XCTAssertFalse(service.isAuthenticated)
        XCTAssertNil(try tokenStore.read())
    }

    func testUnverifiedSignInUsesDedicatedFlowOnlyForTheDecodedCode() async throws {
        let tokenStore = InMemoryTokenStore()
        let service = try makeAuthService(tokenStore: tokenStore)
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/auth/sign-in")
            XCTAssertNil(request.value(forHTTPHeaderField: "Authorization"))
            return (
                try Self.emptyResponse(for: request, status: 403),
                Data(#"{"code":"EMAIL_NOT_VERIFIED","message":"Please verify your email."}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        let model = AccountViewModel(authService: service)
        model.email = " Reader@Example.COM "
        model.password = "secret-password"

        let route = await model.signIn()

        XCTAssertEqual(route, .emailNotVerified)
        XCTAssertEqual(model.email, "reader@example.com")
        XCTAssertEqual(model.password, "")
        XCTAssertNil(try tokenStore.read())
        XCTAssertFalse(service.isAuthenticated)
        let copy = BookclubCopy(language: .portugueseBR)
        XCTAssertEqual(copy.emailNotVerifiedTitle, "Verifique seu e-mail")
        XCTAssertEqual(
            copy.emailNotVerifiedBody,
            "Você precisa verificar seu e-mail para acessar. Confira a mensagem enviada no cadastro ou solicite um novo link."
        )
        XCTAssertEqual(copy.resendVerificationAction, "Reenviar e-mail")
    }

    func testInvalidCredentialsAndOtherForbiddenSignInRemainOrdinaryFailures() async throws {
        for (status, code) in [(401, "INVALID_EMAIL_OR_PASSWORD"), (403, "FORBIDDEN")] {
            let tokenStore = InMemoryTokenStore()
            let service = try makeAuthService(tokenStore: tokenStore)
            MockURLProtocol.requestHandler = { request in
                (
                    try Self.emptyResponse(for: request, status: status),
                    Data("{\"code\":\"\(code)\",\"message\":\"Server wording is not product copy.\"}".utf8)
                )
            }
            defer { MockURLProtocol.requestHandler = nil }

            let model = AccountViewModel(authService: service)
            model.email = "reader@example.com"
            model.password = "secret-password"

            let route = await model.signIn()

            XCTAssertNil(route)
            XCTAssertFalse(model.validationMessage?.isEmpty ?? true)
            XCTAssertEqual(model.password, "secret-password")
            XCTAssertNil(try tokenStore.read())
            if status == 401 {
                XCTAssertEqual(
                    model.validationMessage,
                    BookclubCopy(language: .englishUS).invalidCredentials
                )
            }
        }
    }

    func testSignupAcceptedRetainsNormalizedEmailClearsPasswordsAndShowsNeutralCopy() async throws {
        let tokenStore = InMemoryTokenStore()
        let service = try makeAuthService(tokenStore: tokenStore)
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.url?.path, "/v1/auth/sign-up")
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: String])
            XCTAssertEqual(json["email"], "reader@example.com")
            return (try Self.emptyResponse(for: request, status: 202), Data())
        }
        defer { MockURLProtocol.requestHandler = nil }

        let model = AccountViewModel(authService: service)
        model.name = "Reader"
        model.email = " Reader@Example.COM "
        model.password = "secret-password"
        model.confirmPassword = "secret-password"

        let signupAccepted = await model.createAccount()
        XCTAssertTrue(signupAccepted)
        XCTAssertEqual(model.email, "reader@example.com")
        XCTAssertEqual(model.password, "")
        XCTAssertEqual(model.confirmPassword, "")
        XCTAssertNil(try tokenStore.read())
        XCTAssertEqual(
            BookclubCopy(language: .portugueseBR).signupPasswordSetupMessage(model.email),
            "Enviamos instruções para reader@example.com. Abra a mensagem para concluir seu cadastro."
        )
    }

    func testVerificationResendUsesPreservedEmailAndAcceptedCopy() async throws {
        let service = try makeAuthService()
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/auth/email-verification/resend")
            XCTAssertNil(request.value(forHTTPHeaderField: "Authorization"))
            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: String])
            XCTAssertEqual(json["email"], "reader@example.com")
            return (try Self.emptyResponse(for: request, status: 202), Data())
        }
        defer { MockURLProtocol.requestHandler = nil }

        let model = AccountViewModel(authService: service)
        model.email = " Reader@Example.COM "

        let resendAccepted = await model.resendEmailVerification(language: .portugueseBR)
        XCTAssertTrue(resendAccepted)
        XCTAssertEqual(model.infoMessage, "Solicitação enviada. Confira sua caixa de entrada e a pasta de spam.")
        XCTAssertEqual(model.resendCooldownSeconds, 60)
    }

    func testVerificationResendHonorsRetryAfter() async throws {
        let service = try makeAuthService()
        MockURLProtocol.requestHandler = { request in
            (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url), statusCode: 429,
                    httpVersion: nil, headerFields: ["Retry-After": "17"]
                )),
                Data(#"{"code":"TOO_MANY_REQUESTS","message":"Try later."}"#.utf8)
            )
        }
        defer { MockURLProtocol.requestHandler = nil }

        let model = AccountViewModel(authService: service)
        model.email = "reader@example.com"

        let resendAccepted = await model.resendEmailVerification()
        XCTAssertFalse(resendAccepted)
        XCTAssertEqual(model.resendCooldownSeconds, 17)
        XCTAssertEqual(model.validationMessage, BookclubCopy(language: .englishUS).apiErrorTooManyRequests)
    }

    func testSignupAndResendRequireTheContract202Status() async throws {
        let service = try makeAuthService()
        MockURLProtocol.requestHandler = { request in
            (try Self.emptyResponse(for: request, status: 204), Data())
        }
        defer { MockURLProtocol.requestHandler = nil }

        do {
            try await service.signUp(
                name: "Reader",
                email: "reader@example.com",
                password: "secret123",
                confirmPassword: "secret123"
            )
            XCTFail("sign-up must reject a non-202 success status")
        } catch APIClientError.invalidResponse {
            // The operation-specific 202 contract remains enforced.
        }

        do {
            _ = try await service.resendEmailVerification(email: "reader@example.com")
            XCTFail("resend must reject a non-202 success status")
        } catch APIClientError.invalidResponse {
            // The operation-specific 202 contract remains enforced.
        }
    }
}
