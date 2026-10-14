import Foundation

protocol PushInstallationIDProviding: AnyObject, Sendable {
    var isConfigured: Bool { get }
    func installationID() async throws -> String
}
