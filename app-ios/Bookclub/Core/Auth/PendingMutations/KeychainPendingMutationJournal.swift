import Foundation
import OSLog
import Security

/// Persists exact safe intent fields in the protected Keychain journal. Sensitive descriptors
/// never reach the data store. Completed and abandoned phases remain as bounded terminal history,
/// while recovery returns only pending and response-less retryable entries.
final class KeychainPendingMutationJournal: PendingMutationJournal {
    static let defaultMaxEntries = 64
    static let maxAge: TimeInterval = 3 * 24 * 60 * 60

    private let dataStore: any PendingMutationJournalDataStore
    private let maxEntries: Int
    private let now: () -> Date
    private let lock = NSLock()
    private var entries: [PendingMutationJournalEntry]

    init(
        dataStore: any PendingMutationJournalDataStore = KeychainPendingMutationDataStore(),
        maxEntries: Int = KeychainPendingMutationJournal.defaultMaxEntries,
        now: @escaping () -> Date = Date.init
    ) {
        precondition(maxEntries > 0)
        self.dataStore = dataStore
        self.maxEntries = maxEntries
        self.now = now
        let storedData = (try? dataStore.read()) ?? nil
        if let storedData,
           let document = try? JSONDecoder().decode(PendingMutationJournalDocument.self, from: storedData),
           document.version == 3 {
            entries = document.entries.filter {
                !$0.accountID.isEmpty && !$0.operation.isEmpty && !$0.target.isEmpty &&
                    !$0.mutationID.isEmpty && $0.createdAtEpochMillis > 0
            }
        } else {
            // Do not leave a previous journal schema behind if it may have contained raw
            // payloads. A format upgrade must remove that protected item before proceeding.
            entries = []
            if storedData != nil { try? dataStore.delete() }
        }
    }

    func mutationID(for intent: PendingMutationIntentDescriptor, accountID: String) -> String? {
        guard intent.classification == .safe, !accountID.isEmpty else { return nil }
        lock.lock()
        defer { lock.unlock() }
        return entries.last(where: {
            $0.accountID == accountID &&
                $0.operation == intent.operation &&
                $0.target == intent.target &&
                $0.payload == intent.payload &&
                ($0.phase == .pending || $0.phase == .retryable) &&
                now().timeIntervalSince1970 * 1000 - Double($0.createdAtEpochMillis) <= Self.maxAge * 1000
        })?.mutationID
    }

    func latest(
        for intent: PendingMutationIntentDescriptor,
        accountID: String
    ) -> PendingMutationRecovery? {
        guard intent.classification == .safe, !accountID.isEmpty else { return nil }
        lock.lock()
        defer { lock.unlock() }
        guard let entry = entries.last(where: {
            $0.accountID == accountID &&
                $0.operation == intent.operation &&
                $0.target == intent.target &&
                $0.payload == intent.payload
        }) else {
            return nil
        }
        return PendingMutationRecovery(
            accountID: entry.accountID,
            operation: entry.operation,
            target: entry.target,
            payload: entry.payload,
            mutationID: entry.mutationID,
            createdAt: Date(timeIntervalSince1970: Double(entry.createdAtEpochMillis) / 1000),
            phase: entry.phase
        )
    }

    func save(
        mutationID: String,
        intent: PendingMutationIntentDescriptor,
        accountID: String,
        createdAt: Date
    ) {
        guard intent.classification == .safe, !accountID.isEmpty, !mutationID.isEmpty else { return }
        lock.lock()
        defer { lock.unlock() }
        if let index = entries.lastIndex(where: {
            $0.accountID == accountID &&
                $0.operation == intent.operation &&
                $0.target == intent.target &&
                $0.payload == intent.payload &&
                $0.mutationID == mutationID &&
                ($0.phase == .pending || $0.phase == .retryable)
        }) {
            entries[index] = entries[index].with(phase: .pending)
        } else {
            entries.append(PendingMutationJournalEntry(
                accountID: accountID,
                operation: intent.operation,
                target: intent.target,
                payload: intent.payload,
                mutationID: mutationID,
                createdAtEpochMillis: Int64(createdAt.timeIntervalSince1970 * 1000),
                phase: .pending
            ))
        }
        trimEntries()
        persist()
    }

