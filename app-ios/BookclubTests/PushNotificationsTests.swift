import XCTest
import UserNotifications
@testable import Bookclub

@MainActor
final class PushNotificationsTests: XCTestCase {
    @MainActor
    private final class NotificationPermissionRuntimeStub: NotificationPermissionRuntime {
        var status: UNAuthorizationStatus
        var requestResult: Bool
        let isFirebaseMappingReady = true
        var statusQueryCount = 0
        var requestCount = 0
        var onRequest: (() -> Void)?

        init(status: UNAuthorizationStatus, requestResult: Bool = false) {
            self.status = status
            self.requestResult = requestResult
        }

        func refreshAuthorizationStatus() async -> UNAuthorizationStatus {
            statusQueryCount += 1
            return status
        }

        func requestAuthorization() async -> Bool {
            requestCount += 1
            onRequest?()
            status = requestResult ? .authorized : .denied
            return requestResult
        }
    }

    private final class StubInstallationIDProvider: PushInstallationIDProviding, @unchecked Sendable {
        let isConfigured: Bool
        let identifier: String

        init(isConfigured: Bool = true, identifier: String = "fid-fixture") {
            self.isConfigured = isConfigured
            self.identifier = identifier
        }

        func installationID() async throws -> String { identifier }
    }

    func testChangelogPresentationDoesNotClaimOrDismissTheServerMarker() {
        var state = ChangelogPresentationState()

        state.observe(
            accountID: "account-1",
            lastPresentedSequence: 0,
            currentSequence: 1,
            isSuppressed: false
        )
        XCTAssertTrue(state.isPresented)
        state.retry()
        XCTAssertTrue(state.isPresented)
        state.acknowledged()
        XCTAssertFalse(state.isPresented)
    }

    func testChangelogIsNotPresentedOnceTheAccountIsMarkedForThisSequence() {
        var state = ChangelogPresentationState()

        state.observe(
            accountID: "account-1",
            lastPresentedSequence: 1,
            currentSequence: 1,
            isSuppressed: false
        )
        XCTAssertFalse(state.isPresented)
    }

    func testChangelogPresentationIsScopedToTheAuthenticatedAccount() {
        var state = ChangelogPresentationState()

        state.observe(
            accountID: "account-1",
            lastPresentedSequence: 0,
            currentSequence: 1,
            isSuppressed: false
        )
        state.observe(
            accountID: "account-2",
            lastPresentedSequence: 0,
            currentSequence: 1,
            isSuppressed: false
        )
        XCTAssertTrue(state.isPresented)
        XCTAssertEqual(state.accountID, "account-2")
    }

    func testFailedChangelogAcknowledgementCanBeRetriedForTheSameAccount() {
        var state = ChangelogPresentationState()

        state.observe(
            accountID: "account-1",
            lastPresentedSequence: 0,
            currentSequence: 1,
            isSuppressed: false
        )
        state.acknowledged()
        state.retry()

        state.observe(
            accountID: "account-1",
            lastPresentedSequence: 0,
            currentSequence: 1,
            isSuppressed: false
        )
        XCTAssertTrue(state.isPresented)
    }

