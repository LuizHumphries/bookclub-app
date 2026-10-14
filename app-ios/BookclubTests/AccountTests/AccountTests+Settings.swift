import Foundation
import UIKit
import XCTest
@testable import Bookclub

extension AccountTests {
    func testLanguageMapsFromRegion() {
        XCTAssertEqual(AppLanguage.forRegion("BR"), .portugueseBR)
        XCTAssertEqual(AppLanguage.forRegion("br"), .portugueseBR)
        XCTAssertEqual(AppLanguage.forRegion("US"), .englishUS)
        XCTAssertEqual(AppLanguage.forRegion("PT"), .englishUS)
        XCTAssertEqual(AppLanguage.forRegion(nil), .englishUS)
    }

    func testSettingsAdoptsLanguageFromResolvedRegion() async {
        let settings = makeSettings(region: "BR")
        await settings.refreshLanguage()

        XCTAssertEqual(settings.language, .portugueseBR)
    }

    func testSettingsFallsBackToEnglishWhenRegionIsUnknown() async {
        let settings = makeSettings(region: nil)
        await settings.refreshLanguage()

        XCTAssertEqual(settings.language, .englishUS)
    }

    func testChosenLanguageSurvivesTheRegionRefresh() async {
        let defaults = makeDefaults()
        let settings = makeSettings(region: "BR", defaults: defaults)

        settings.setLanguage(.englishUS)
        await settings.refreshLanguage()

        XCTAssertEqual(settings.language, .englishUS)
        XCTAssertEqual(makeSettings(region: "BR", defaults: defaults).language, .englishUS)
    }

    func testThemeDefaultsToLightAndIsRemembered() {
        let defaults = makeDefaults()
        let settings = makeSettings(region: "US", defaults: defaults)
        XCTAssertEqual(settings.theme, .light)

        settings.theme = .dark

        XCTAssertEqual(makeSettings(region: "US", defaults: defaults).theme, .dark)
    }

    func testProfileImageIsStoredSquareAndCanBeCleared() throws {
        let directory = FileManager.default.temporaryDirectory
            .appendingPathComponent(UUID().uuidString)
        let settings = makeSettings(
            region: "US",
            profileImages: ProfileImageStore(directory: directory)
        )
        defer { try? FileManager.default.removeItem(at: directory) }

        try settings.setProfileImage(XCTUnwrap(makeImageData(width: 400, height: 200)))

        let stored = try XCTUnwrap(settings.profileImage)
        XCTAssertEqual(stored.size.width, stored.size.height)

        settings.clearProfileImage()
        XCTAssertNil(settings.profileImage)
    }

    func testProfileImageReferenceIsCompactAndPortable() throws {
        let settings = makeSettings(region: "US")
        let reference = try settings.profileImageReference(
            XCTUnwrap(makeImageData(width: 400, height: 200))
        )

        XCTAssertTrue(reference.hasPrefix("data:image/jpeg;base64,"))
        XCTAssertLessThanOrEqual(reference.utf8.count, 1_900)
        XCTAssertNotNil(reference.bookclubImage)
    }

    func testClubImageReferencePreservesOriginalPNGBytesAndDimensions() throws {
        let settings = makeSettings(region: "US")
        let original = try XCTUnwrap(makeImageData(width: 400, height: 200))
        let reference = try settings.imageReference(original)

        XCTAssertTrue(reference.hasPrefix("data:image/png;base64,"))
        let encoded = String(reference.drop(while: { $0 != "," }).dropFirst())
        XCTAssertEqual(Data(base64Encoded: encoded), original)
        let sourceImage = try XCTUnwrap(UIImage(data: original))
        let decoded = try XCTUnwrap(reference.bookclubImage)
        XCTAssertEqual(decoded.cgImage?.width, sourceImage.cgImage?.width)
        XCTAssertEqual(decoded.cgImage?.height, sourceImage.cgImage?.height)
    }

    func testClubImageReferenceRejectsPayloadLargerThanThreeMegabytes() throws {
        let settings = makeSettings(region: "US")
        let oversized = Data(repeating: 0, count: 3_000_001)

        XCTAssertThrowsError(try settings.imageReference(oversized)) { error in
            guard case ProfileImageError.tooLarge = error else {
                return XCTFail("Expected ProfileImageError.tooLarge, got \(error)")
            }
        }
    }

