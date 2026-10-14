import Foundation

extension PushInstallationSynchronizer {
    func remove(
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

    func removeInternal(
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
}
