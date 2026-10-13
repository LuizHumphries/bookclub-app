import Foundation
import Observation
import UIKit
import UserNotifications

#if STAGING
import FirebaseCore
import FirebaseInstallations
import FirebaseMessaging
#endif

extension Notification.Name {
    static let bookclubPushMappingReady = Notification.Name("bookclub.pushMappingReady")
    static let bookclubPushDestinationTapped = Notification.Name("bookclub.pushDestinationTapped")
}

enum PushSyncResult: Equatable, Sendable {
    case nothingToDo
    case registered
    case removed
    case permissionRequired
    case waitingForDeviceMapping
    case configurationUnavailable
    case retryableFailure
    case sessionChanged
}

/// The native permission boundary is separate from account-scoped push
/// registration. This lets the first-launch flow run while signed out and keeps
/// it straightforward to test without invoking the system prompt.
@MainActor
protocol NotificationPermissionRuntime: AnyObject {
    var isFirebaseMappingReady: Bool { get }
    func refreshAuthorizationStatus() async -> UNAuthorizationStatus
    func requestAuthorization() async -> Bool
}

protocol PushCredentialStore: AnyObject {
    func read(_ key: String) -> String?
    func write(_ key: String, value: String)
    func delete(_ key: String)
}

/// Push state contains no bearer or invitation material, but it still identifies an
/// installation. Keep it in a device-only Keychain item rather than UserDefaults.
final class KeychainPushCredentialStore: PushCredentialStore {
    private let service: String

    init(service: String = "com.bookclub.app.push") {
        self.service = service
    }

    func read(_ key: String) -> String? {
        try? KeychainTokenStore(service: service, account: key).read()
    }

    func write(_ key: String, value: String) {
        try? KeychainTokenStore(service: service, account: key).save(value)
    }

    func delete(_ key: String) {
        try? KeychainTokenStore(service: service, account: key).delete()
    }
}

final class InMemoryPushCredentialStore: PushCredentialStore {
    private var values: [String: String] = [:]

    func read(_ key: String) -> String? { values[key] }

    func write(_ key: String, value: String) { values[key] = value }

    func delete(_ key: String) { values.removeValue(forKey: key) }
}

protocol PushInstallationIDProviding: AnyObject, Sendable {
    var isConfigured: Bool { get }
    func installationID() async throws -> String
}

final class UnavailablePushInstallationIDProvider: PushInstallationIDProviding, @unchecked Sendable {
    let isConfigured = false

    func installationID() async throws -> String {
        throw PushInstallationError.unavailable
    }
}

enum PushInstallationError: Error {
    case unavailable
    case emptyInstallationID
}

#if STAGING
/// Firebase's FID is the only installation identifier the API accepts. The FCM token is
/// deliberately never persisted or sent through the application transport boundary.
final class FirebasePushInstallationIDProvider: PushInstallationIDProviding, @unchecked Sendable {
    var isConfigured: Bool { FirebaseApp.app() != nil }

    func installationID() async throws -> String {
        guard isConfigured else { throw PushInstallationError.unavailable }
        return try await withCheckedThrowingContinuation { continuation in
            Installations.installations().installationID { identifier, error in
                if let error {
                    continuation.resume(throwing: error)
                    return
                }
                guard let identifier, !identifier.isEmpty else {
                    continuation.resume(throwing: PushInstallationError.emptyInstallationID)
                    return
                }
                continuation.resume(returning: identifier)
            }
        }
    }
}
#endif

/// Serializes the server-owned settings and installation operations around the current
/// authenticated account. Every request checks that account again immediately after an
/// SDK callback, so a sign-out/account switch cannot register the next account's device.
@MainActor
final class PushInstallationSynchronizer {
    static let firebaseInstallationIDKey = "firebase_installation_id"
    static let registrationPendingKey = "push_registration_pending"
    static let registrationMutationKey = "push_registration_mutation"
    static let registrationAccountKey = "push_registration_account"
    static let registrationTimestampKey = "push_registration_timestamp"
    static let registrationInstallationIDKey = "push_registration_installation_id"
    static let registrationGenerationKey = "push_registration_generation"
    static let registrationMutationCreatedAtKey = "push_registration_mutation_created_at"
    static let consentKey = "push_consent"
    static let consentAccountKey = "push_consent_account"

    private let client: APIClient?
    private let credentials: PushCredentialStore
    private let installationIDProvider: PushInstallationIDProviding
    private let currentAccountID: () -> String?
    private let currentSessionGeneration: () -> UUID?
    private let nowMillis: () -> Int64
    private var operationGateHeld = false
    private var operationGateWaiters: [CheckedContinuation<Void, Never>] = []

    init(
        client: APIClient?,
        credentials: PushCredentialStore = KeychainPushCredentialStore(),
        installationIDProvider: PushInstallationIDProviding,
        currentAccountID: @escaping () -> String?,
        currentSessionGeneration: @escaping () -> UUID? = { nil },
        nowMillis: @escaping () -> Int64 = { Int64(Date().timeIntervalSince1970 * 1_000) }
    ) {
        self.client = client
        self.credentials = credentials
        self.installationIDProvider = installationIDProvider
        self.currentAccountID = currentAccountID
        self.currentSessionGeneration = currentSessionGeneration
        self.nowMillis = nowMillis
    }

    var isConfigured: Bool {
        client != nil && installationIDProvider.isConfigured
    }

    func hasConsent(accountID: String) -> Bool {
        credentials.read(Self.consentKey) == "true" &&
            credentials.read(Self.consentAccountKey) == accountID
    }

    func setConsent(accountID: String, enabled: Bool) {
        if enabled {
            credentials.write(Self.consentKey, value: "true")
            credentials.write(Self.consentAccountKey, value: accountID)
        } else {
            credentials.write(Self.consentKey, value: "false")
        }
    }

    func tokenDidChange() {
        guard credentials.read(Self.consentKey) == "true" else { return }
        guard let accountID = credentials.read(Self.consentAccountKey),
              !accountID.isEmpty,
              currentAccountID() == accountID else { return }
        markPending(
            operation: .upsert,
            accountID: accountID,
            generation: currentSessionGeneration()
        )
    }