    func testAppIconMapsBackFromItsAlternateName() {
        XCTAssertEqual(AppIcon.forAlternateName(nil), .nooklingA1)
        XCTAssertEqual(AppIcon.forAlternateName("AppIconA2"), .nooklingA2)
        XCTAssertEqual(AppIcon.forAlternateName("AppIconA3"), .nooklingA3)
        XCTAssertEqual(AppIcon.forAlternateName("AppIconA4"), .nooklingA4)
        XCTAssertEqual(AppIcon.forAlternateName("AppIconA5"), .nooklingA5)
        XCTAssertEqual(AppIcon.forAlternateName("AppIconA6"), .nooklingA6)
        XCTAssertEqual(AppIcon.forAlternateName("Something else"), .nooklingA1)
    }

    func testSignOutEndsThisSessionAndClearsTheDevice() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-1")
        let service = try makeAuthService(tokenStore: tokenStore)
        service.currentUser = AuthUser(
            id: "user-1",
            name: "Alex Reader",
            email: "reader@example.com",
            emailVerified: true,
            image: nil
        )

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/auth/sign-out")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-1"
            )

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(
                JSONSerialization.jsonObject(with: body) as? [String: String]
            )
            XCTAssertEqual(json["session"], "this")

            return (try Self.emptyResponse(for: request, status: 200), Data())
        }

        try await service.signOut()

        XCTAssertNil(service.currentUser)
        XCTAssertNil(try tokenStore.read())
        MockURLProtocol.requestHandler = nil
    }

    func testSignOutStillClearsTheDeviceWhenTheSessionIsAlreadyGone() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("expired-token")
        let service = try makeAuthService(tokenStore: tokenStore)

        MockURLProtocol.requestHandler = { request in
            (
                try Self.emptyResponse(for: request, status: 401),
                Data(#"{"code":"UNAUTHORIZED","message":"Session expired."}"#.utf8)
            )
        }

        // Refusing to sign out because the server already did would strand the reader
        // on a screen no request can serve.
        try await service.signOut()

        XCTAssertNil(service.currentUser)
        XCTAssertNil(try tokenStore.read())
        MockURLProtocol.requestHandler = nil
    }

    func testDeleteAccountSendsThePasswordAndClearsTheSession() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-1")
        let service = try makeAuthService(tokenStore: tokenStore)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "DELETE")
            XCTAssertEqual(request.url?.path, "/v1/auth/account")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-1"
            )

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(
                JSONSerialization.jsonObject(with: body) as? [String: String]
            )
            XCTAssertEqual(json["password"], "correct-horse")

            return (try Self.emptyResponse(for: request, status: 204), Data())
        }

        try await service.deleteAccount(password: "correct-horse")

        XCTAssertNil(service.currentUser)
        XCTAssertNil(try tokenStore.read())
        MockURLProtocol.requestHandler = nil
    }

    func testDeleteAccountExplainsAWrongPasswordInsteadOfEchoingTheServer() async throws {
        let model = AccountTabViewModel(authService: try makeAuthService())
        model.startDelete()
        model.deletePassword = "wrong-password"

        MockURLProtocol.requestHandler = { request in
            (
                try Self.emptyResponse(for: request, status: 401),
                Data(#"{"code":"INVALID_PASSWORD","message":"invalid password"}"#.utf8)
            )
        }

        await model.deleteAccount(language: .portugueseBR)

        XCTAssertEqual(model.deleteErrorMessage, "Essa senha não confere.")
        // The sheet stays open so the reader can correct the password in place.
        XCTAssertTrue(model.isConfirmingDelete)
        MockURLProtocol.requestHandler = nil
    }

    func testDeleteAccountExplainsClubOwnershipBeforeItCanProceed() async throws {
        let model = AccountTabViewModel(authService: try makeAuthService())
        model.deletePassword = "correct-horse"

        MockURLProtocol.requestHandler = { request in
            (
                try Self.emptyResponse(for: request, status: 409),
                Data(#"{"code":"OWNERSHIP_TRANSFER_REQUIRED","message":"transfer required"}"#.utf8)
            )
        }

        await model.deleteAccount()

        XCTAssertEqual(
            model.deleteErrorMessage,
            "You still own a club. Hand it to another member or delete the club first."
        )
        MockURLProtocol.requestHandler = nil
    }

    func testDeleteAccountRefusesAnEmptyPasswordWithoutCallingTheServer() async {
        let model = AccountTabViewModel()
        MockURLProtocol.requestHandler = { _ in
            XCTFail("An empty password must never reach the network.")
            throw URLError(.badServerResponse)
        }

        await model.deleteAccount()

        XCTAssertEqual(model.deleteErrorMessage, "Enter your password.")
        MockURLProtocol.requestHandler = nil
    }
}
