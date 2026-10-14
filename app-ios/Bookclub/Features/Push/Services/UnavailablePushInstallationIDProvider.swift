import Foundation

final class UnavailablePushInstallationIDProvider: PushInstallationIDProviding, @unchecked Sendable {
    let isConfigured = false

    func installationID() async throws -> String {
        throw PushInstallationError.unavailable
    }
}
