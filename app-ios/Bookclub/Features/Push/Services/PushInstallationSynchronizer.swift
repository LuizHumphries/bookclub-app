import Foundation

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

    let client: APIClient?
    let credentials: PushCredentialStore
    let installationIDProvider: PushInstallationIDProviding
    let currentAccountID: () -> String?
    let currentSessionGeneration: () -> UUID?
    let nowMillis: () -> Int64
    var operationGateHeld = false
    var operationGateWaiters: [CheckedContinuation<Void, Never>] = []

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

    func synchronize(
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

    static let registrationRefreshMillis: Int64 = 24 * 60 * 60 * 1_000
    static let mutationRetentionMillis: Int64 = 3 * 24 * 60 * 60 * 1_000
}