    func enable(
        accountID: String,
        permissionGranted: Bool,
        deviceMappingReady: Bool
    ) async throws -> PushSyncResult {
        guard permissionGranted else { return .permissionRequired }
        let expectedGeneration = currentSessionGeneration()
        guard currentAccountID() == accountID else { return .sessionChanged }
        setConsent(accountID: accountID, enabled: true)
        markPending(operation: .upsert, accountID: accountID, generation: expectedGeneration)
        guard deviceMappingReady else { return .waitingForDeviceMapping }
        return try await synchronize(
            accountID: accountID,
            permissionGranted: permissionGranted,
            deviceMappingReady: deviceMappingReady,
            expectedGeneration: expectedGeneration
        )
    }

    /// Removes the account's installation before local sign-out. A response-less failure
    /// leaves the exact delete mutation pending for the next authenticated retry.
    func disable(accountID: String) async throws -> PushSyncResult {
        let expectedGeneration = currentSessionGeneration()
        guard currentAccountID() == accountID else { return .sessionChanged }
        setConsent(accountID: accountID, enabled: false)
        markPending(operation: .delete, accountID: accountID, generation: expectedGeneration)
        return try await remove(accountID: accountID, expectedGeneration: expectedGeneration)
    }

    func synchronize(
        accountID: String,
        permissionGranted: Bool,
        deviceMappingReady: Bool
    ) async throws -> PushSyncResult {
        let expectedGeneration = currentSessionGeneration()
        return try await synchronize(
            accountID: accountID,
            permissionGranted: permissionGranted,
            deviceMappingReady: deviceMappingReady,
            expectedGeneration: expectedGeneration
        )
    }

    private func synchronize(
        accountID: String,
        permissionGranted: Bool,
        deviceMappingReady: Bool,
        expectedGeneration: UUID?
    ) async throws -> PushSyncResult {
        try await withOperationGate {
            guard self.currentAccountID() == accountID,
                  self.currentSessionGeneration() == expectedGeneration else {
                return .sessionChanged
            }
            return try await self.synchronizeInternal(
                accountID: accountID,
                permissionGranted: permissionGranted,
                deviceMappingReady: deviceMappingReady,
                expectedGeneration: expectedGeneration
            )
        }
    }

    private func synchronizeInternal(
        accountID: String,
        permissionGranted: Bool,
        deviceMappingReady: Bool,
        expectedGeneration: UUID?
    ) async throws -> PushSyncResult {
        guard currentAccountID() == accountID,
              currentSessionGeneration() == expectedGeneration else { return .sessionChanged }

        guard hasConsent(accountID: accountID) else {
            if pendingOperation(accountID: accountID) == .delete {
                return try await removeInternal(
                    accountID: accountID,
                    expectedGeneration: expectedGeneration
                )
            }
            return .nothingToDo
        }
        guard permissionGranted else {
            setConsent(accountID: accountID, enabled: false)
            markPending(operation: .delete, accountID: accountID, generation: expectedGeneration)
            return try await removeInternal(
                accountID: accountID,
                expectedGeneration: expectedGeneration
            )
        }
        guard deviceMappingReady else { return .waitingForDeviceMapping }
        guard let client, installationIDProvider.isConfigured else { return .configurationUnavailable }

        // The authentication generation was captured before this operation entered the
        // serial gate. A FID callback can complete after sign-out and a fresh login for
        // the same account, so the guard after the SDK await is mandatory.
        let installationID: String
        do {
            installationID = try await installationIDProvider.installationID()
        } catch is CancellationError {
            throw CancellationError()
        } catch {
            return .retryableFailure
        }

        // The FID callback may complete after the reader signs out or another account
        // signs in. Re-check both boundaries before the bearer request.
        guard currentAccountID() == accountID,
              currentSessionGeneration() == expectedGeneration,
              hasConsent(accountID: accountID) else {
            return .sessionChanged
        }

        let previousID = credentials.read(Self.firebaseInstallationIDKey)
        let currentGeneration = expectedGeneration
        let previousGeneration = credentials.read(Self.registrationGenerationKey).flatMap(UUID.init(uuidString:))
        let lastSynced = credentials.read(Self.registrationTimestampKey).flatMap(Int64.init) ?? 0
        let stale = nowMillis() - lastSynced >= Self.registrationRefreshMillis
        let pending = pendingOperation(accountID: accountID) == .upsert
        guard pending || installationID != previousID || stale || currentGeneration != previousGeneration else {
            return .nothingToDo
        }

        let mutationID = pendingMutation(
            accountID: accountID,
            operation: .upsert,
            installationID: installationID,
            generation: currentGeneration
        )
        // Record the exact payload before the bearer request. This both repairs an
        // expired three-day idempotency journal with a fresh ID and lets a successful
        // request clear only the intent it actually sent.
        markPending(
            operation: .upsert,
            accountID: accountID,
            mutationID: mutationID,
            installationID: installationID,
            generation: currentGeneration
        )
        do {
            guard currentAccountID() == accountID,
                  currentSessionGeneration() == currentGeneration,
                  hasConsent(accountID: accountID) else {
                return .sessionChanged
            }
            try await client.put(
                path: "v1/push-installations/current",
                body: PushInstallationRequest(
                    platform: "ios",
                    firebaseInstallationId: installationID,
                    clientMutationId: mutationID
                ),
                authenticated: true
            )
            guard currentAccountID() == accountID,
                  currentSessionGeneration() == currentGeneration else { return .sessionChanged }
            credentials.write(Self.firebaseInstallationIDKey, value: installationID)
            credentials.write(Self.registrationTimestampKey, value: String(nowMillis()))
            if let currentGeneration {
                credentials.write(Self.registrationGenerationKey, value: currentGeneration.uuidString)
            }
            if journalMatches(
                accountID: accountID,
                operation: .upsert,
                mutationID: mutationID,
                installationID: installationID,
                generation: currentGeneration
            ) {
                clearJournal()
            }
            return .registered
        } catch is CancellationError {
            throw CancellationError()
        } catch {
            // A disable or a newer token event may have journaled another intent
            // while this request was in flight. Preserve that newer operation.
            guard !hasNewerJournal(accountID: accountID, mutationID: mutationID) else {
                return .retryableFailure
            }
            markPending(
                operation: .upsert,
                accountID: accountID,
                mutationID: mutationID,
                installationID: installationID,
                generation: currentGeneration
            )
            return .retryableFailure
        }
    }

