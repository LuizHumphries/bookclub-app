import Foundation
import OSLog
import Security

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
