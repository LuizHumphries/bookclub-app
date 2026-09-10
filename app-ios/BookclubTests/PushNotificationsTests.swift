import XCTest
@testable import Bookclub

@MainActor
final class PushNotificationsTests: XCTestCase {
    private final class StubInstallationIDProvider: PushInstallationIDProviding, @unchecked Sendable {
        let isConfigured: Bool
        let identifier: String

        init(isConfigured: Bool = true, identifier: String = "fid-fixture") {
            self.isConfigured = isConfigured
            self.identifier = identifier
        }

        func installationID() async throws -> String { identifier }
    }

    func testEnableRetainsExplicitConsentAndWaitsForTheDeviceMapping() async throws {
        let credentials = InMemoryPushCredentialStore()
        let generation = UUID()
        let synchronizer = makeSynchronizer(
            client: nil,
            credentials: credentials,
            generation: generation
        )

        let result = try await synchronizer.enable(
            accountID: "account-1",
            permissionGranted: true,
            deviceMappingReady: false
        )

        XCTAssertEqual(result, .waitingForDeviceMapping)
        XCTAssertTrue(synchronizer.hasConsent(accountID: "account-1"))
        XCTAssertEqual(
            credentials.read(PushInstallationSynchronizer.registrationPendingKey),
            "upsert"
        )
        XCTAssertEqual(
            credentials.read(PushInstallationSynchronizer.registrationAccountKey),
            "account-1"
        )
        XCTAssertEqual(
            credentials.read(PushInstallationSynchronizer.registrationGenerationKey),
            generation.uuidString
        )
        XCTAssertNotNil(
            credentials.read(PushInstallationSynchronizer.registrationMutationCreatedAtKey)
        )
    }

    func testDisableKeepsADeleteJournalWhenTheAPIIsUnavailable() async throws {
        let credentials = InMemoryPushCredentialStore()
        let synchronizer = makeSynchronizer(client: nil, credentials: credentials)

        let result = try await synchronizer.disable(accountID: "account-1")

        XCTAssertEqual(result, .configurationUnavailable)
        XCTAssertFalse(synchronizer.hasConsent(accountID: "account-1"))
        XCTAssertEqual(
            credentials.read(PushInstallationSynchronizer.registrationPendingKey),
            "delete"
        )
        XCTAssertEqual(
            credentials.read(PushInstallationSynchronizer.registrationAccountKey),
            "account-1"
        )
        XCTAssertNotNil(
            credentials.read(PushInstallationSynchronizer.registrationMutationKey)
        )
    }

    func testTokenRotationJournalsOnlyForAnExplicitlyConsentedAccount() {
        let credentials = InMemoryPushCredentialStore()
        let generation = UUID()
        let synchronizer = makeSynchronizer(
            client: nil,
            credentials: credentials,
            generation: generation
        )

        synchronizer.tokenDidChange()
        XCTAssertNil(credentials.read(PushInstallationSynchronizer.registrationPendingKey))

        synchronizer.setConsent(accountID: "account-1", enabled: true)
        synchronizer.tokenDidChange()

        XCTAssertEqual(
            credentials.read(PushInstallationSynchronizer.registrationPendingKey),
            "upsert"
        )
        XCTAssertEqual(
            credentials.read(PushInstallationSynchronizer.registrationAccountKey),
            "account-1"
        )
        XCTAssertEqual(
            credentials.read(PushInstallationSynchronizer.registrationGenerationKey),
            generation.uuidString
        )

    }

    func testPermissionDenialQueuesRemovalInsteadOfRegistering() async throws {
        let credentials = InMemoryPushCredentialStore()
        let synchronizer = makeSynchronizer(client: nil, credentials: credentials)

        let result = try await synchronizer.enable(
            accountID: "account-1",
            permissionGranted: false,
            deviceMappingReady: true
        )

        XCTAssertEqual(result, .permissionRequired)
        XCTAssertFalse(synchronizer.hasConsent(accountID: "account-1"))
        XCTAssertNil(credentials.read(PushInstallationSynchronizer.registrationPendingKey))
    }

