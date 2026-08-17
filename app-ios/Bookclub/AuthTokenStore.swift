import Foundation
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
            throw AuthTokenStoreError.unexpectedStatus(status)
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
            throw AuthTokenStoreError.unexpectedStatus(updateStatus)
        }

        updateQuery[kSecValueData as String] = data
        updateQuery[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly

        let addStatus = SecItemAdd(updateQuery as CFDictionary, nil)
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
            kSecAttrAccount as String: account
        ]
    }
}
