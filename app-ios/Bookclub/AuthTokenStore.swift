import Foundation
import OSLog
import Security

protocol AuthTokenStore {
    func read() throws -> String?
    func save(_ token: String) throws
    func delete() throws
}

enum AuthTokenStoreError: Error, Equatable {
    case unexpectedStatus(OSStatus)
    case invalidStoredToken
}

final class KeychainTokenStore: AuthTokenStore {
    private let service: String
    private let account: String

    init(
        service: String = "com.bookclub.app.auth",
        account: String = "session-token"
    ) {
        self.service = service
        self.account = account
    }

    func read() throws -> String? {
        var query = baseQuery
        query[kSecReturnData as String] = true
        query[kSecMatchLimit as String] = kSecMatchLimitOne

        var result: CFTypeRef?
        let status = SecItemCopyMatching(query as CFDictionary, &result)

        if status == errSecItemNotFound {
            return nil
        }

        guard status == errSecSuccess else {
            throw Self.failure("read", status)
        }

        guard let data = result as? Data,
              let token = String(data: data, encoding: .utf8),
              !token.isEmpty else {
            throw AuthTokenStoreError.invalidStoredToken
        }

        return token
    }

    func save(_ token: String) throws {
        let data = Data(token.utf8)

        var updateQuery = baseQuery
        let updateAttributes: [String: Any] = [
            kSecValueData as String: data
        ]
        let updateStatus = SecItemUpdate(
            updateQuery as CFDictionary,
            updateAttributes as CFDictionary
        )

        if updateStatus == errSecSuccess {
            return
        }

        guard updateStatus == errSecItemNotFound else {
            throw Self.failure("update", updateStatus)
        }

        updateQuery[kSecValueData as String] = data
        updateQuery[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly

        let addStatus = SecItemAdd(updateQuery as CFDictionary, nil)
        guard addStatus == errSecSuccess else {
            throw Self.failure("add", addStatus)
        }
    }

    func delete() throws {
        let status = SecItemDelete(baseQuery as CFDictionary)
        guard status == errSecSuccess || status == errSecItemNotFound else {
            throw Self.failure("delete", status)
        }
    }

    /// The status code is the only thing that tells these failures apart in the
    /// field — `-34018` is a missing entitlement, `-25308` a locked device — so it
    /// is logged. The token never is.
    private static func failure(_ operation: String, _ status: OSStatus) -> AuthTokenStoreError {
        Logger(subsystem: "com.bookclub.app", category: "keychain")
            .error("Keychain \(operation, privacy: .public) failed with status \(status, privacy: .public)")
        return .unexpectedStatus(status)
    }

    private var baseQuery: [String: Any] {
        [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: account
        ]
    }
}

/// Keeps the reader signed in for this launch even when the keychain refuses.
///
/// Without it a successful sign-in becomes a failed one: the server made a session
/// and the reader cannot use it. The token then lives in memory only — never written
/// anywhere, gone when the process ends — and `isMemoryOnly` says so, so the UI can
/// warn instead of silently forgetting them at the next launch.
final class ResilientTokenStore: AuthTokenStore, @unchecked Sendable {
    private let persistent: any AuthTokenStore
    private let lock = NSLock()
    private var memoryToken: String?
    private var memoryOnly = false

    var isMemoryOnly: Bool {
        lock.withLock { memoryOnly }
    }

    init(persistent: any AuthTokenStore = KeychainTokenStore()) {
        self.persistent = persistent
    }

    func read() throws -> String? {
        if let token = lock.withLock({ memoryToken }) {
            return token
        }

        // An unreadable keychain is, from the reader's side, an empty one.
        return try? persistent.read()
    }

    func save(_ token: String) throws {
        do {
            try persistent.save(token)
            lock.withLock {
                memoryToken = nil
                memoryOnly = false
            }
        } catch is AuthTokenStoreError {
            lock.withLock {
                memoryToken = token
                memoryOnly = true
            }
        }
    }

    func delete() throws {
        lock.withLock {
            memoryToken = nil
            memoryOnly = false
        }
        try persistent.delete()
    }
}

/// A protected data seam used by the pending-mutation journal. The production implementation
/// stores one encrypted-by-the-platform Keychain item; tests can use a restartable memory stub.
protocol PendingMutationJournalDataStore: AnyObject {
    func read() throws -> Data?
    func write(_ data: Data) throws
    func delete() throws
}

private final class KeychainPendingMutationDataStore: PendingMutationJournalDataStore {
    private let service: String
    private let account: String

    init(
        service: String = "com.bookclub.app.mutations",
        account: String = "pending-mutation-journal"
    ) {
        self.service = service
        self.account = account
    }

