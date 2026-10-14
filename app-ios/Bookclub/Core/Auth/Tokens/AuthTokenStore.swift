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
