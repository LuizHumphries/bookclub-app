import Foundation
import XCTest
@testable import Bookclub

extension AuthTests {
    func testSignInValidationRequiresEmailAndPassword() {
        let model = AccountViewModel()

        XCTAssertFalse(model.validateSignIn())
        XCTAssertEqual(model.validationMessage, "Enter a valid email, like you@example.com.")
        XCTAssertEqual(model.invalidField, .email)

        model.email = "reader@example.com"
        XCTAssertFalse(model.validateSignIn())
        XCTAssertEqual(model.validationMessage, "Enter your password.")
        XCTAssertEqual(model.invalidField, .password)

        model.password = "correct-horse"
        XCTAssertTrue(model.validateSignIn())
        XCTAssertNil(model.validationMessage)
        XCTAssertNil(model.invalidField)
    }

    func testLeavingScreenClearsConfirmationAndMasksCarriedPassword() {
        let model = AccountViewModel()
        model.email = "reader@example.com"
        model.password = "correct-horse"
        model.isPasswordRevealed = true
        model.infoMessage = "Request sent. Check your inbox and spam folder."

        model.leaveScreen()

        XCTAssertNil(model.infoMessage)
        XCTAssertFalse(model.isPasswordRevealed)
        XCTAssertEqual(model.email, "reader@example.com")
        XCTAssertEqual(model.password, "correct-horse")
    }

    func testAuthLinkHandoffMasksRevealedPasswordAfterReset() {
        let model = AccountViewModel()
        model.email = "reader@example.com"
        model.isPasswordRevealed = true
        model.resetPasswordSucceeded = true

        model.finishAuthLinkHandoff()

        XCTAssertFalse(model.isPasswordRevealed)
        XCTAssertEqual(model.email, "reader@example.com")
    }

    func testCreateAccountValidationChecksMatchingPassword() {
        let model = AccountViewModel()
        model.name = "Alex Reader"
        model.email = "reader@example.com"
        model.password = "correct-horse"
        model.confirmPassword = "different-password"

        XCTAssertFalse(model.validateCreateAccount())
        XCTAssertEqual(model.validationMessage, "The passwords don't match.")
        XCTAssertEqual(model.invalidField, .confirmPassword)

        model.confirmPassword = model.password
        XCTAssertTrue(model.validateCreateAccount())
    }

    func testPasswordResetRequestsLinkAndUsesNonEnumeratingSuccessMessage() async throws {
        let authService = try makeAuthService()
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/auth/password-reset")
            XCTAssertNil(request.value(forHTTPHeaderField: "Authorization"))

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(
                JSONSerialization.jsonObject(with: body) as? [String: String]
            )
            XCTAssertEqual(json["email"], "reader@example.com")

            return (try Self.emptyResponse(for: request, status: 202), Data())
        }
        defer { MockURLProtocol.requestHandler = nil }

        let model = AccountViewModel(authService: authService)
        model.email = " Reader@Example.COM "