    func testChangelogPresentationGateWaitsForHigherPrioritySurfaces() {
        let base = ChangelogPresentationGate(
            sceneIsActive: true,
            hasPendingPresentation: true,
            badgeAwardIsPresented: false,
            badgeAwardPresentationIsReady: false,
            mutationReconciliationIsRequired: false,
            invitationIsPresented: false,
        )
        XCTAssertTrue(base.canPresent)
        XCTAssertFalse(
            ChangelogPresentationGate(
                sceneIsActive: base.sceneIsActive,
                hasPendingPresentation: base.hasPendingPresentation,
                badgeAwardIsPresented: true,
                badgeAwardPresentationIsReady: base.badgeAwardPresentationIsReady,
                mutationReconciliationIsRequired: base.mutationReconciliationIsRequired,
                invitationIsPresented: base.invitationIsPresented,
            ).canPresent
        )
        XCTAssertFalse(
            ChangelogPresentationGate(
                sceneIsActive: base.sceneIsActive,
                hasPendingPresentation: base.hasPendingPresentation,
                badgeAwardIsPresented: base.badgeAwardIsPresented,
                badgeAwardPresentationIsReady: base.badgeAwardPresentationIsReady,
                mutationReconciliationIsRequired: true,
                invitationIsPresented: base.invitationIsPresented,
            ).canPresent
        )
        XCTAssertFalse(
            ChangelogPresentationGate(
                sceneIsActive: base.sceneIsActive,
                hasPendingPresentation: base.hasPendingPresentation,
                badgeAwardIsPresented: base.badgeAwardIsPresented,
                badgeAwardPresentationIsReady: base.badgeAwardPresentationIsReady,
                mutationReconciliationIsRequired: base.mutationReconciliationIsRequired,
                invitationIsPresented: true,
            ).canPresent
        )
        XCTAssertFalse(
            ChangelogPresentationGate(
                sceneIsActive: false,
                hasPendingPresentation: base.hasPendingPresentation,
                badgeAwardIsPresented: base.badgeAwardIsPresented,
                badgeAwardPresentationIsReady: base.badgeAwardPresentationIsReady,
                mutationReconciliationIsRequired: base.mutationReconciliationIsRequired,
                invitationIsPresented: base.invitationIsPresented,
            ).canPresent
        )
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

    func testEngagementSettingsDefaultsEnableBothNotificationCategories() {
        let settings = EngagementSettings(timeZone: "UTC")

        XCTAssertTrue(settings.streakReminderEnabled)
        XCTAssertTrue(settings.newClubBookNotificationsEnabled)
    }

    func testDisablingNotificationsPreservesBothEngagementCategoriesWithoutPatch() async throws {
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
            engagementService: EngagementSettingsService(client: authService.apiClient),
            runtime: NotificationPermissionRuntimeStub(status: .authorized)
        )
        model.engagementSettings = EngagementSettings(
            timeZone: "America/Sao_Paulo",
            streakReminderEnabled: true,
            newClubBookNotificationsEnabled: false,
            lastPresentedChangelogSequence: 4
        )
        model.notificationsEnabled = true
        let script = PushRequestScript()
        install(script: script)
        defer { MockURLProtocol.asyncRequestHandler = nil }

        model.setNotificationsEnabled(false, language: AppLanguage.englishUS)
        try await waitForPushModelToSettle(model)

        XCTAssertFalse(model.notificationsEnabled)
        XCTAssertTrue(model.engagementSettings?.streakReminderEnabled == true)
        XCTAssertFalse(model.engagementSettings?.newClubBookNotificationsEnabled == true)
        let requests = await script.methods()
        XCTAssertEqual(requests, ["DELETE"])
    }

    func testAuthenticatedSettingsLoadSyncsReadingTimezoneWhenNotificationsAreDenied() async throws {
        let authService = try makeAuthService()
        authService.currentUser = AuthUser(
            id: "timezone-reader",
            name: "Reader",
            email: "reader@example.com",
            emailVerified: true,
            image: nil
        )
        let settingsService = EngagementSettingsService(client: authService.apiClient)
        let defaults = UserDefaults(suiteName: "reading-timezone.\(UUID().uuidString)")!
        let timeZoneSynchronizer = ReadingTimeZoneSynchronizer(
            settingsService: settingsService,
            defaults: defaults,
            currentTimeZoneIdentifier: { "Pacific/Kiritimati" },
            isCurrent: { accountID, generation in
                authService.currentUser?.id == accountID && authService.sessionGeneration == generation
            }
        )
        let runtime = NotificationPermissionRuntimeStub(status: .denied)
        let model = PushSettingsModel(
            authService: authService,
            pushSynchronizer: makeSynchronizer(client: nil, credentials: InMemoryPushCredentialStore()),
            engagementService: settingsService,
            readingTimeZoneSynchronizer: timeZoneSynchronizer,
            runtime: runtime
        )
        let script = EngagementRequestScript()
        install(engagementScript: script)
        defer { MockURLProtocol.asyncRequestHandler = nil }

        await model.load(language: .englishUS)

        let requests = await script.requests()
        XCTAssertEqual(requests.map(\.method), ["GET", "PATCH"])
        let body = try XCTUnwrap(requests.last?.body)
        let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
        XCTAssertEqual(json["timeZone"] as? String, "Pacific/Kiritimati")
        XCTAssertFalse(model.permissionGranted)
        XCTAssertFalse(model.notificationsEnabled)
        XCTAssertEqual(defaults.string(forKey: "reading_timezone.last_reported.timezone-reader"), "Pacific/Kiritimati")
    }

