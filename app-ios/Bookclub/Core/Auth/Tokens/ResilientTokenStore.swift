import Foundation
import OSLog
import Security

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
