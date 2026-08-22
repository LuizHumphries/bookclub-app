import Foundation
import UIKit
import XCTest
@testable import Bookclub

@MainActor
final class BookclubTests: XCTestCase {
    func testConfigurationReadsAPIBaseURL() throws {
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://example.com"
        ])

        XCTAssertEqual(configuration.apiBaseURL.absoluteString, "https://example.com")
    }

    func testConfigurationRejectsMissingAPIBaseURL() {
        XCTAssertThrowsError(try AppConfiguration(infoDictionary: [:])) { error in
            XCTAssertEqual(error as? AppConfigurationError, .missingAPIBaseURL)
        }
    }

    func testConfigurationRejectsNonHTTPURL() {
        XCTAssertThrowsError(try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "ftp://example.com"
        ])) { error in
            XCTAssertEqual(
                error as? AppConfigurationError,
                .invalidAPIBaseURL("ftp://example.com")
            )
        }
    }

    func testBookSearchDescriptionRemovesHTMLMarkup() {
        let description = BookDescriptionFormatter.plainText(
            from: "<p>A <b>bold</b> idea.<br><i>Keep reading.</i></p>"
        )

        XCTAssertEqual(description, "A bold idea.\n\nKeep reading.")
    }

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

    func testPasswordResetUsesNonEnumeratingSuccessMessage() {
        let model = AccountViewModel()
        model.email = "reader@example.com"

        XCTAssertTrue(model.validatePasswordReset())
        XCTAssertEqual(
            model.infoMessage,
            "If an account exists for this address, a reset link is on its way."
        )
    }

    func testPortugueseAccountValidationUsesPortugueseCopy() {
        let model = AccountViewModel()

        XCTAssertFalse(model.validateSignIn(language: .portugueseBR))
        XCTAssertEqual(
            model.validationMessage,
            "Digite um e-mail válido, como voce@exemplo.com."
        )

        model.email = "leitor@exemplo.com"
        model.password = "senha-correta"

        XCTAssertTrue(model.validateSignIn(language: .portugueseBR))
        XCTAssertNil(model.validationMessage)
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

    func testReadingHistoryKeepsEarlierPassesAndCalculatesDuration() throws {
        let book = APIBook(
            id: "book-1", source: "google_books", externalId: "book-1",
            title: "A book", subtitle: nil, description: nil, authors: ["A reader"],
            pageCount: 100, publisher: "Publisher", publishedDate: nil,
            mainCategory: nil, categories: [], coverImageUrl: nil, language: "en",
            averageRating: nil, ratingsCount: nil
        )
        let previous = APIReadingRecord(
            id: "reading-1", userBookId: "user-book-1", status: .completed,
            currentPage: 100, totalPagesSnapshot: 100,
            startedAt: "2026-08-01T00:00:00Z", completedAt: "2026-08-03T00:00:00Z",
            updatedAt: "2026-08-03T00:00:00Z", book: book
        )
        let current = APIReadingRecord(
            id: "reading-2", userBookId: "user-book-1", status: .reading,
            currentPage: 12, totalPagesSnapshot: 100,
            startedAt: "2026-08-04T00:00:00Z", completedAt: nil,
            updatedAt: "2026-08-04T00:00:00Z", book: book
        )
        let entry = LibraryBook(
            userBook: APIUserBook(
                id: "user-book-1", origin: "personal", rating: nil, notes: [],
                createdAt: "2026-08-01T00:00:00Z", updatedAt: "2026-08-04T00:00:00Z", book: book
            ),
            record: current,
            history: [current, previous]
        )

        XCTAssertEqual(entry.previousReadings.map(\.id), ["reading-1"])
        XCTAssertEqual(try XCTUnwrap(previous.elapsedDuration), 172_800, accuracy: 0.1)

        let wantToRead = LibraryBook(
            userBook: APIUserBook(
                id: "user-book-2", origin: "personal", rating: nil, notes: [],
                createdAt: "2026-08-05T00:00:00Z", updatedAt: "2026-08-05T00:00:00Z", book: book
            ),
            record: nil
        )
        let store = LibraryStore(books: [wantToRead])

        XCTAssertTrue(wantToRead.isWantToRead)
        XCTAssertEqual(store.entries(for: .wantToRead).map(\.id), ["user-book-2"])
        XCTAssertEqual(store.activeReading?.id, "user-book-2")
    }

    func testDeleteReadingRecordUsesAuthenticatedDeleteAndMutationID() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-1")
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://bookclub-api-staging.vercel.app"
        ])
        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]
        let client = APIClient(
            baseURL: configuration.apiBaseURL,
            session: URLSession(configuration: sessionConfiguration),
            tokenStore: tokenStore
        )
        let service = UserBookService(client: client)
        defer { MockURLProtocol.requestHandler = nil }

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "DELETE")
            XCTAssertEqual(request.url?.path, "/v1/reading-records/reading-1")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-1"
            )

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(
                JSONSerialization.jsonObject(with: body) as? [String: String]
            )
            XCTAssertFalse(json["clientMutationId"]?.isEmpty ?? true)

            return (try Self.emptyResponse(for: request, status: 204), Data())
        }

        try await service.deleteReadingRecord(recordID: "reading-1")
    }

    func testLibraryPreferredFilterFollowsReadingPriority() {
        let finished = makeLibraryEntry(id: "finished", status: .completed)
        let wantToRead = makeLibraryEntry(id: "want", status: nil)
        let store = LibraryStore(books: [finished, wantToRead])

        XCTAssertEqual(store.preferredLibraryFilter, .wantToRead)

        store.books.insert(makeLibraryEntry(id: "reading", status: .reading), at: 0)
        XCTAssertEqual(store.preferredLibraryFilter, .reading)
    }

    func testClubReadingHistoryIsLimitedToOwnerAndAdmin() {
        XCTAssertTrue(ClubAccess.canViewReadingHistory(role: "owner"))
        XCTAssertTrue(ClubAccess.canViewReadingHistory(role: "admin"))
        XCTAssertFalse(ClubAccess.canViewReadingHistory(role: "member"))
        XCTAssertFalse(ClubAccess.canViewReadingHistory(role: nil))
    }

    private func makeLibraryEntry(id: String, status: ReadingStatus?) -> LibraryBook {
        let book = APIBook(
            id: "book-\(id)", source: "google_books", externalId: id,
            title: "A book", subtitle: nil, description: nil, authors: ["An author"],
            pageCount: 100, publisher: "Publisher", publishedDate: nil,
            mainCategory: nil, categories: [], coverImageUrl: nil,
            language: "en", averageRating: nil, ratingsCount: nil
        )
        let record = status.map { status in
            APIReadingRecord(
                id: "record-\(id)", userBookId: id, status: status, currentPage: status == .completed ? 100 : 12,
                totalPagesSnapshot: 100, startedAt: "2026-08-01T00:00:00Z",
                completedAt: status == .completed ? "2026-08-02T00:00:00Z" : nil,
                updatedAt: "2026-08-02T00:00:00Z", book: book
            )
        }
        return LibraryBook(
            userBook: APIUserBook(
                id: id, origin: "personal", rating: nil, notes: [],
                createdAt: "2026-08-01T00:00:00Z", updatedAt: "2026-08-01T00:00:00Z", book: book
            ),
            record: record
        )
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

    func testAuthDeepLinkParsesVerificationAndPasswordResetLinks() {
        XCTAssertEqual(
            AuthDeepLink(url: URL(string: "bookclub://auth/verify-email?token=verify-token")!),
            .verifyEmail(token: "verify-token")
        )
        XCTAssertEqual(
            AuthDeepLink(url: URL(string: "bookclub://auth/password-reset?token=reset-token")!),
            .passwordReset(token: "reset-token")
        )
        XCTAssertNil(AuthDeepLink(url: URL(string: "bookclub://auth/verify-email")!))
    }

    func testAppIconMapsBackFromItsAlternateName() {
        XCTAssertEqual(AppIcon.forAlternateName(nil), .reader)
        XCTAssertEqual(AppIcon.forAlternateName("AppIconRoom"), .room)
        XCTAssertEqual(AppIcon.forAlternateName("Something else"), .reader)
    }

    func testAuthServiceCapturesTokenAndRestoresSession() async throws {
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://bookclub-api-staging.vercel.app"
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
                JSONSerialization.jsonObject(with: body) as? [String: String]
            )
            XCTAssertEqual(json["email"], "reader@example.com")
            XCTAssertEqual(json["password"], "correct-horse")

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

    func testAuthServiceCreatesAccountWithStagingContract() async throws {
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://bookclub-api-staging.vercel.app"
        ])
        let tokenStore = InMemoryTokenStore()
        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]
        let session = URLSession(configuration: sessionConfiguration)
        let userJSON = Data("""
        {"user":{"id":"user-2","name":"New Reader","email":"new@example.com","emailVerified":false,"image":null}}
        """.utf8)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/auth/sign-up")
            XCTAssertNil(request.value(forHTTPHeaderField: "Authorization"))

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(
                JSONSerialization.jsonObject(with: body) as? [String: String]
            )
            XCTAssertEqual(json["name"], "New Reader")
            XCTAssertEqual(json["email"], "new@example.com")
            XCTAssertEqual(json["password"], "correct-horse")
            XCTAssertEqual(json["confirmPassword"], "correct-horse")

            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: ["set-auth-token": "session-token-2"]
                )),
                userJSON
            )
        }

        let service = AuthService(
            configuration: configuration,
            session: session,
            tokenStore: tokenStore
        )
        let createdUser = try await service.signUp(
            name: "New Reader",
            email: "new@example.com",
            password: "correct-horse",
            confirmPassword: "correct-horse"
        )

        XCTAssertEqual(createdUser.email, "new@example.com")
        XCTAssertEqual(try tokenStore.read(), "session-token-2")
        MockURLProtocol.requestHandler = nil
    }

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

    func testClubServiceCreatesClubWithTheUpdatedContract() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        let clubJSON = Data(#"{"id":"club-1","name":"Thursday readers","description":"A shared room","image":"data:image/jpeg;base64,abc","state":"open","importCountingPolicy":"eligible","importedReadingPointPolicy":"tracked","closedAt":null,"createdAt":"2026-08-19T00:00:00Z","updatedAt":"2026-08-19T00:00:00Z","viewerMembership":{"id":"membership-1","role":"owner","state":"active","joinedAt":"2026-08-19T00:00:00Z","blockedAt":null,"createdAt":"2026-08-19T00:00:00Z","updatedAt":"2026-08-19T00:00:00Z","user":{"id":"user-1","name":"Alex Reader","image":null}},"availableActions":["close"]}"#.utf8)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/clubs")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-1"
            )

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            XCTAssertEqual(json["name"] as? String, "Thursday readers")
            XCTAssertEqual(json["description"] as? String, "A shared room")
            XCTAssertEqual(json["image"] as? String, "data:image/jpeg;base64,abc")
            XCTAssertNotNil(json["clientMutationId"] as? String)

            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 201,
                    httpVersion: nil,
                    headerFields: nil
                )),
                clubJSON
            )
        }

        try service.apiClient.tokenStore.save("session-token-1")
        let club = try await clubService.createClub(
            name: "Thursday readers",
            description: "A shared room",
            image: "data:image/jpeg;base64,abc"
        )

        XCTAssertEqual(club.id, "club-1")
        XCTAssertEqual(club.image, "data:image/jpeg;base64,abc")
        XCTAssertEqual(club.viewerMembership?.role, "owner")
        MockURLProtocol.requestHandler = nil
    }

    func testClubServiceAcceptsInvitationTokenWithoutPuttingItInTheBody() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        try service.apiClient.tokenStore.save("session-token-1")

        let membershipJSON = Data(#"{"id":"membership-2","role":"member","state":"active","joinedAt":"2026-08-20T00:00:00Z","blockedAt":null,"createdAt":"2026-08-20T00:00:00Z","updatedAt":"2026-08-20T00:00:00Z","user":null,"availableActions":[]}"#.utf8)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "POST")
            XCTAssertEqual(request.url?.path, "/v1/club-invitations/invite-token/accept")
            XCTAssertEqual(
                request.value(forHTTPHeaderField: "Authorization"),
                "Bearer session-token-1"
            )

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            XCTAssertNil(json["token"])
            XCTAssertNotNil(json["clientMutationId"] as? String)

            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                membershipJSON
            )
        }

        let membership = try await clubService.acceptInvitation(token: "  invite-token  ")

        XCTAssertEqual(membership.id, "membership-2")
        XCTAssertEqual(membership.role, "member")
        MockURLProtocol.requestHandler = nil
    }

    func testClubServiceUpdatesAdvancedRulesWithoutNullFields() async throws {
        let service = try makeAuthService()
        let clubService = ClubService(client: service.apiClient)
        let clubJSON = Data(#"{"id":"club-1","name":"Thursday readers","description":null,"state":"open","importCountingPolicy":"after_import","importedReadingPointPolicy":"not_eligible","closedAt":null,"createdAt":null,"updatedAt":null,"viewerMembership":null,"availableActions":[]}"#.utf8)

        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "PATCH")
            XCTAssertEqual(request.url?.path, "/v1/clubs/club-1")

            let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
            let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
            XCTAssertNil(json["name"])
            XCTAssertNil(json["description"])
            XCTAssertEqual(json["importCountingPolicy"] as? String, "after_import")
            XCTAssertEqual(json["importedReadingPointPolicy"] as? String, "not_eligible")
            XCTAssertNotNil(json["clientMutationId"] as? String)

            return (
                try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 200,
                    httpVersion: nil,
                    headerFields: nil
                )),
                clubJSON
            )
        }

        try service.apiClient.tokenStore.save("session-token-1")
        let club = try await clubService.updateClub(
            id: "club-1",
            importCountingPolicy: .afterImport,
            importedReadingPointPolicy: .notEligible
        )

        XCTAssertEqual(club.importCountingPolicy, "after_import")
        XCTAssertEqual(club.importedReadingPointPolicy, "not_eligible")
        MockURLProtocol.requestHandler = nil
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

    // MARK: Helpers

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

    private func makeAuthService(
        tokenStore: any AuthTokenStore = InMemoryTokenStore()
    ) throws -> AuthService {
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://bookclub-api-staging.vercel.app"
        ])
        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]

        return AuthService(
            configuration: configuration,
            session: URLSession(configuration: sessionConfiguration),
            tokenStore: tokenStore
        )
    }

    private static func emptyResponse(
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
}