    func testCategorySettersDoNothingWhileNotificationsAreDisabled() async throws {
        let authService = try makeAuthService()
        authService.currentUser = AuthUser(
            id: "account-1",
            name: "Reader",
            email: "reader@example.com",
            emailVerified: true,
            image: nil
        )
        let model = PushSettingsModel(
            authService: authService,
            pushSynchronizer: makeSynchronizer(client: nil, credentials: InMemoryPushCredentialStore()),
            engagementService: EngagementSettingsService(client: authService.apiClient),
            runtime: NotificationPermissionRuntimeStub(status: .authorized)
        )
        model.notificationsEnabled = false
        model.engagementSettings = EngagementSettings(
            timeZone: "UTC",
            streakReminderEnabled: true,
            newClubBookNotificationsEnabled: false
        )
        let script = PushRequestScript()
        install(script: script)
        defer { MockURLProtocol.asyncRequestHandler = nil }

        model.setStreakReminder(false, language: .englishUS)
        model.setNewClubBookNotifications(true, language: .englishUS)
        await Task.yield()

        XCTAssertTrue(model.engagementSettings?.streakReminderEnabled == true)
        XCTAssertFalse(model.engagementSettings?.newClubBookNotificationsEnabled == true)
        XCTAssertFalse(model.isUpdating)
        let methods = await script.methods()
        XCTAssertEqual(methods, [])
    }

    func testOptInKeepsConsentEnabledWhenPushProviderIsUnavailable() async throws {
        let authService = try makeAuthService()
        authService.currentUser = AuthUser(
            id: "account-1",
            name: "Reader",
            email: "reader@example.com",
            emailVerified: true,
            image: nil
        )
        let synchronizer = makeSynchronizer(client: nil, credentials: InMemoryPushCredentialStore())
        let model = PushSettingsModel(
            authService: authService,
            pushSynchronizer: synchronizer,
            engagementService: EngagementSettingsService(client: authService.apiClient),
            runtime: NotificationPermissionRuntimeStub(status: .authorized)
        )
        model.engagementSettings = EngagementSettings(timeZone: "UTC")
        let script = EngagementRequestScript()
        install(engagementScript: script)
        defer { MockURLProtocol.asyncRequestHandler = nil }

        model.setNotificationsEnabled(true, language: AppLanguage.englishUS)
        try await waitForPushModelToSettle(model)

        XCTAssertTrue(model.notificationsEnabled)
        XCTAssertEqual(model.errorMessage, BookclubCopy(language: .englishUS).notificationsUnavailable)
        let requests = await script.requests()
        XCTAssertFalse(requests.contains { $0.method == "PUT" })
    }

