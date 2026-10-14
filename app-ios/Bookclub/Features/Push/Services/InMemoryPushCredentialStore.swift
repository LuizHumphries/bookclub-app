import Foundation

final class InMemoryPushCredentialStore: PushCredentialStore {
    private var values: [String: String] = [:]

    func read(_ key: String) -> String? { values[key] }

    func write(_ key: String, value: String) { values[key] = value }

    func delete(_ key: String) { values.removeValue(forKey: key) }
}
