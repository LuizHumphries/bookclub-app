import Foundation

#if STAGING
import FirebaseCore
import FirebaseInstallations

/// Firebase's FID is the only installation identifier the API accepts. The FCM token is
/// deliberately never persisted or sent through the application transport boundary.
final class FirebasePushInstallationIDProvider: PushInstallationIDProviding, @unchecked Sendable {
    var isConfigured: Bool { FirebaseApp.app() != nil }

    func installationID() async throws -> String {
        guard isConfigured else { throw PushInstallationError.unavailable }
        return try await withCheckedThrowingContinuation { continuation in
            Installations.installations().installationID { identifier, error in
                if let error {
                    continuation.resume(throwing: error)
                    return
                }
                guard let identifier, !identifier.isEmpty else {
                    continuation.resume(throwing: PushInstallationError.emptyInstallationID)
                    return
                }
                continuation.resume(returning: identifier)
            }
        }
    }
}
#endif