    private func remove(
        accountID: String,
        expectedGeneration: UUID?
    ) async throws -> PushSyncResult {
        try await withOperationGate {
            guard self.currentAccountID() == accountID,
                  self.currentSessionGeneration() == expectedGeneration else {
                return .sessionChanged
            }
            return try await self.removeInternal(
                accountID: accountID,
                expectedGeneration: expectedGeneration
            )
        }
    }

    private func removeInternal(
        accountID: String,
        expectedGeneration: UUID?
    ) async throws -> PushSyncResult {
        guard let client else { return .configurationUnavailable }
        guard currentAccountID() == accountID,
              currentSessionGeneration() == expectedGeneration else { return .sessionChanged }
        let generation = expectedGeneration

        let mutationID = pendingMutation(
            accountID: accountID,
            operation: .delete,
            installationID: nil,
            generation: generation
        )
        markPending(
            operation: .delete,
            accountID: accountID,
            mutationID: mutationID,
            installationID: nil,
            generation: generation
        )
        do {
            guard currentAccountID() == accountID,
                  currentSessionGeneration() == generation else { return .sessionChanged }
            try await client.delete(
                path: "v1/push-installations/current",
                body: PushDeleteInstallationRequest(clientMutationId: mutationID),
                authenticated: true
            )
            guard currentAccountID() == accountID,
                  currentSessionGeneration() == generation else { return .sessionChanged }
            credentials.delete(Self.firebaseInstallationIDKey)
            credentials.delete(Self.registrationTimestampKey)
            if journalMatches(
                accountID: accountID,
                operation: .delete,
                mutationID: mutationID,
                installationID: nil,
                generation: generation
            ) {
                clearJournal()
            }
            return .removed
        } catch is CancellationError {
            throw CancellationError()
        } catch {
            guard !hasNewerJournal(accountID: accountID, mutationID: mutationID) else {
                return .retryableFailure
            }
            markPending(
                operation: .delete,
                accountID: accountID,
                mutationID: mutationID,
                installationID: nil,
                generation: generation
            )
            return .retryableFailure
        }
    }

    private enum RegistrationOperation: String {
        case upsert
        case delete
    }

    private func pendingOperation(accountID: String) -> RegistrationOperation? {
        guard credentials.read(Self.registrationAccountKey) == accountID else { return nil }
        return RegistrationOperation(rawValue: credentials.read(Self.registrationPendingKey) ?? "")
    }

    private func pendingMutation(
        accountID: String,
        operation: RegistrationOperation,
        installationID: String?,
        generation: UUID?
    ) -> String {
        guard pendingOperation(accountID: accountID) == operation else { return UUID().uuidString }
        if operation == .upsert,
           credentials.read(Self.registrationInstallationIDKey) != installationID {
            return UUID().uuidString
        }
        if credentials.read(Self.registrationGenerationKey) != generation?.uuidString {
            return UUID().uuidString
        }
        guard let createdAt = credentials.read(Self.registrationMutationCreatedAtKey).flatMap(Int64.init),
              nowMillis() - createdAt < Self.mutationRetentionMillis else {
            return UUID().uuidString
        }
        return credentials.read(Self.registrationMutationKey).flatMap {
            $0.isEmpty ? nil : $0
        } ?? UUID().uuidString
    }

    private func journalMatches(
        accountID: String,
        operation: RegistrationOperation,
        mutationID: String,
        installationID: String?,
        generation: UUID?
    ) -> Bool {
        pendingOperation(accountID: accountID) == operation &&
            credentials.read(Self.registrationMutationKey) == mutationID &&
            credentials.read(Self.registrationInstallationIDKey) == installationID &&
            credentials.read(Self.registrationGenerationKey) == generation?.uuidString
    }

    private func hasNewerJournal(accountID: String, mutationID: String) -> Bool {
        guard credentials.read(Self.registrationAccountKey) == accountID else { return false }
        guard pendingOperation(accountID: accountID) != nil else { return false }
        return credentials.read(Self.registrationMutationKey) != mutationID
    }

    private func markPending(
        operation: RegistrationOperation,
        accountID: String,
        mutationID: String = UUID().uuidString,
        installationID: String? = nil,
        generation: UUID? = nil
    ) {
        guard !accountID.isEmpty else { return }
        let isSameMutation = credentials.read(Self.registrationAccountKey) == accountID &&
            credentials.read(Self.registrationPendingKey) == operation.rawValue &&
            credentials.read(Self.registrationMutationKey) == mutationID
        credentials.write(Self.registrationPendingKey, value: operation.rawValue)
        credentials.write(Self.registrationAccountKey, value: accountID)
        credentials.write(Self.registrationMutationKey, value: mutationID)
        if let installationID {
            credentials.write(Self.registrationInstallationIDKey, value: installationID)
        } else {
            credentials.delete(Self.registrationInstallationIDKey)
        }
        if let generation {
            credentials.write(Self.registrationGenerationKey, value: generation.uuidString)
        } else {
            credentials.delete(Self.registrationGenerationKey)
        }
        if !isSameMutation {
            credentials.write(
                Self.registrationMutationCreatedAtKey,
                value: String(nowMillis())
            )
        } else if credentials.read(Self.registrationMutationCreatedAtKey) == nil {
            // Repair journals written by an older build without extending their
            // lifetime beyond this retry window.
            credentials.write(Self.registrationMutationCreatedAtKey, value: String(nowMillis()))
        }
    }

    private func clearJournal() {
        credentials.delete(Self.registrationPendingKey)
        credentials.delete(Self.registrationAccountKey)
        credentials.delete(Self.registrationMutationKey)
        credentials.delete(Self.registrationInstallationIDKey)
        credentials.delete(Self.registrationGenerationKey)
        credentials.delete(Self.registrationMutationCreatedAtKey)
    }