        let resetRequested = await model.requestPasswordReset()
        XCTAssertTrue(resetRequested)
        XCTAssertEqual(
            model.infoMessage,
            "If an account exists for this address, a reset link is on its way."
        )
        XCTAssertFalse(model.isSubmitting)
    }

    func testAbandonedPasswordResetAndResendDoNotPublishAfterLeavingScreen() async throws {
        let authService = try makeAuthService()
        MockURLProtocol.requestHandler = { request in
            Thread.sleep(forTimeInterval: 0.4)
            return (try Self.emptyResponse(for: request, status: 202), Data())
        }
        defer { MockURLProtocol.requestHandler = nil }

        let model = AccountViewModel(authService: authService)
        model.email = "reader@example.com"

        let reset = Task { await model.requestPasswordReset() }
        try await Task.sleep(nanoseconds: 100_000_000)
        XCTAssertTrue(model.isSubmitting)
        model.leaveScreen()
        XCTAssertFalse(model.isSubmitting)
        _ = await reset.value
        XCTAssertNil(model.infoMessage)
        XCTAssertNil(model.validationMessage)
        XCTAssertFalse(model.isSubmitting)

        let resend = Task { await model.resendEmailVerification() }
        try await Task.sleep(nanoseconds: 100_000_000)
        XCTAssertTrue(model.isResendingEmail)
        model.leaveScreen()
        XCTAssertFalse(model.isResendingEmail)
        _ = await resend.value
        XCTAssertNil(model.infoMessage)
        XCTAssertEqual(model.resendCooldownSeconds, 0)
    }

    func testDisappearKeepsAuthLinkNoticeButExplicitLeaveClearsIt() {
        let model = AccountViewModel()
        model.stageRetainedNotice("Email verified.")
        model.screenDidDisappear()
        XCTAssertEqual(model.infoMessage, "Email verified.")
        model.leaveScreen()
        XCTAssertNil(model.infoMessage)
    }

    func testScreenDisappearMasksRevealedPasswordWithoutClearingTypedValue() {
        let model = AccountViewModel()
        model.password = "typed-secret"
        model.isPasswordRevealed = true
        // Native back from Create Account only fires onDisappear.
        model.screenDidDisappear()
        XCTAssertFalse(model.isPasswordRevealed)
        XCTAssertEqual(model.password, "typed-secret")
    }

    func testPasswordResetFailureProjectsLocalizedActionableNoticeAndStopsSubmitting() async throws {
        let authService = try makeAuthService()
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/auth/password-reset")
            let response = try XCTUnwrap(
                HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 429,
                    httpVersion: nil,
                    headerFields: ["Content-Type": "application/json"]
                )
            )
            let body = try JSONSerialization.data(
                withJSONObject: [
                    "code": "TOO_MANY_REQUESTS",
                    "message": "Try again later."
                ]
            )
            return (response, body)
        }
        defer { MockURLProtocol.requestHandler = nil }

        let model = AccountViewModel(authService: authService)
        model.email = "reader@example.com"

        let requested = await model.requestPasswordReset(language: .portugueseBR)
        XCTAssertFalse(requested)
        XCTAssertEqual(
            model.validationMessage,
            BookclubCopy(language: .portugueseBR).apiErrorTooManyRequests
        )
        XCTAssertNil(model.invalidField)
        XCTAssertFalse(model.isSubmitting)
    }

    func testPasswordResetSameTokenReplacementStartsFreshLifetime() {
        let model = AccountViewModel()
        let firstGeneration = model.beginPasswordReset(token: "same-token")
        model.password = "password-a"
        model.confirmPassword = "password-a"
        model.resetPasswordSucceeded = true
        model.infoMessage = BookclubCopy(language: .englishUS).resetPasswordSuccess

        let replacementGeneration = model.replacePasswordReset(token: "same-token")

        XCTAssertNotEqual(replacementGeneration, firstGeneration)
        XCTAssertEqual(model.password, "")
        XCTAssertEqual(model.confirmPassword, "")
        XCTAssertFalse(model.resetPasswordSucceeded)
        XCTAssertNil(model.infoMessage)
        XCTAssertEqual(
            model.passwordResetRequestID(for: "same-token"),
            replacementGeneration
        )

        // The view task is only an idempotent ensure for the already-staged link.
        model.password = "password-b"
        XCTAssertEqual(model.beginPasswordReset(token: "same-token"), replacementGeneration)
        XCTAssertEqual(model.password, "password-b")
    }

    func testPasswordResetIgnoresResultAfterTheResetScreenIsReplaced() async throws {
        let gateA = InvitationAcceptanceGate()
        let gateB = InvitationAcceptanceGate()
        let requestAStarted = expectation(description: "password reset A started")
        let requestBStarted = expectation(description: "password reset B started")
        let authService = try makeAuthService()

        MockURLProtocol.asyncRequestHandler = { request in
            XCTAssertEqual(request.url?.path, "/v1/auth/password-reset/confirm")
            let body = try XCTUnwrap(
                MockURLProtocol.bodyData(for: request)
                    .flatMap { try? JSONSerialization.jsonObject(with: $0) as? [String: Any] }
            )
            let token = try XCTUnwrap(body["token"] as? String)
            switch token {
            case "token-a":
                requestAStarted.fulfill()
                await gateA.wait()
            case "token-b":
                requestBStarted.fulfill()
                await gateB.wait()
            default:
                XCTFail("Unexpected reset token")
            }
            return (try Self.emptyResponse(for: request, status: 204), Data())
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let model = AccountViewModel(authService: authService)
        let operationA = model.beginPasswordReset(token: "token-a")
        model.password = "password-a"
        model.confirmPassword = "password-a"
        let taskA = Task {
            await model.resetPassword(
                token: "token-a",
                language: .englishUS,
                operationID: operationA
            )
        }

        await fulfillment(of: [requestAStarted], timeout: 1)
        XCTAssertTrue(model.isResettingPassword)

        // A new deep link replaces the screen while A is still in flight.
        let operationB = model.beginPasswordReset(token: "token-b")
        model.password = "password-b"
        model.confirmPassword = "password-b"
        let taskB = Task {
            await model.resetPassword(
                token: "token-b",
                language: .englishUS,
                operationID: operationB
            )
        }

        await fulfillment(of: [requestBStarted], timeout: 1)
        XCTAssertTrue(model.isResettingPassword)
        XCTAssertEqual(model.password, "password-b")
        XCTAssertEqual(model.confirmPassword, "password-b")

        await gateA.open()
        let staleResult = await taskA.value
        XCTAssertFalse(staleResult)
        XCTAssertEqual(model.password, "password-b")
        XCTAssertEqual(model.confirmPassword, "password-b")
        XCTAssertFalse(model.resetPasswordSucceeded)
        XCTAssertNil(model.validationMessage)
        XCTAssertNil(model.infoMessage)
        XCTAssertTrue(model.isResettingPassword)

        await gateB.open()
        let currentResult = await taskB.value
        XCTAssertTrue(currentResult)
        XCTAssertEqual(model.password, "")
        XCTAssertEqual(model.confirmPassword, "")
        XCTAssertTrue(model.resetPasswordSucceeded)
        XCTAssertEqual(model.infoMessage, BookclubCopy(language: .englishUS).resetPasswordSuccess)
        XCTAssertFalse(model.isResettingPassword)
    }

    func testPasswordMinimumLengthIsEightForSignUp() {
        let model = AccountViewModel()
        model.name = "Reader"
        model.email = "reader@example.com"
        model.password = "1234567"
        model.confirmPassword = "1234567"
        XCTAssertFalse(model.validateCreateAccount())
        XCTAssertEqual(model.invalidField, .password)
        XCTAssertEqual(model.validationMessage, BookclubCopy(language: .englishUS).passwordTooShort)

        model.password = "12345678"
        model.confirmPassword = "12345678"
        XCTAssertTrue(model.validateCreateAccount())
    }

    func testEditingAFieldClearsOnlyItsOwnError() {
        let model = AccountViewModel()

        XCTAssertFalse(model.validateSignIn())
        XCTAssertEqual(model.invalidField, .email)

        // A different field being edited must not wipe the message the reader
        // still needs to see.
        model.fieldDidChange(.password)
        XCTAssertEqual(model.invalidField, .email)

        model.fieldDidChange(.email)
        XCTAssertNil(model.invalidField)
        XCTAssertNil(model.validationMessage)
    }
}
