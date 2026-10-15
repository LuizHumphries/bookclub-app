import Foundation
import UIKit
import UserNotifications

#if STAGING
import FirebaseCore
import FirebaseMessaging
#endif

#if STAGING
@MainActor
final class PushNotificationCoordinator: NSObject, NotificationPermissionRuntime {
    static let shared = PushNotificationCoordinator()

    private(set) var isConfigured = false
    private(set) var isFirebaseMappingReady = false
    private(set) var authorizationStatus: UNAuthorizationStatus = .notDetermined

    func configure() {
        guard !isConfigured else { return }
        guard Bundle.main.url(forResource: "GoogleService-Info", withExtension: "plist") != nil else {
            return
        }
        if FirebaseApp.app() == nil {
            FirebaseApp.configure()
        }
        Messaging.messaging().delegate = self
        UNUserNotificationCenter.current().delegate = self
        isConfigured = true
        hasFCMToken = Messaging.messaging().fcmToken?.isEmpty == false
        Task { _ = await refreshAuthorizationStatus() }
    }

    func refreshAuthorizationStatus() async -> UNAuthorizationStatus {
        let status = await UNUserNotificationCenter.current().notificationSettings().authorizationStatus
        authorizationStatus = status
        if status == .authorized || status == .provisional || status == .ephemeral {
            // A cached FCM token alone does not prove that this launch's APNs token is
            // associated. Ask APNs on every authorized foreground/launch pass.
            UIApplication.shared.registerForRemoteNotifications()
        }
        return status
    }

    func requestAuthorization() async -> Bool {
        let currentStatus = await refreshAuthorizationStatus()
        guard currentStatus == .notDetermined else {
            return currentStatus == .authorized ||
                currentStatus == .provisional ||
                currentStatus == .ephemeral
        }
        let granted: Bool
        do {
            granted = try await UNUserNotificationCenter.current().requestAuthorization(
                options: [.alert, .badge, .sound]
            )
        } catch is CancellationError {
            return false
        } catch {
            return false
        }
        guard granted else {
            _ = await refreshAuthorizationStatus()
            return false
        }
        UIApplication.shared.registerForRemoteNotifications()
        _ = await refreshAuthorizationStatus()
        return true
    }

    func didRegisterForRemoteNotifications(deviceToken: Data) {
        guard isConfigured else { return }
        Messaging.messaging().apnsToken = deviceToken
        hasAPNsToken = true
        hasFCMToken = Messaging.messaging().fcmToken?.isEmpty == false
        mappingDidBecomeReady()
    }

    func didFailToRegisterForRemoteNotifications() {
        // The next foreground pass can retry registration after Settings changes. The
        // error itself is intentionally not logged because the SDK may include device data.
    }

    func handleNotificationTap(userInfo: [AnyHashable: Any]) {
        guard let payload = PushPayload.parse(userInfo: userInfo) else { return }
        handleNotificationTap(destination: payload.destination)
    }

    private func handleNotificationTap(destination: PushDestination) {
        pendingDestination = destination
        NotificationCenter.default.post(name: .bookclubPushDestinationTapped, object: nil)
    }

    func consumePendingDestination() -> PushDestination? {
        defer { pendingDestination = nil }
        return pendingDestination
    }

    private var pendingDestination: PushDestination?
    private var hasAPNsToken = false
    private var hasFCMToken = false

    private func mappingDidBecomeReady() {
        isFirebaseMappingReady = hasAPNsToken && hasFCMToken
        guard isFirebaseMappingReady else { return }
        // Post every token/APNs association event. Firebase can rotate the FCM token
        // while consent remains enabled and the next pass must re-register the FID.
        NotificationCenter.default.post(name: .bookclubPushMappingReady, object: nil)
    }
}

extension PushNotificationCoordinator: MessagingDelegate {
    nonisolated func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        // Keep the FCM token inside Firebase. The API receives only the FID after this
        // callback proves that the APNs/FCM mapping is ready.
        guard fcmToken?.isEmpty == false else { return }
        Task { @MainActor [weak self] in
            self?.hasFCMToken = true
            self?.mappingDidBecomeReady()
        }
    }
}

@MainActor
extension PushNotificationCoordinator: UNUserNotificationCenterDelegate {
    nonisolated func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .badge, .sound])
    }

    nonisolated func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        let destination = PushPayload.parse(
            userInfo: response.notification.request.content.userInfo
        )?.destination
        completionHandler()
        guard let destination else { return }
        Task { @MainActor [weak self] in
            self?.handleNotificationTap(destination: destination)
        }
    }
}
#else
@MainActor
final class PushNotificationCoordinator: NotificationPermissionRuntime {
    static let shared = PushNotificationCoordinator()
    let isConfigured = false
    let isFirebaseMappingReady = false
    private(set) var authorizationStatus: UNAuthorizationStatus = .notDetermined
    func configure() {}

    func refreshAuthorizationStatus() async -> UNAuthorizationStatus {
        let status = await UNUserNotificationCenter.current()
            .notificationSettings()
            .authorizationStatus
        authorizationStatus = status
        return status
    }

    func requestAuthorization() async -> Bool {
        let currentStatus = await refreshAuthorizationStatus()
        guard currentStatus == .notDetermined else {
            return currentStatus == .authorized ||
                currentStatus == .provisional ||
                currentStatus == .ephemeral
        }
        do {
            let granted = try await UNUserNotificationCenter.current().requestAuthorization(
                options: [.alert, .badge, .sound]
            )
            _ = await refreshAuthorizationStatus()
            return granted
        } catch is CancellationError {
            return false
        } catch {
            return false
        }
    }
    func consumePendingDestination() -> PushDestination? { nil }
}
#endif