    func testFreshSessionForcesAnUpsertForTheSameAccountAndInstallation() async throws {
        let accountID = "account-1"
        let credentials = InMemoryPushCredentialStore()
        let oldGeneration = UUID()
        let newGeneration = UUID()
        credentials.write(PushInstallationSynchronizer.consentKey, value: "true")
        credentials.write(PushInstallationSynchronizer.consentAccountKey, value: accountID)
        credentials.write(PushInstallationSynchronizer.firebaseInstallationIDKey, value: "fid-fixture")
        credentials.write(PushInstallationSynchronizer.registrationTimestampKey, value: "1000000")
        credentials.write(PushInstallationSynchronizer.registrationGenerationKey, value: oldGeneration.uuidString)

        let currentGeneration = newGeneration
        let script = PushRequestScript()
        install(script: script)
        defer { MockURLProtocol.asyncRequestHandler = nil }
        let synchronizer = PushInstallationSynchronizer(
            client: makeClient(),
            credentials: credentials,
            installationIDProvider: StubInstallationIDProvider(),
            currentAccountID: { accountID },
            currentSessionGeneration: { currentGeneration },
            nowMillis: { 1_000_001 }
        )

        let result = try await synchronizer.synchronize(
            accountID: accountID,
            permissionGranted: true,
            deviceMappingReady: true
        )

        XCTAssertEqual(result, .registered)
        let methods = await script.methods()
        XCTAssertEqual(methods, ["PUT"])
        XCTAssertEqual(currentGeneration, newGeneration)
    }

    func testDisableQueuedBehindAnUpsertPreservesTheDeleteJournal() async throws {
        let credentials = InMemoryPushCredentialStore()
        let script = PushRequestScript(suspendsUpsert: true)
        install(script: script)
        defer { MockURLProtocol.asyncRequestHandler = nil }
        let synchronizer = makeNetworkSynchronizer(credentials: credentials)

        let upsertTask = Task { @MainActor in
            try await synchronizer.enable(
                accountID: "account-1",
                permissionGranted: true,
                deviceMappingReady: true
            )
        }
        await script.waitForUpsertStart()

        let disableTask = Task { @MainActor in
            try await synchronizer.disable(accountID: "account-1")
        }
        for _ in 0..<10 where credentials.read(PushInstallationSynchronizer.registrationPendingKey) != "delete" {
            await Task.yield()
        }
        XCTAssertEqual(
            credentials.read(PushInstallationSynchronizer.registrationPendingKey),
            "delete"
        )

        await script.releaseUpsert()
        let upsertResult = try await upsertTask.value
        let disableResult = try await disableTask.value

        XCTAssertEqual(upsertResult, .registered)
        XCTAssertEqual(disableResult, .removed)
        let methods = await script.methods()
        XCTAssertEqual(methods, ["PUT", "DELETE"])
        XCTAssertNil(credentials.read(PushInstallationSynchronizer.registrationPendingKey))
        XCTAssertNil(credentials.read(PushInstallationSynchronizer.firebaseInstallationIDKey))
    }

    func testSessionSwitchDuringFIDLookupSendsNoRequestUnderTheNextBearer() async throws {
        let accountID = "account-1"
        let credentials = InMemoryPushCredentialStore()
        credentials.write(PushInstallationSynchronizer.consentKey, value: "true")
        credentials.write(PushInstallationSynchronizer.consentAccountKey, value: accountID)
        let lookupGate = InstallationLookupGate()
        let script = PushRequestScript()
        install(script: script)
        defer { MockURLProtocol.asyncRequestHandler = nil }
        var currentGeneration = UUID()
        let synchronizer = PushInstallationSynchronizer(
            client: makeClient(),
            credentials: credentials,
            installationIDProvider: DelayedInstallationIDProvider(gate: lookupGate),
            currentAccountID: { accountID },
            currentSessionGeneration: { currentGeneration }
        )

        let task = Task { @MainActor in
            try await synchronizer.synchronize(
                accountID: accountID,
                permissionGranted: true,
                deviceMappingReady: true
            )
        }
        await lookupGate.waitForStart()
        currentGeneration = UUID()
        await lookupGate.release()

        let result = try await task.value
        XCTAssertEqual(result, .sessionChanged)
        let methods = await script.methods()
        XCTAssertEqual(methods, [])
    }