    func mark(
        mutationID: String,
        intent: PendingMutationIntentDescriptor,
        accountID: String,
        phase: PendingMutationPhase
    ) {
        guard intent.classification == .safe, !accountID.isEmpty, !mutationID.isEmpty else { return }
        lock.lock()
        defer { lock.unlock() }
        guard let index = entries.lastIndex(where: {
            $0.accountID == accountID &&
                $0.operation == intent.operation &&
                $0.target == intent.target &&
                $0.payload == intent.payload &&
                $0.mutationID == mutationID
        }) else { return }
        entries[index] = entries[index].with(phase: phase)
        persist()
    }

    func isExpired(intent: PendingMutationIntentDescriptor, accountID: String) -> Bool {
        guard intent.classification == .safe, !accountID.isEmpty else { return false }
        lock.lock()
        defer { lock.unlock() }
        return entries.last(where: {
            $0.accountID == accountID &&
                $0.operation == intent.operation &&
                $0.target == intent.target &&
                $0.payload == intent.payload &&
                ($0.phase == .pending || $0.phase == .retryable)
        }).map { now().timeIntervalSince1970 * 1000 - Double($0.createdAtEpochMillis) > Self.maxAge * 1000 } ?? false
    }

    /// Explicitly starts a new server-idempotency window after the caller has resolved the
    /// expired attempt. The old record remains terminal history; it is never silently reused.
    func reconcileExpired(
        intent: PendingMutationIntentDescriptor,
        accountID: String,
        newMutationID: String,
        createdAt: Date
    ) {
        guard intent.classification == .safe, !accountID.isEmpty, !newMutationID.isEmpty else { return }
        lock.lock()
        defer { lock.unlock() }
        if let index = entries.lastIndex(where: {
            $0.accountID == accountID &&
                $0.operation == intent.operation &&
                $0.target == intent.target &&
                $0.payload == intent.payload &&
                ($0.phase == .pending || $0.phase == .retryable)
        }) {
            entries[index] = entries[index].with(phase: .expired)
        }
        entries.append(PendingMutationJournalEntry(
            accountID: accountID,
            operation: intent.operation,
            target: intent.target,
            payload: intent.payload,
            mutationID: newMutationID,
            createdAtEpochMillis: Int64(createdAt.timeIntervalSince1970 * 1000),
            phase: .pending
        ))
        trimEntries()
        persist()
    }

    func retireExpired(
        intent: PendingMutationIntentDescriptor,
        accountID: String
    ) {
        guard intent.classification == .safe, !accountID.isEmpty else { return }
        lock.lock()
        defer { lock.unlock() }
        guard let index = entries.lastIndex(where: {
            $0.accountID == accountID &&
                $0.operation == intent.operation &&
                $0.target == intent.target &&
                $0.payload == intent.payload &&
                ($0.phase == .pending || $0.phase == .retryable) &&
                now().timeIntervalSince1970 * 1000 - Double($0.createdAtEpochMillis) > Self.maxAge * 1000
        }) else { return }
        entries[index] = entries[index].with(phase: .expired)
        trimEntries()
        persist()
    }

    func expiredIntents(accountID: String) -> [PendingMutationRecovery] {
        guard !accountID.isEmpty else { return [] }
        lock.lock()
        defer { lock.unlock() }
        let nowMillis = now().timeIntervalSince1970 * 1000
        return entries.compactMap { entry in
            guard entry.accountID == accountID,
                  (entry.phase == .pending || entry.phase == .retryable),
                  nowMillis - Double(entry.createdAtEpochMillis) > Self.maxAge * 1000 else {
                return nil
            }
            return PendingMutationRecovery(
                accountID: entry.accountID,
                operation: entry.operation,
                target: entry.target,
                payload: entry.payload,
                mutationID: entry.mutationID,
                createdAt: Date(timeIntervalSince1970: Double(entry.createdAtEpochMillis) / 1000),
                phase: .expired
            )
        }
    }

