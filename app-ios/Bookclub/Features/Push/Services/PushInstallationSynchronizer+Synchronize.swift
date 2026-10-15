import Foundation

extension PushInstallationSynchronizer {
    func synchronizeInternal(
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
}
