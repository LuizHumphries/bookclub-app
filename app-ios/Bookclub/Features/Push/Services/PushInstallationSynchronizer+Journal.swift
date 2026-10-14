import Foundation

extension PushInstallationSynchronizer {
    enum RegistrationOperation: String {
        case upsert
        case delete
    }

    func pendingOperation(accountID: String) -> RegistrationOperation? {
        guard credentials.read(Self.registrationAccountKey) == accountID else { return nil }
        return RegistrationOperation(rawValue: credentials.read(Self.registrationPendingKey) ?? "")
    }

    func pendingMutation(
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

    func journalMatches(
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

    func hasNewerJournal(accountID: String, mutationID: String) -> Bool {
        guard credentials.read(Self.registrationAccountKey) == accountID else { return false }
        guard pendingOperation(accountID: accountID) != nil else { return false }
        return credentials.read(Self.registrationMutationKey) != mutationID
    }

    func markPending(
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

    func clearJournal() {
        credentials.delete(Self.registrationPendingKey)
        credentials.delete(Self.registrationAccountKey)
        credentials.delete(Self.registrationMutationKey)
        credentials.delete(Self.registrationInstallationIDKey)
        credentials.delete(Self.registrationGenerationKey)
        credentials.delete(Self.registrationMutationCreatedAtKey)
    }
}