    private func withOperationGate<T>(
        _ operation: () async throws -> T
    ) async throws -> T {
        await acquireOperationGate()
        do {
            let result = try await operation()
            releaseOperationGate()
            return result
        } catch {
            releaseOperationGate()
            throw error
        }
    }

    private func acquireOperationGate() async {
        if !operationGateHeld {
            operationGateHeld = true
            return
        }
        await withCheckedContinuation { continuation in
            operationGateWaiters.append(continuation)
        }
    }

    private func releaseOperationGate() {
        if let waiter = operationGateWaiters.first {
            operationGateWaiters.removeFirst()
            waiter.resume()
        } else {
            operationGateHeld = false
        }
    }

    private static let registrationRefreshMillis: Int64 = 24 * 60 * 60 * 1_000
    private static let mutationRetentionMillis: Int64 = 3 * 24 * 60 * 60 * 1_000
}

private struct PushInstallationRequest: Encodable {
    let platform: String
    let firebaseInstallationId: String
    let clientMutationId: String
}

private struct PushDeleteInstallationRequest: Encodable {
    let clientMutationId: String
}

struct EngagementSettings: Codable, Equatable, Sendable {
    let timeZone: String
    let streakReminderEnabled: Bool
    let streakReminderLocalHour: Int
    let newClubBookNotificationsEnabled: Bool
    let milestoneNotificationEnabled: Bool
    let lastPresentedChangelogSequence: Int

    init(
        timeZone: String = TimeZone.current.identifier,
        streakReminderEnabled: Bool = true,
        streakReminderLocalHour: Int = 20,
        newClubBookNotificationsEnabled: Bool = true,
        milestoneNotificationEnabled: Bool = true,
        lastPresentedChangelogSequence: Int = 0
    ) {
        self.timeZone = timeZone
        self.streakReminderEnabled = streakReminderEnabled
        self.streakReminderLocalHour = streakReminderLocalHour
        self.newClubBookNotificationsEnabled = newClubBookNotificationsEnabled
        self.milestoneNotificationEnabled = milestoneNotificationEnabled
        self.lastPresentedChangelogSequence = lastPresentedChangelogSequence
    }

    private enum CodingKeys: String, CodingKey {
        case timeZone, streakReminderEnabled, streakReminderLocalHour
        case newClubBookNotificationsEnabled, milestoneNotificationEnabled, lastPresentedChangelogSequence
    }

    init(from decoder: any Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        self.init(
            timeZone: try container.decode(String.self, forKey: .timeZone),
            streakReminderEnabled: try container.decode(Bool.self, forKey: .streakReminderEnabled),
            streakReminderLocalHour: try container.decode(Int.self, forKey: .streakReminderLocalHour),
            newClubBookNotificationsEnabled: try container.decode(Bool.self, forKey: .newClubBookNotificationsEnabled),
            // Additive field: an older API response has no milestone flag and means "on".
            milestoneNotificationEnabled: try container.decodeIfPresent(Bool.self, forKey: .milestoneNotificationEnabled) ?? true,
            lastPresentedChangelogSequence: try container.decode(Int.self, forKey: .lastPresentedChangelogSequence)
        )
    }
}

/// Session-local state for the release note modal. Presentation is intentionally read-only:
/// the durable marker is written only after the reader taps the final completion action.
/// The pending state is scoped to an account because the same model can survive an account
/// switch while the authenticated shell is being rebuilt.
struct ChangelogPresentationState: Equatable, Sendable {
    private(set) var isPresented = false
    private(set) var accountID: String?

    mutating func observe(
        accountID: String,
        lastPresentedSequence: Int,
        currentSequence: Int = ChangelogPresentation.currentSequence,
        isSuppressed: Bool
    ) {
        if self.accountID != accountID {
            self.accountID = accountID
            isPresented = false
        }
        isPresented = !isSuppressed && lastPresentedSequence < currentSequence
    }

    mutating func acknowledged() {
        isPresented = false
    }

    /// A failed final acknowledgement leaves the modal eligible for a retry.
    mutating func retry() { isPresented = true }
}

/// The shell may only put the release note alert on screen when all higher-priority
/// native surfaces have yielded presentation ownership. Keeping this as a pure value
/// makes the gate easy to exercise without constructing a SwiftUI hierarchy.
struct ChangelogPresentationGate: Equatable, Sendable {
    let sceneIsActive: Bool
    let hasPendingPresentation: Bool
    let badgeAwardIsPresented: Bool
    let badgeAwardPresentationIsReady: Bool
    let mutationReconciliationIsRequired: Bool
    let invitationIsPresented: Bool

    var canPresent: Bool {
        sceneIsActive &&
            hasPendingPresentation &&
            !badgeAwardIsPresented &&
            !badgeAwardPresentationIsReady &&
            !mutationReconciliationIsRequired &&
            !invitationIsPresented
    }
}

@MainActor
final class EngagementSettingsService {
    private let client: APIClient

    init(client: APIClient) {
        self.client = client
    }

    func get() async throws -> EngagementSettings {
        try await client.get(
            path: "v1/engagement-settings",
            cachePolicy: .reloadIgnoringLocalCacheData,
            response: EngagementSettings.self,
            authenticated: true
        ).value
    }

    func update(_ settings: EngagementSettings, mutationID: String = UUID().uuidString) async throws -> EngagementSettings {
        try await update(
            timeZone: settings.timeZone,
            streakReminderEnabled: settings.streakReminderEnabled,
            streakReminderLocalHour: settings.streakReminderLocalHour,
            newClubBookNotificationsEnabled: settings.newClubBookNotificationsEnabled,
            milestoneNotificationEnabled: settings.milestoneNotificationEnabled,
            lastPresentedChangelogSequence: settings.lastPresentedChangelogSequence,
            mutationID: mutationID
        )
    }

    func updateTimeZone(_ timeZone: String, mutationID: String = UUID().uuidString) async throws -> EngagementSettings {
        try await update(timeZone: timeZone, mutationID: mutationID)
    }

    /// Persists the highest changelog sequence shown by this client. The API applies
    /// greatest(existing, supplied), so retries and concurrent devices never regress it.
    func updateChangelogSequence(_ sequence: Int, mutationID: String = UUID().uuidString) async throws -> EngagementSettings {
        try await update(lastPresentedChangelogSequence: sequence, mutationID: mutationID)
    }

