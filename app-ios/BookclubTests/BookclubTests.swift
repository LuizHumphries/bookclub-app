import Foundation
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

    func testSignInValidationRequiresEmailAndPassword() {
        let model = AccountViewModel()

        XCTAssertFalse(model.validateSignIn())
        XCTAssertEqual(model.validationMessage, "Enter a valid email address.")

        model.email = "reader@example.com"
        XCTAssertFalse(model.validateSignIn())
        XCTAssertEqual(model.validationMessage, "Enter your password.")

        model.password = "correct-horse"
        XCTAssertTrue(model.validateSignIn())
        XCTAssertNil(model.validationMessage)
        XCTAssertNotNil(model.infoMessage)
    }

    func testCreateAccountValidationChecksMatchingPassword() {
        let model = AccountViewModel()
        model.name = "Alex Reader"
        model.email = "reader@example.com"
        model.password = "correct-horse"
        model.confirmPassword = "different-password"

        XCTAssertFalse(model.validateCreateAccount())
        XCTAssertEqual(model.validationMessage, "Passwords do not match.")

        model.confirmPassword = model.password
        XCTAssertTrue(model.validateCreateAccount())
    }

    func testPasswordResetUsesNonEnumeratingSuccessMessage() {
        let model = AccountViewModel()
        model.email = "reader@example.com"

        XCTAssertTrue(model.validatePasswordReset())
        XCTAssertEqual(
            model.infoMessage,
            "If an account exists for this address, a reset link will be sent."
        )
    }

    func testPortugueseAccountValidationUsesPortugueseCopy() {
        let model = AccountViewModel()

        XCTAssertFalse(model.validateSignIn(language: .portugueseBR))
        XCTAssertEqual(model.validationMessage, "Digite um endereço de e-mail válido.")

        model.email = "leitor@exemplo.com"
        model.password = "senha-correta"

        XCTAssertTrue(model.validateSignIn(language: .portugueseBR))
        XCTAssertEqual(
            model.infoMessage,
            "Seus dados parecem corretos."
        )
    }

    func testSettingsPersistsSelectedLanguage() {
        let suiteName = "BookclubTests.settings"
        let defaults = UserDefaults(suiteName: suiteName)!
        defaults.removePersistentDomain(forName: suiteName)

        let settings = AppSettings(defaults: defaults)
        settings.language = .portugueseBR

        let restoredSettings = AppSettings(defaults: defaults)
        XCTAssertEqual(restoredSettings.language, .portugueseBR)

        defaults.removePersistentDomain(forName: suiteName)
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
        {"id":"user-1","name":"Alex Reader","email":"reader@example.com","emailVerified":false}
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
        {"id":"user-2","name":"New Reader","email":"new@example.com","emailVerified":false}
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
}

private final class InMemoryTokenStore: AuthTokenStore {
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

private final class MockURLProtocol: URLProtocol, @unchecked Sendable {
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
