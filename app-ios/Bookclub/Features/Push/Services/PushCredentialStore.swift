import Foundation

protocol PushCredentialStore: AnyObject {
    func read(_ key: String) -> String?
    func write(_ key: String, value: String)
    func delete(_ key: String)
}