    func testDisableBeforeSignOutCompletesAndClosesTheModelFence() async throws {
        let authService = try makeAuthService()
        authService.currentUser = AuthUser(
            id: "account-1",
            name: "Reader",
            email: "reader@example.com",
            emailVerified: true,
            image: nil
        )
        let credentials = InMemoryPushCredentialStore()
        let synchronizer = PushInstallationSynchronizer(
            client: authService.apiClient,
            credentials: credentials,
            installationIDProvider: StubInstallationIDProvider(),
            currentAccountID: { authService.currentUser?.id },
            currentSessionGeneration: { authService.sessionGeneration }
        )
        let model = PushSettingsModel(
            authService: authService,
            pushSynchronizer: synchronizer,
            engagementService: EngagementSettingsService(client: authService.apiClient)
        )
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.httpMethod, "DELETE")
            XCTAssertEqual(request.url?.path, "/v1/push-installations/current")
            let response = try XCTUnwrap(HTTPURLResponse(
                url: try XCTUnwrap(request.url),
                statusCode: 204,
                httpVersion: nil,
                headerFields: nil
            ))
            return (response, Data())
        }
        defer { MockURLProtocol.requestHandler = nil }

        let result = await model.disableBeforeSignOut(
            accountID: "account-1",
            expectedGeneration: authService.sessionGeneration
        )

        XCTAssertTrue(result)
        XCTAssertTrue(model.isSignOutInProgress)
        XCTAssertFalse(synchronizer.hasConsent(accountID: "account-1"))
        XCTAssertNil(credentials.read(PushInstallationSynchronizer.registrationPendingKey))
        let repeatedResult = await model.disableBeforeSignOut(
            accountID: "account-1",
            expectedGeneration: authService.sessionGeneration
        )
        XCTAssertFalse(repeatedResult)
    }

    func testSignOutTransportFailureReleasesFenceAfterTheFullAttempt() async throws {
        let authService = try makeAuthService()
        authService.currentUser = AuthUser(
            id: "account-1",
            name: "Reader",
            email: "reader@example.com",
            emailVerified: true,
            image: nil
        )
        let credentials = InMemoryPushCredentialStore()
        let synchronizer = PushInstallationSynchronizer(
            client: authService.apiClient,
            credentials: credentials,
            installationIDProvider: StubInstallationIDProvider(),
            currentAccountID: { authService.currentUser?.id },
            currentSessionGeneration: { authService.sessionGeneration }
        )
        let model = PushSettingsModel(
            authService: authService,
            pushSynchronizer: synchronizer,
            engagementService: EngagementSettingsService(client: authService.apiClient)
        )
        MockURLProtocol.requestHandler = { request in
            if request.url?.path == "/v1/push-installations/current" {
                XCTAssertEqual(request.httpMethod, "DELETE")
                let response = try XCTUnwrap(HTTPURLResponse(
                    url: try XCTUnwrap(request.url),
                    statusCode: 204,
                    httpVersion: nil,
                    headerFields: nil
                ))
                return (response, Data())
            }
            throw URLError(.notConnectedToInternet)
        }
        defer { MockURLProtocol.requestHandler = nil }

        let accountModel = AccountTabViewModel(authService: authService)
        await accountModel.signOut { accountID, generation in
            await model.disableBeforeSignOut(
                accountID: accountID,
                expectedGeneration: generation
            )
        }

        XCTAssertTrue(model.isSignOutInProgress)
        XCTAssertNotNil(authService.currentUser)
        model.finishSignOutAttempt()
        XCTAssertFalse(model.isSignOutInProgress)
        XCTAssertFalse(accountModel.isSigningOut)
    }

    private func makeSynchronizer(
        client: APIClient?,
        credentials: InMemoryPushCredentialStore,
        generation: UUID = UUID()
    ) -> PushInstallationSynchronizer {
        PushInstallationSynchronizer(
            client: client,
            credentials: credentials,
            installationIDProvider: StubInstallationIDProvider(),
            currentAccountID: { "account-1" },
            currentSessionGeneration: { generation }
        )
    }

    private func makeAuthService() throws -> AuthService {
        let configuration = try AppConfiguration(infoDictionary: [
            "API_BASE_URL": "https://bookclub-api-staging.vercel.app",
            "APP_LINK_BASE_URL": "https://bookclub-api-staging.vercel.app"
        ])
        let sessionConfiguration = URLSessionConfiguration.ephemeral
        sessionConfiguration.protocolClasses = [MockURLProtocol.self]
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("push-test-token")
        return AuthService(
            configuration: configuration,
            session: URLSession(configuration: sessionConfiguration),
            tokenStore: tokenStore
        )
    }

    private func makeNetworkSynchronizer(
        credentials: InMemoryPushCredentialStore
    ) -> PushInstallationSynchronizer {
        let generation = UUID()
        return PushInstallationSynchronizer(
            client: makeClient(),
            credentials: credentials,
            installationIDProvider: StubInstallationIDProvider(),
            currentAccountID: { "account-1" },
            currentSessionGeneration: { generation }
        )
    }

    private func makeClient() -> APIClient {
        let tokenStore = InMemoryTokenStore()
        try? tokenStore.save("push-test-token")
        let configuration = URLSessionConfiguration.ephemeral
        configuration.protocolClasses = [MockURLProtocol.self]
        return APIClient(
            baseURL: URL(string: "https://bookclub-api-staging.vercel.app")!,
            session: URLSession(configuration: configuration),
            tokenStore: tokenStore
        )
    }

    private func install(script: PushRequestScript) {
        MockURLProtocol.asyncRequestHandler = { request in
            await script.record(
                method: request.httpMethod ?? ""
            )
            let response = HTTPURLResponse(
                url: request.url!,
                statusCode: 204,
                httpVersion: nil,
                headerFields: nil
            )!
            return (response, Data())
        }
    }
}

