import Foundation

/// Push state contains no bearer or invitation material, but it still identifies an
/// installation. Keep it in a device-only Keychain item rather than UserDefaults.
final class KeychainPushCredentialStore: PushCredentialStore {
    private let service: String

    init(service: String = "com.bookclub.app.push") {
        self.service = service
    }

    func read(_ key: String) -> String? {
        try? KeychainTokenStore(service: service, account: key).read()
    }

    func write(_ key: String, value: String) {
        try? KeychainTokenStore(service: service, account: key).save(value)
    }

    func delete(_ key: String) {
        try? KeychainTokenStore(service: service, account: key).delete()
    }
}