    func read() throws -> Data? {
        var query = baseQuery
        query[kSecReturnData as String] = true
        query[kSecMatchLimit as String] = kSecMatchLimitOne

        var result: CFTypeRef?
        let status = SecItemCopyMatching(query as CFDictionary, &result)
        if status == errSecItemNotFound { return nil }
        guard status == errSecSuccess else { throw AuthTokenStoreError.unexpectedStatus(status) }
        return result as? Data
    }

    func write(_ data: Data) throws {
        let updateStatus = SecItemUpdate(
            baseQuery as CFDictionary,
            [kSecValueData as String: data] as CFDictionary
        )
        if updateStatus == errSecSuccess { return }
        guard updateStatus == errSecItemNotFound else {
            throw AuthTokenStoreError.unexpectedStatus(updateStatus)
        }

        var addQuery = baseQuery
        addQuery[kSecValueData as String] = data
        addQuery[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        let addStatus = SecItemAdd(addQuery as CFDictionary, nil)
        guard addStatus == errSecSuccess else {
            throw AuthTokenStoreError.unexpectedStatus(addStatus)
        }
    }

    func delete() throws {
        let status = SecItemDelete(baseQuery as CFDictionary)
        guard status == errSecSuccess || status == errSecItemNotFound else {
            throw AuthTokenStoreError.unexpectedStatus(status)
        }
    }

    private var baseQuery: [String: Any] {
        [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: account,
        ]
    }
}

enum PendingMutationFieldClassification: String, Codable, Sendable {
    case safe
    case sensitive
}

struct PendingMutationIntentDescriptor: Equatable, Sendable {
    let operation: String
    let target: String
    let payload: String?
    let classification: PendingMutationFieldClassification

    init(
        operation: String,
        target: String,
        payload: String? = nil,
        classification: PendingMutationFieldClassification = .safe
    ) {
        self.operation = operation
        self.target = target
        self.payload = payload
        self.classification = classification
    }

    static func sensitive(operation: String, target: String, payload: String? = nil) -> Self {
        Self(operation: operation, target: target, payload: payload, classification: .sensitive)
    }

    /// The Library's legacy key format is deliberately classified here, at the persistence
    /// boundary. Free-form notes are sensitive; identifiers, enum actions, pages, and numeric
    /// ratings are safe and are retained exactly for a restartable retry.
    static func library(key: String) -> Self? {
        let parts = key.split(separator: ":", maxSplits: 2, omittingEmptySubsequences: false)
        guard parts.count >= 2 else { return nil }
        switch parts[0] {
        case "reading-start":
            guard parts.count == 2 || parts.count == 3 else { return nil }
            return Self(
                operation: "reading.start",
                target: String(parts[1]),
                payload: parts.count == 3 ? String(parts[2]) : nil
            )
        case "reading-progress":
            guard parts.count == 3 else { return nil }
            return Self(operation: "reading.progress", target: String(parts[1]), payload: String(parts[2]))
        case "reading-transition":
            guard parts.count == 3 else { return nil }
            return Self(operation: "reading.transition", target: String(parts[1]), payload: String(parts[2]))
        case "reading-delete":
            return Self(operation: "reading.delete", target: String(parts[1]))
        case "user-book-rating":
            guard parts.count == 3 else { return nil }
            return Self(operation: "user-book.rating", target: String(parts[1]), payload: String(parts[2]))
        case "user-book-notes":
            guard parts.count == 3 else { return nil }
            return Self.sensitive(operation: "user-book.notes", target: String(parts[1]), payload: String(parts[2]))
        case "user-book-annotation-create":
            guard parts.count == 3 else { return nil }
            return Self.sensitive(
                operation: "user-book.annotation.create",
                target: String(parts[1]),
                payload: String(parts[2])
            )
        case "user-book-annotation-update":
            guard parts.count == 3 else { return nil }
            return Self.sensitive(
                operation: "user-book.annotation.update",
                target: String(parts[1]),
                payload: String(parts[2])
            )
        case "user-book-annotation-delete":
            guard parts.count == 3 else { return nil }
            return Self(
                operation: "user-book.annotation.delete",
                target: String(parts[1]),
                payload: String(parts[2])
            )
        case "user-book-page-reaction-create":
            guard parts.count == 3 else { return nil }
            return Self.sensitive(
                operation: "user-book.page-reaction.create",
                target: String(parts[1]),
                payload: String(parts[2])
            )
        case "user-book-page-reaction-update":
            guard parts.count == 3 else { return nil }
            return Self.sensitive(
                operation: "user-book.page-reaction.update",
                target: String(parts[1]),
                payload: String(parts[2])
            )
        case "user-book-page-reaction-delete":
            guard parts.count == 3 else { return nil }
            return Self(
                operation: "user-book.page-reaction.delete",
                target: String(parts[1]),
                payload: String(parts[2])
            )
        case "club-page-reaction-create":
            guard parts.count == 3 else { return nil }
            return Self.sensitive(
                operation: "club.page-reaction.create",
                target: String(parts[1]),
                payload: String(parts[2])
            )
        case "club-page-reaction-update":
            guard parts.count == 3 else { return nil }
            return Self.sensitive(
                operation: "club.page-reaction.update",
                target: String(parts[1]),
                payload: String(parts[2])
            )
        case "club-page-reaction-delete":
            guard parts.count == 3 else { return nil }
            return Self(
                operation: "club.page-reaction.delete",
                target: String(parts[1]),
                payload: String(parts[2])
            )
        case "user-book-delete":
            return Self(operation: "user-book.delete", target: String(parts[1]))
        default:
            return nil
        }
    }