private actor PushRequestScript {
    private(set) var recordedMethods: [String] = []
    private let suspendsUpsert: Bool
    private var upsertStarted = false
    private var upsertReleased = false
    private var startWaiters: [CheckedContinuation<Void, Never>] = []
    private var releaseWaiters: [CheckedContinuation<Void, Never>] = []

    init(suspendsUpsert: Bool = false) {
        self.suspendsUpsert = suspendsUpsert
    }

    func record(method: String) async {
        recordedMethods.append(method)
        guard method == "PUT", suspendsUpsert else { return }
        upsertStarted = true
        let waiters = startWaiters
        startWaiters.removeAll()
        waiters.forEach { $0.resume() }
        if !upsertReleased {
            await withCheckedContinuation { continuation in
                releaseWaiters.append(continuation)
            }
        }
    }

    func waitForUpsertStart() async {
        if upsertStarted { return }
        await withCheckedContinuation { continuation in
            startWaiters.append(continuation)
        }
    }

    func releaseUpsert() {
        upsertReleased = true
        let waiters = releaseWaiters
        releaseWaiters.removeAll()
        waiters.forEach { $0.resume() }
    }

    func methods() -> [String] { recordedMethods }
}

private actor InstallationLookupGate {
    private var started = false
    private var released = false
    private var startWaiters: [CheckedContinuation<Void, Never>] = []
    private var releaseWaiters: [CheckedContinuation<Void, Never>] = []

    func wait() async {
        started = true
        let waiters = startWaiters
        startWaiters.removeAll()
        waiters.forEach { $0.resume() }
        if !released {
            await withCheckedContinuation { continuation in
                releaseWaiters.append(continuation)
            }
        }
    }

    func waitForStart() async {
        if started { return }
        await withCheckedContinuation { continuation in
            startWaiters.append(continuation)
        }
    }

    func release() {
        released = true
        let waiters = releaseWaiters
        releaseWaiters.removeAll()
        waiters.forEach { $0.resume() }
    }
}

private final class DelayedInstallationIDProvider: PushInstallationIDProviding, @unchecked Sendable {
    let gate: InstallationLookupGate
    let isConfigured = true

    init(gate: InstallationLookupGate) {
        self.gate = gate
    }

    func installationID() async throws -> String {
        await gate.wait()
        return "fid-fixture"
    }
}