    private func update(
        timeZone: String? = nil,
        streakReminderEnabled: Bool? = nil,
        streakReminderLocalHour: Int? = nil,
        newClubBookNotificationsEnabled: Bool? = nil,
        milestoneNotificationEnabled: Bool? = nil,
        lastPresentedChangelogSequence: Int? = nil,
        mutationID: String
    ) async throws -> EngagementSettings {
        try await client.patch(
            path: "v1/engagement-settings",
            body: EngagementSettingsRequest(
                timeZone: timeZone,
                streakReminderEnabled: streakReminderEnabled,
                streakReminderLocalHour: streakReminderLocalHour,
                newClubBookNotificationsEnabled: newClubBookNotificationsEnabled,
                milestoneNotificationEnabled: milestoneNotificationEnabled,
                lastPresentedChangelogSequence: lastPresentedChangelogSequence,
                clientMutationId: mutationID
            ),
            response: EngagementSettings.self,
            authenticated: true
        ).value
    }
}

private struct EngagementSettingsRequest: Encodable {
    let timeZone: String?
    let streakReminderEnabled: Bool?
    let streakReminderLocalHour: Int?
    let newClubBookNotificationsEnabled: Bool?
    let milestoneNotificationEnabled: Bool?
    let lastPresentedChangelogSequence: Int?
    let clientMutationId: String

    private enum CodingKeys: String, CodingKey {
        case timeZone
        case streakReminderEnabled
        case streakReminderLocalHour
        case newClubBookNotificationsEnabled
        case milestoneNotificationEnabled
        case lastPresentedChangelogSequence
        case clientMutationId
    }

    func encode(to encoder: any Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encodeIfPresent(timeZone, forKey: .timeZone)
        try container.encodeIfPresent(streakReminderEnabled, forKey: .streakReminderEnabled)
        try container.encodeIfPresent(streakReminderLocalHour, forKey: .streakReminderLocalHour)
        try container.encodeIfPresent(
            newClubBookNotificationsEnabled,
            forKey: .newClubBookNotificationsEnabled
        )
        try container.encodeIfPresent(milestoneNotificationEnabled, forKey: .milestoneNotificationEnabled)
        try container.encodeIfPresent(
            lastPresentedChangelogSequence,
            forKey: .lastPresentedChangelogSequence
        )
        try container.encode(clientMutationId, forKey: .clientMutationId)
    }
}

#if STAGING
@MainActor
final class PushNotificationCoordinator: NSObject, NotificationPermissionRuntime {
    static let shared = PushNotificationCoordinator()

    private(set) var isConfigured = false
    private(set) var isFirebaseMappingReady = false
    private(set) var authorizationStatus: UNAuthorizationStatus = .notDetermined

    func configure() {
        guard !isConfigured else { return }
        guard Bundle.main.url(forResource: "GoogleService-Info", withExtension: "plist") != nil else {
            return
        }
        if FirebaseApp.app() == nil {
            FirebaseApp.configure()
        }
        Messaging.messaging().delegate = self
        UNUserNotificationCenter.current().delegate = self
        isConfigured = true
        hasFCMToken = Messaging.messaging().fcmToken?.isEmpty == false
        Task { _ = await refreshAuthorizationStatus() }
    }

    func refreshAuthorizationStatus() async -> UNAuthorizationStatus {
        let status = await UNUserNotificationCenter.current().notificationSettings().authorizationStatus
        authorizationStatus = status
        if status == .authorized || status == .provisional || status == .ephemeral {
            // A cached FCM token alone does not prove that this launch's APNs token is
            // associated. Ask APNs on every authorized foreground/launch pass.
            UIApplication.shared.registerForRemoteNotifications()
        }
        return status
    }

    func requestAuthorization() async -> Bool {
        let currentStatus = await refreshAuthorizationStatus()
        guard currentStatus == .notDetermined else {
            return currentStatus == .authorized ||
                currentStatus == .provisional ||
                currentStatus == .ephemeral
        }
        let granted: Bool
        do {
            granted = try await UNUserNotificationCenter.current().requestAuthorization(
                options: [.alert, .badge, .sound]
            )
        } catch is CancellationError {
            return false
        } catch {
            return false
        }
        guard granted else {
            _ = await refreshAuthorizationStatus()
            return false
        }
        UIApplication.shared.registerForRemoteNotifications()
        _ = await refreshAuthorizationStatus()
        return true
    }

    func didRegisterForRemoteNotifications(deviceToken: Data) {
        guard isConfigured else { return }
        Messaging.messaging().apnsToken = deviceToken
        hasAPNsToken = true
        hasFCMToken = Messaging.messaging().fcmToken?.isEmpty == false
        mappingDidBecomeReady()
    }

    func didFailToRegisterForRemoteNotifications() {
        // The next foreground pass can retry registration after Settings changes. The
        // error itself is intentionally not logged because the SDK may include device data.
    }

    func handleNotificationTap(userInfo: [AnyHashable: Any]) {
        guard let payload = PushPayload.parse(userInfo: userInfo) else { return }
        handleNotificationTap(destination: payload.destination)
    }

    private func handleNotificationTap(destination: PushDestination) {
        pendingDestination = destination
        NotificationCenter.default.post(name: .bookclubPushDestinationTapped, object: nil)
    }

    func consumePendingDestination() -> PushDestination? {
        defer { pendingDestination = nil }
        return pendingDestination
    }

    private var pendingDestination: PushDestination?
    private var hasAPNsToken = false
    private var hasFCMToken = false

    private func mappingDidBecomeReady() {
        isFirebaseMappingReady = hasAPNsToken && hasFCMToken
        guard isFirebaseMappingReady else { return }
        // Post every token/APNs association event. Firebase can rotate the FCM token
        // while consent remains enabled and the next pass must re-register the FID.
        NotificationCenter.default.post(name: .bookclubPushMappingReady, object: nil)
    }
}