    static func searchAdd(itemID: String, externalID: String) -> Self {
        Self(operation: "user-book.add", target: itemID, payload: externalID)
    }
}

enum PendingMutationPhase: String, Codable, Sendable {
    case pending
    case retryable
    case completed
    case abandoned
    case expired
}

struct PendingMutationRecovery: Equatable, Sendable {
    let accountID: String
    let operation: String
    let target: String
    let payload: String?
    let mutationID: String
    let createdAt: Date
    let phase: PendingMutationPhase
}

struct PendingMutationExpiredError: LocalizedError, Equatable {
    let operation: String
    let target: String

    var errorDescription: String? {
        "Pending mutation \(operation) for \(target) needs explicit reconciliation before retry."
    }
}

protocol PendingMutationJournal: AnyObject {
    func mutationID(for intent: PendingMutationIntentDescriptor, accountID: String) -> String?
    func latest(
        for intent: PendingMutationIntentDescriptor,
        accountID: String
    ) -> PendingMutationRecovery?
    func save(
        mutationID: String,
        intent: PendingMutationIntentDescriptor,
        accountID: String,
        createdAt: Date
    )
    func mark(
        mutationID: String,
        intent: PendingMutationIntentDescriptor,
        accountID: String,
        phase: PendingMutationPhase
    )
    func isExpired(intent: PendingMutationIntentDescriptor, accountID: String) -> Bool
    func reconcileExpired(
        intent: PendingMutationIntentDescriptor,
        accountID: String,
        newMutationID: String,
        createdAt: Date
    )
    func retireExpired(
        intent: PendingMutationIntentDescriptor,
        accountID: String
    )
    func expiredIntents(accountID: String) -> [PendingMutationRecovery]
    func recoverableIntents(accountID: String) -> [PendingMutationRecovery]
    func allIntents(accountID: String) -> [PendingMutationRecovery]
    func clear(accountID: String)
}

/// Shared by the Library and Search projections so persistence follows the authenticated
/// account rather than the moment either projection was initialized.
final class PendingMutationAccountScope {
    private(set) var accountID: String?
    private let journal: (any PendingMutationJournal)?

    init(
        accountID: String? = nil,
        journal: (any PendingMutationJournal)? = nil
    ) {
        self.accountID = Self.normalized(accountID)
        self.journal = journal
    }

    /// Rebinding is an account boundary. Old pending IDs are deliberately discarded so a
    /// sign-out or account switch cannot carry a retry into another authenticated account.
    func bind(_ accountID: String?) {
        let next = Self.normalized(accountID)
        guard next != self.accountID else { return }
        if let previous = self.accountID {
            journal?.clear(accountID: previous)
        }
        self.accountID = next
    }

    private static func normalized(_ accountID: String?) -> String? {
        let value = accountID?.trimmingCharacters(in: .whitespacesAndNewlines)
        return value?.isEmpty == true ? nil : value
    }
}

private struct PendingMutationJournalEntry: Codable, Equatable {
    let accountID: String
    let operation: String
    let target: String
    let payload: String?
    let mutationID: String
    let createdAtEpochMillis: Int64
    let phase: PendingMutationPhase
}

private struct PendingMutationJournalDocument: Codable {
    let version: Int
    let entries: [PendingMutationJournalEntry]
}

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

private extension PendingMutationJournalEntry {
    func with(phase: PendingMutationPhase) -> Self {
        Self(
            accountID: accountID,
            operation: operation,
            target: target,
            payload: payload,
            mutationID: mutationID,
            createdAtEpochMillis: createdAtEpochMillis,
            phase: phase
        )
    }
}