final class InMemoryTokenStore: AuthTokenStore {
    private var token: String?

    func read() throws -> String? {
        token
    }

    func save(_ token: String) throws {
        self.token = token
    }

    func delete() throws {
        token = nil
    }
}

/// Stands in for a device whose keychain is unavailable — a missing entitlement
/// reads exactly like this.
final class RefusingTokenStore: AuthTokenStore {
    func read() throws -> String? {
        throw AuthTokenStoreError.unexpectedStatus(-34018)
    }

    func save(_ token: String) throws {
        throw AuthTokenStoreError.unexpectedStatus(-34018)
    }

    func delete() throws {
        throw AuthTokenStoreError.unexpectedStatus(-34018)
    }
}

final class MockURLProtocol: URLProtocol, @unchecked Sendable {
    nonisolated(unsafe) static var requestHandler: ((URLRequest) throws -> (HTTPURLResponse, Data))?

    static func bodyData(for request: URLRequest) -> Data? {
        if let httpBody = request.httpBody {
            return httpBody
        }

        guard let stream = request.httpBodyStream else { return nil }

        stream.open()
        defer { stream.close() }

        let bufferSize = 1_024
        let buffer = UnsafeMutablePointer<UInt8>.allocate(capacity: bufferSize)
        defer { buffer.deallocate() }

        var data = Data()
        while stream.hasBytesAvailable {
            let count = stream.read(buffer, maxLength: bufferSize)
            guard count > 0 else { break }
            data.append(buffer, count: count)
        }

        return data.isEmpty ? nil : data
    }

