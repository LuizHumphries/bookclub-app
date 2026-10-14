import Foundation

/// Owns the device-level first-launch prompt gate. The attempted marker is written
/// before the OS request so a dismissal, interruption, or relaunch cannot prompt a
/// second time. Account consent remains separate and is still required before any
/// authenticated installation registration.
@MainActor
final class FirstLaunchNotificationPermissionCoordinator {
    static let shared = FirstLaunchNotificationPermissionCoordinator()

    private let runtime: any NotificationPermissionRuntime
    private let isSuppressed: () -> Bool
    private var attemptInFlight = false

    init(
        runtime: any NotificationPermissionRuntime = PushNotificationCoordinator.shared,
        isSuppressed: @escaping () -> Bool = NotificationPermissionPromptEnvironment.isSuppressed
    ) {
        self.runtime = runtime
        self.isSuppressed = isSuppressed
    }

    func attemptIfNeeded(settings: AppSettings) async {
        guard !attemptInFlight, !isSuppressed() else { return }
        attemptInFlight = true
        defer { attemptInFlight = false }

        let status = await runtime.refreshAuthorizationStatus()
        guard status == .notDetermined else {
            // An existing OS decision is already authoritative. Record the launch
            // flow as complete without trying to manufacture another dialog.
            _ = settings.claimNotificationPermissionPromptV1()
            return
        }

        // This write intentionally precedes requestAuthorization().
        guard settings.claimNotificationPermissionPromptV1() else { return }
        _ = await runtime.requestAuthorization()
    }
}