    func testMilestoneToggleSendsOnlyTheMilestoneChangeAndKeepsTheOtherSettings() async throws {
        let authService = try makeAuthService()
        authService.currentUser = AuthUser(
            id: "account-1",
            name: "Reader",
            email: "reader@example.com",
            emailVerified: true,
            image: nil
        )
        let model = PushSettingsModel(
            authService: authService,
            pushSynchronizer: makeSynchronizer(client: nil, credentials: InMemoryPushCredentialStore()),
            engagementService: EngagementSettingsService(client: authService.apiClient),
            runtime: NotificationPermissionRuntimeStub(status: .authorized)
        )
        model.notificationsEnabled = true
        model.engagementSettings = EngagementSettings(
            timeZone: "UTC",
            streakReminderEnabled: false,
            newClubBookNotificationsEnabled: true
        )
        XCTAssertTrue(model.engagementSettings?.milestoneNotificationEnabled == true)
        let script = EngagementRequestScript()
        install(engagementScript: script)
        defer { MockURLProtocol.asyncRequestHandler = nil }

        model.setMilestoneNotifications(false, language: .englishUS)
        try await waitForPushModelToSettle(model)

        let requests = await script.requests()
        XCTAssertEqual(requests.map(\.method), ["PATCH"])
        let body = try XCTUnwrap(requests.first?.body)
        let json = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: Any])
        XCTAssertEqual(json["milestoneNotificationEnabled"] as? Bool, false)
        XCTAssertEqual(json["streakReminderEnabled"] as? Bool, false)
        XCTAssertEqual(json["newClubBookNotificationsEnabled"] as? Bool, true)
    }

    func testEngagementSettingsDecodeMilestoneFlag() throws {
        let present = Data(#"{"timeZone":"UTC","streakReminderEnabled":true,"streakReminderLocalHour":20,"newClubBookNotificationsEnabled":true,"milestoneNotificationEnabled":false,"lastPresentedChangelogSequence":1}"#.utf8)
        XCTAssertFalse(try JSONDecoder().decode(EngagementSettings.self, from: present).milestoneNotificationEnabled)
        let absent = Data(#"{"timeZone":"UTC","streakReminderEnabled":true,"streakReminderLocalHour":20,"newClubBookNotificationsEnabled":true,"lastPresentedChangelogSequence":1}"#.utf8)
        XCTAssertTrue(try JSONDecoder().decode(EngagementSettings.self, from: absent).milestoneNotificationEnabled)
    }

    func testFirstLaunchPromptClaimsBeforeRequestForAllowAndDeny() async {
        for requestResult in [true, false] {
            let defaults = UserDefaults(suiteName: "notification-prompt.\(UUID().uuidString)")!
            let settings = AppSettings(
                defaults: defaults,
                profileImages: ProfileImageStore(
                    directory: FileManager.default.temporaryDirectory
                        .appendingPathComponent(UUID().uuidString)
                )
            )
            let runtime = NotificationPermissionRuntimeStub(
                status: .notDetermined,
                requestResult: requestResult
            )
            runtime.onRequest = {
                XCTAssertTrue(settings.notificationPermissionPromptV1Attempted)
                XCTAssertTrue(defaults.bool(forKey: "settings.notificationPermissionPrompt.v1.attempted"))
            }
            let coordinator = FirstLaunchNotificationPermissionCoordinator(
                runtime: runtime,
                isSuppressed: { false }
            )

            await coordinator.attemptIfNeeded(settings: settings)

            XCTAssertEqual(runtime.statusQueryCount, 1)
            XCTAssertEqual(runtime.requestCount, 1)
            XCTAssertTrue(settings.notificationPermissionPromptV1Attempted)
            XCTAssertEqual(
                defaults.bool(forKey: "settings.notificationPermissionPrompt.v1.attempted"),
                true
            )
        }
    }

    func testFirstLaunchPromptMarksAlreadyDeterminedStateWithoutRequesting() async {
        let settings = makePromptSettings()
        let runtime = NotificationPermissionRuntimeStub(status: .denied)
        let coordinator = FirstLaunchNotificationPermissionCoordinator(
            runtime: runtime,
            isSuppressed: { false }
        )

        await coordinator.attemptIfNeeded(settings: settings)

        XCTAssertEqual(runtime.statusQueryCount, 1)
        XCTAssertEqual(runtime.requestCount, 0)
        XCTAssertTrue(settings.notificationPermissionPromptV1Attempted)
    }

    func testFirstLaunchPromptDoesNotRepeatAfterRelaunchOrDuplicateLaunch() async {
        let defaults = UserDefaults(suiteName: "notification-prompt.\(UUID().uuidString)")!
        let firstSettings = AppSettings(
            defaults: defaults,
            profileImages: ProfileImageStore(
                directory: FileManager.default.temporaryDirectory
                    .appendingPathComponent(UUID().uuidString)
            )
        )
        let firstRuntime = NotificationPermissionRuntimeStub(status: .notDetermined)
        let firstCoordinator = FirstLaunchNotificationPermissionCoordinator(
            runtime: firstRuntime,
            isSuppressed: { false }
        )
        await firstCoordinator.attemptIfNeeded(settings: firstSettings)
        await firstCoordinator.attemptIfNeeded(settings: firstSettings)

        let relaunchedSettings = AppSettings(
            defaults: defaults,
            profileImages: ProfileImageStore(
                directory: FileManager.default.temporaryDirectory
                    .appendingPathComponent(UUID().uuidString)
            )
        )
        let relaunchedRuntime = NotificationPermissionRuntimeStub(status: .notDetermined)
        let relaunchedCoordinator = FirstLaunchNotificationPermissionCoordinator(
            runtime: relaunchedRuntime,
            isSuppressed: { false }
        )
        await relaunchedCoordinator.attemptIfNeeded(settings: relaunchedSettings)

        XCTAssertEqual(firstRuntime.requestCount, 1)
        XCTAssertEqual(relaunchedRuntime.requestCount, 0)
        XCTAssertTrue(relaunchedSettings.notificationPermissionPromptV1Attempted)
    }

    func testFirstLaunchPromptDoesNotCreateAccountConsent() async {
        let settings = makePromptSettings()
        let runtime = NotificationPermissionRuntimeStub(status: .notDetermined, requestResult: true)
        let coordinator = FirstLaunchNotificationPermissionCoordinator(
            runtime: runtime,
            isSuppressed: { false }
        )
        let credentials = InMemoryPushCredentialStore()
        let synchronizer = makeSynchronizer(client: nil, credentials: credentials)

        await coordinator.attemptIfNeeded(settings: settings)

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

    private func makePromptSettings() -> AppSettings {
        AppSettings(
            defaults: UserDefaults(suiteName: "notification-prompt.\(UUID().uuidString)")!,
            profileImages: ProfileImageStore(
                directory: FileManager.default.temporaryDirectory
                    .appendingPathComponent(UUID().uuidString)
            )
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

    private func install(engagementScript: EngagementRequestScript) {
        MockURLProtocol.asyncRequestHandler = { request in
            await engagementScript.record(request)
            let statusCode = request.httpMethod == "DELETE" ? 204 : 200
            let response = HTTPURLResponse(
                url: request.url!,
                statusCode: statusCode,
                httpVersion: nil,
                headerFields: nil
            )!
            let requestedTimeZone = MockURLProtocol.bodyData(for: request)
                .flatMap { try? JSONSerialization.jsonObject(with: $0) as? [String: Any] }?["timeZone"] as? String
            let timeZone = requestedTimeZone ?? "America/Sao_Paulo"
            let body = statusCode == 204
                ? Data()
                : Data(#"{"timeZone":"\#(timeZone)","streakReminderEnabled":true,"streakReminderLocalHour":20,"newClubBookNotificationsEnabled":true,"milestoneNotificationEnabled":true,"lastPresentedChangelogSequence":4}"#.utf8)
            return (response, body)
        }
    }

    private func waitForPushModelToSettle(_ model: PushSettingsModel) async throws {
        for _ in 0..<100 {
            if !model.isUpdating { return }
            try await Task.sleep(for: .milliseconds(10))
        }
        XCTFail("Push settings update did not settle")
    }
}

private struct EngagementRequest: Sendable {
    let method: String
    let body: Data?
}

private actor EngagementRequestScript {
    private var recordedRequests: [EngagementRequest] = []

    func record(_ request: URLRequest) {
        recordedRequests.append(
            EngagementRequest(
                method: request.httpMethod ?? "",
                body: MockURLProtocol.bodyData(for: request)
            )
        )
    }

    func requests() -> [EngagementRequest] { recordedRequests }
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