extension PushNotificationCoordinator: MessagingDelegate {
    nonisolated func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        // Keep the FCM token inside Firebase. The API receives only the FID after this
        // callback proves that the APNs/FCM mapping is ready.
        guard fcmToken?.isEmpty == false else { return }
        Task { @MainActor [weak self] in
            self?.hasFCMToken = true
            self?.mappingDidBecomeReady()
        }
    }
}

@MainActor
extension PushNotificationCoordinator: UNUserNotificationCenterDelegate {
    nonisolated func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .badge, .sound])
    }

    nonisolated func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        let destination = PushPayload.parse(
            userInfo: response.notification.request.content.userInfo
        )?.destination
        completionHandler()
        guard let destination else { return }
        Task { @MainActor [weak self] in
            self?.handleNotificationTap(destination: destination)
        }
    }
}
#else
@MainActor
final class PushNotificationCoordinator: NotificationPermissionRuntime {
    static let shared = PushNotificationCoordinator()
    let isConfigured = false
    let isFirebaseMappingReady = false
    private(set) var authorizationStatus: UNAuthorizationStatus = .notDetermined
    func configure() {}

    func refreshAuthorizationStatus() async -> UNAuthorizationStatus {
        let status = await UNUserNotificationCenter.current()
            .notificationSettings()
            .authorizationStatus
        authorizationStatus = status
        return status
    }

    func requestAuthorization() async -> Bool {
        let currentStatus = await refreshAuthorizationStatus()
        guard currentStatus == .notDetermined else {
            return currentStatus == .authorized ||
                currentStatus == .provisional ||
                currentStatus == .ephemeral
        }
        do {
            let granted = try await UNUserNotificationCenter.current().requestAuthorization(
                options: [.alert, .badge, .sound]
            )
            _ = await refreshAuthorizationStatus()
            return granted
        } catch is CancellationError {
            return false
        } catch {
            return false
        }
    }
    func consumePendingDestination() -> PushDestination? { nil }
}
#endif

enum NotificationPermissionPromptEnvironment {
    /// SwiftUI previews and XCTest host processes must never display a native
    /// permission sheet while rendering or exercising product views.
    static func isSuppressed() -> Bool {
        ProcessInfo.processInfo.environment["XCODE_RUNNING_FOR_PREVIEWS"] == "1" ||
            NSClassFromString("XCTestCase") != nil
    }
}

/// Owns the device-level first-launch prompt gate. The attempted marker is written
/// before the OS request so a dismissal, interruption, or relaunch cannot prompt a
/// second time. Account consent remains separate and is still required before any
/// authenticated installation registration.
@MainActor
final class FirstLaunchNotificationPermissionCoordinator {
    static let shared = FirstLaunchNotificationPermissionCoordinator()

    private let runtime: any NotificationPermissionRuntime
    private let isSuppressed: () -> Bool
    private var attemptInFlight = false

    init(
        runtime: any NotificationPermissionRuntime = PushNotificationCoordinator.shared,
        isSuppressed: @escaping () -> Bool = NotificationPermissionPromptEnvironment.isSuppressed
    ) {
        self.runtime = runtime
        self.isSuppressed = isSuppressed
    }

    func attemptIfNeeded(settings: AppSettings) async {
        guard !attemptInFlight, !isSuppressed() else { return }
        attemptInFlight = true
        defer { attemptInFlight = false }

        let status = await runtime.refreshAuthorizationStatus()
        guard status == .notDetermined else {
            // An existing OS decision is already authoritative. Record the launch
            // flow as complete without trying to manufacture another dialog.
            _ = settings.claimNotificationPermissionPromptV1()
            return
        }

        // This write intentionally precedes requestAuthorization().
        guard settings.claimNotificationPermissionPromptV1() else { return }
        _ = await runtime.requestAuthorization()
    }
}

/// NotificationCenter's opaque observer token is Objective-C-owned and therefore not
/// Sendable under Swift 6. Wrap its lifetime so the main-actor model can tear it down
/// without making the model's deinitializer cross an actor boundary.
private final class NotificationObserverToken: @unchecked Sendable {
    private let center: NotificationCenter
    private let token: NSObjectProtocol

    init(center: NotificationCenter, token: NSObjectProtocol) {
        self.center = center
        self.token = token
    }

    deinit {
        center.removeObserver(token)
    }
}

@MainActor
@Observable
final class PushSettingsModel {
    @ObservationIgnored private let authService: AuthService
    @ObservationIgnored private let pushSynchronizer: PushInstallationSynchronizer
    @ObservationIgnored private let engagementService: EngagementSettingsService
    @ObservationIgnored private let runtime: any NotificationPermissionRuntime
    @ObservationIgnored private var mappingObserver: NotificationObserverToken?

    var engagementSettings: EngagementSettings?
    var notificationsEnabled = false
    var permissionGranted = false
    var isConfigured = false
    var isLoading = false
    var isUpdating = false
    /// Becomes true after the authenticated settings load reports an unseen release. It
    /// remains true while the modal is visible and until its final acknowledgement wins.
    var changelogPresentationPending = false
    var changelogErrorMessage: String?
    var isChangelogAcknowledging = false
    @ObservationIgnored private var changelogPresentationState = ChangelogPresentationState()
    /// Once sign-out starts, no notification or engagement operation may be queued
    /// behind the installation delete. The shell reopens this fence if the overall
    /// sign-out attempt returns while the authenticated session is still present.
    private(set) var isSignOutInProgress = false
    var errorMessage: String?

    init(
        authService: AuthService,
        pushSynchronizer: PushInstallationSynchronizer,
        engagementService: EngagementSettingsService,
        runtime: any NotificationPermissionRuntime = PushNotificationCoordinator.shared
    ) {
        self.authService = authService
        self.pushSynchronizer = pushSynchronizer
        self.engagementService = engagementService
        self.runtime = runtime
        isConfigured = pushSynchronizer.isConfigured
        let observer = NotificationCenter.default.addObserver(
            forName: .bookclubPushMappingReady,
            object: nil,
            queue: .main
        ) { [weak self] _ in
            Task { @MainActor [weak self] in
                self?.pushSynchronizer.tokenDidChange()
                await self?.synchronizeIfPossible()
            }
        }
        mappingObserver = NotificationObserverToken(center: .default, token: observer)
    }