    override class func canInit(with request: URLRequest) -> Bool {
        true
    }

    override class func canonicalRequest(for request: URLRequest) -> URLRequest {
        request
    }

    override func startLoading() {
        guard let requestHandler = Self.requestHandler else {
            client?.urlProtocol(self, didFailWithError: URLError(.badServerResponse))
            return
        }

        do {
            let (response, data) = try requestHandler(request)
            client?.urlProtocol(self, didReceive: response, cacheStoragePolicy: .notAllowed)
            client?.urlProtocol(self, didLoad: data)
            client?.urlProtocolDidFinishLoading(self)
        } catch {
            client?.urlProtocol(self, didFailWithError: error)
        }
    }

    override func stopLoading() {}
}

@MainActor
private func makeDefaults() -> UserDefaults {
    UserDefaults(suiteName: "tests.\(UUID().uuidString)")!
}

@MainActor
private func makeSettings(
    region: String?,
    defaults: UserDefaults? = nil,
    profileImages: ProfileImageStore? = nil
) -> AppSettings {
    AppSettings(
        regionProvider: StubRegionProvider(regionCode: region),
        defaults: defaults ?? makeDefaults(),
        profileImages: profileImages
            ?? ProfileImageStore(
                directory: FileManager.default.temporaryDirectory
                    .appendingPathComponent(UUID().uuidString)
            )
    )
}

private func makeImageData(width: CGFloat, height: CGFloat) -> Data? {
    UIGraphicsImageRenderer(size: CGSize(width: width, height: height))
        .image { context in
            UIColor.systemBlue.setFill()
            context.fill(CGRect(x: 0, y: 0, width: width, height: height))
        }
        .pngData()
}

private struct StubRegionProvider: RegionProviding {
    let regionCode: String?

    func currentRegionCode() async -> String? {
        regionCode
    }
}