    func recoverableIntents(accountID: String) -> [PendingMutationRecovery] {
        guard !accountID.isEmpty else { return [] }
        lock.lock()
        defer { lock.unlock() }
        let nowMillis = now().timeIntervalSince1970 * 1000
        return entries.compactMap { entry in
            guard entry.accountID == accountID,
                  (entry.phase == .pending || entry.phase == .retryable),
                  nowMillis - Double(entry.createdAtEpochMillis) <= Self.maxAge * 1000 else {
                return nil
            }
            return PendingMutationRecovery(
                accountID: entry.accountID,
                operation: entry.operation,
                target: entry.target,
                payload: entry.payload,
                mutationID: entry.mutationID,
                createdAt: Date(timeIntervalSince1970: Double(entry.createdAtEpochMillis) / 1000),
                phase: entry.phase
            )
        }
    }

    func allIntents(accountID: String) -> [PendingMutationRecovery] {
        guard !accountID.isEmpty else { return [] }
        lock.lock()
        defer { lock.unlock() }
        return entries.compactMap { entry in
            guard entry.accountID == accountID else { return nil }
            return PendingMutationRecovery(
                accountID: entry.accountID,
                operation: entry.operation,
                target: entry.target,
                payload: entry.payload,
                mutationID: entry.mutationID,
                createdAt: Date(timeIntervalSince1970: Double(entry.createdAtEpochMillis) / 1000),
                phase: entry.phase
            )
        }
    }

    func clear(accountID: String) {
        guard !accountID.isEmpty else { return }
        lock.lock()
        defer { lock.unlock() }
        entries.removeAll { $0.accountID == accountID }
        persist()
    }

    private func persist() {
        let document = PendingMutationJournalDocument(version: 3, entries: entries)
        guard let data = try? JSONEncoder().encode(document) else { return }
        try? dataStore.write(data)
    }

    /// The limit is a soft retention target. Terminal history is discarded first, but an
    /// unresolved request is never dropped merely to satisfy the target. A completed DELETE
    /// remains while its correction replacement is still pending because it is the phase
    /// boundary needed to resume the original correction after a restart.
    private func trimEntries() {
        while entries.count > maxEntries,
              let index = entries.firstIndex(where: { entry in
                  isEvictableTerminal(entry)
              }) {
            let candidate = entries[index]
            if let bookID = correctionBookID(for: candidate) {
                entries.removeAll { entry in
                    entry.accountID == candidate.accountID &&
                        correctionBookID(for: entry) == bookID
                }
            } else {
                entries.remove(at: index)
            }
        }
    }

    private func isEvictableTerminal(_ entry: PendingMutationJournalEntry) -> Bool {
        guard entry.phase == .completed || entry.phase == .abandoned || entry.phase == .expired else {
            return false
        }
        guard let bookID = correctionBookID(for: entry) else {
            return true
        }
        // Keep every correction entry while its newest replacement still needs an
        // explicit retry. Once that replacement is terminal, the pair is disposable
        // as a group; otherwise an older expired pair could revive after trimming the
        // newest tombstone alone.
        guard let newestReplacement = entries.last(where: {
            $0.accountID == entry.accountID &&
                $0.operation == "reading.correction.start" &&
                $0.target == bookID
        }) else { return true }
        return newestReplacement.phase != .pending &&
            newestReplacement.phase != .retryable &&
            newestReplacement.phase != .expired
    }

    private func correctionBookID(for entry: PendingMutationJournalEntry) -> String? {
        switch entry.operation {
        case "reading.correction.start": return entry.target
        case "reading.correction.delete": return entry.payload
        default: return nil
        }
    }

}