    func load(language: AppLanguage) async {
        guard !isSignOutInProgress,
              let accountID = authService.currentUser?.id else { return }
        let expectedGeneration = authService.sessionGeneration
        isConfigured = pushSynchronizer.isConfigured
        permissionGranted = await notificationPermissionGranted()
        guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }

        isLoading = true
        errorMessage = nil
        do {
            let settings = try await engagementService.get()
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else {
                isLoading = false
                return
            }
            engagementSettings = settings
            changelogPresentationState.observe(
                accountID: accountID,
                lastPresentedSequence: settings.lastPresentedChangelogSequence,
                isSuppressed: NotificationPermissionPromptEnvironment.isSuppressed()
            )
            changelogPresentationPending = changelogPresentationState.isPresented
            isLoading = false
            await synchronizeIfPossible()
        } catch is CancellationError {
            isLoading = false
            return
        } catch {
            isLoading = false
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
            errorMessage = BookclubCopy(language: language).notificationsLoadFailed
        }
    }

    /// Persists the changelog sequence only after the reader taps the final modal action.
    /// The modal stays open and its CTA remains disabled while this request is in flight.
    func acknowledgeChangelog(language: AppLanguage) {
        guard changelogPresentationPending,
              !isChangelogAcknowledging,
              let settings = engagementSettings,
              settings.lastPresentedChangelogSequence < ChangelogPresentation.currentSequence,
              let accountID = authService.currentUser?.id else { return }
        let expectedGeneration = authService.sessionGeneration
        changelogErrorMessage = nil
        isChangelogAcknowledging = true
        Task {
            do {
                let saved = try await engagementService.updateChangelogSequence(
                    ChangelogPresentation.currentSequence
                )
                guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
                engagementSettings = saved
                changelogPresentationState.acknowledged()
                changelogPresentationPending = false
                isChangelogAcknowledging = false
            } catch is CancellationError {
                isChangelogAcknowledging = false
                return
            } catch {
                guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
                // Keep the modal pending and recoverable. The request boundary is the
                // final CTA, so a failed write must never silently consume the release.
                isChangelogAcknowledging = false
                changelogErrorMessage = BookclubCopy(language: language).changelogUpdateFailed
                changelogPresentationState.retry()
                changelogPresentationPending = true
            }
        }
    }

    func setNotificationsEnabled(_ enabled: Bool, language: AppLanguage) {
        guard !isSignOutInProgress,
              !isUpdating,
              let accountID = authService.currentUser?.id,
              engagementSettings != nil else { return }
        let expectedGeneration = authService.sessionGeneration
        if !enabled {
            // The master preference is local consent. Category choices remain intact
            // so re-enabling notifications restores the reader's previous choices.
            notificationsEnabled = false
        }
        isUpdating = true
        Task {
            await updateNotifications(
                enabled,
                accountID: accountID,
                expectedGeneration: expectedGeneration,
                language: language
            )
        }
    }

    func setStreakReminder(_ enabled: Bool, language: AppLanguage) {
        guard !isSignOutInProgress,
              notificationsEnabled,
              let accountID = authService.currentUser?.id,
              let settings = engagementSettings,
              !isUpdating else { return }
        let expectedGeneration = authService.sessionGeneration
        var updated = settings
        updated = EngagementSettings(
            timeZone: settings.timeZone,
            streakReminderEnabled: enabled,
            streakReminderLocalHour: settings.streakReminderLocalHour,
            newClubBookNotificationsEnabled: settings.newClubBookNotificationsEnabled,
            milestoneNotificationEnabled: settings.milestoneNotificationEnabled,
            lastPresentedChangelogSequence: settings.lastPresentedChangelogSequence
        )
        isUpdating = true
        Task {
            await updateEngagement(
                updated,
                accountID: accountID,
                expectedGeneration: expectedGeneration,
                language: language
            )
        }
    }

    func setNewClubBookNotifications(_ enabled: Bool, language: AppLanguage) {
        guard !isSignOutInProgress,
              notificationsEnabled,
              let accountID = authService.currentUser?.id,
              let settings = engagementSettings,
              !isUpdating else { return }
        let expectedGeneration = authService.sessionGeneration
        let updated = EngagementSettings(
            timeZone: settings.timeZone,
            streakReminderEnabled: settings.streakReminderEnabled,
            streakReminderLocalHour: settings.streakReminderLocalHour,
            newClubBookNotificationsEnabled: enabled,
            milestoneNotificationEnabled: settings.milestoneNotificationEnabled,
            lastPresentedChangelogSequence: settings.lastPresentedChangelogSequence
        )
        isUpdating = true
        Task {
            await updateEngagement(
                updated,
                accountID: accountID,
                expectedGeneration: expectedGeneration,
                language: language
            )
        }
    }

    func setMilestoneNotifications(_ enabled: Bool, language: AppLanguage) {
        guard !isSignOutInProgress,
              notificationsEnabled,
              let accountID = authService.currentUser?.id,
              let settings = engagementSettings,
              !isUpdating else { return }
        let expectedGeneration = authService.sessionGeneration
        let updated = EngagementSettings(
            timeZone: settings.timeZone,
            streakReminderEnabled: settings.streakReminderEnabled,
            streakReminderLocalHour: settings.streakReminderLocalHour,
            newClubBookNotificationsEnabled: settings.newClubBookNotificationsEnabled,
            milestoneNotificationEnabled: enabled,
            lastPresentedChangelogSequence: settings.lastPresentedChangelogSequence
        )
        isUpdating = true
        Task {
            await updateEngagement(
                updated,
                accountID: accountID,
                expectedGeneration: expectedGeneration,
                language: language
            )
        }
    }

    func disableBeforeSignOut(accountID: String, expectedGeneration: UUID) async -> Bool {
        guard !isSignOutInProgress else { return false }
        // Close the fence before awaiting the delete. Mapping callbacks, foreground
        // refreshes, and already queued UI tasks must all observe it before they can
        // enqueue another settings or registration request.
        isSignOutInProgress = true
        guard sessionMatches(accountID: accountID, generation: expectedGeneration) else {
            isSignOutInProgress = false
            return false
        }
        do {
            _ = try await pushSynchronizer.disable(accountID: accountID)
            let canSignOut = sessionMatches(accountID: accountID, generation: expectedGeneration)
            if !canSignOut { isSignOutInProgress = false }
            return canSignOut
        } catch is CancellationError {
            isSignOutInProgress = false
            return false
        } catch {
            // The synchronizer has retained the delete intent. Local sign-out remains
            // available even when the server is temporarily unreachable.
            let canSignOut = sessionMatches(accountID: accountID, generation: expectedGeneration)
            if !canSignOut { isSignOutInProgress = false }
            return canSignOut
        }
    }

    /// Account sign-out may still fail after the installation delete succeeds. The
    /// shell calls this after the whole attempt returns so a retry can use the settings
    /// controls while the authenticated session is still present.
    func finishSignOutAttempt() {
        isSignOutInProgress = false
    }

    private func updateNotifications(
        _ enabled: Bool,
        accountID: String,
        expectedGeneration: UUID,
        language: AppLanguage
    ) async {
        errorMessage = nil
        defer { isUpdating = false }

        guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }

        if !enabled {
            do {
                let result = try await pushSynchronizer.disable(accountID: accountID)
                guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
                if result == .sessionChanged {
                    return
                }
                errorMessage = result == .retryableFailure
                    ? BookclubCopy(language: language).notificationsRetry
                    : nil
            } catch is CancellationError {
                return
            } catch {
                errorMessage = BookclubCopy(language: language).notificationsRetry
            }
            notificationsEnabled = false
            return
        }

        permissionGranted = await notificationPermissionGranted()
        guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
        if !permissionGranted {
            permissionGranted = await runtime.requestAuthorization()
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
        }
        guard permissionGranted else {
            errorMessage = BookclubCopy(language: language).notificationsPermissionRequired
            return
        }

        do {
            // Keep the account-wide category choices returned above. The opt-in patch
            // only records this device's current timezone before registration.
            try await updateTimeZoneForOptIn(
                accountID: accountID,
                expectedGeneration: expectedGeneration
            )
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
            let result = try await pushSynchronizer.enable(
                accountID: accountID,
                permissionGranted: true,
                deviceMappingReady: runtime.isFirebaseMappingReady
            )
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
            switch result {
            case .permissionRequired:
                errorMessage = BookclubCopy(language: language).notificationsPermissionRequired
                notificationsEnabled = false
            case .configurationUnavailable:
                errorMessage = BookclubCopy(language: language).notificationsUnavailable
                // Consent is the account/device preference; registration may be retried
                // when Firebase becomes available without changing the reader's choice.
                notificationsEnabled = true
            case .retryableFailure:
                errorMessage = BookclubCopy(language: language).notificationsRetry
                notificationsEnabled = true
            case .sessionChanged:
                return
            case .nothingToDo, .registered, .waitingForDeviceMapping, .removed:
                notificationsEnabled = true
            }
        } catch is CancellationError {
            return
        } catch {
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
            errorMessage = BookclubCopy(language: language).notificationsRetry
            notificationsEnabled = false
        }
    }

    private func updateEngagement(
        _ updated: EngagementSettings,
        accountID: String,
        expectedGeneration: UUID,
        language: AppLanguage
    ) async {
        errorMessage = nil
        defer { isUpdating = false }
        do {
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
            let saved = try await engagementService.update(updated)
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
            engagementSettings = saved
        } catch is CancellationError {
            return
        } catch {
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
            errorMessage = BookclubCopy(language: language).notificationsUpdateFailed
        }
    }

    private func updateTimeZoneForOptIn(
        accountID: String,
        expectedGeneration: UUID
    ) async throws {
        guard isCurrent(accountID: accountID, generation: expectedGeneration) else {
            throw PushSyncModelError.sessionChanged
        }
        let saved = try await engagementService.updateTimeZone(TimeZone.current.identifier)
        guard isCurrent(accountID: accountID, generation: expectedGeneration) else {
            throw PushSyncModelError.sessionChanged
        }
        engagementSettings = saved
    }

    private func synchronizeIfPossible() async {
        guard !isSignOutInProgress,
              let accountID = authService.currentUser?.id else { return }
        let expectedGeneration = authService.sessionGeneration
        permissionGranted = await notificationPermissionGranted()
        guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
        do {
            let result = try await pushSynchronizer.synchronize(
                accountID: accountID,
                permissionGranted: permissionGranted,
                deviceMappingReady: runtime.isFirebaseMappingReady
            )
            guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
            if result == .permissionRequired || result == .removed {
                notificationsEnabled = false
            } else if result != .sessionChanged {
                notificationsEnabled = pushSynchronizer.hasConsent(accountID: accountID)
            }
        } catch is CancellationError {
            return
        } catch {
            // The next foreground or mapping callback retries the retained intent.
        }
    }

    private func isCurrent(accountID: String, generation: UUID) -> Bool {
        !isSignOutInProgress && sessionMatches(accountID: accountID, generation: generation)
    }

    private func sessionMatches(accountID: String, generation: UUID) -> Bool {
        authService.currentUser?.id == accountID &&
            authService.sessionGeneration == generation
    }

    private func notificationPermissionGranted() async -> Bool {
        let status = await runtime.refreshAuthorizationStatus()
        return status == .authorized || status == .provisional || status == .ephemeral
    }
}

enum PushSyncModelError: Error {
    case sessionChanged
}

/// Release sequence bundled by the clients. Server state stores the greatest sequence
/// actually presented, which keeps this check monotonic across devices.
enum ChangelogPresentation {
    static let currentSequence = 3
}

@MainActor
final class BookclubAppDelegate: NSObject, UIApplicationDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        PushNotificationCoordinator.shared.configure()
        return true
    }

    func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        #if STAGING
        PushNotificationCoordinator.shared.didRegisterForRemoteNotifications(deviceToken: deviceToken)
        #endif
    }

    func application(_ application: UIApplication, didFailToRegisterForRemoteNotificationsWithError error: Error) {
        #if STAGING
        PushNotificationCoordinator.shared.didFailToRegisterForRemoteNotifications()
        #endif
    }
}
