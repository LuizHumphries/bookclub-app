import Foundation
import UIKit

@MainActor
final class BookclubAppDelegate: NSObject, UIApplicationDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        PushNotificationCoordinator.shared.configure()
        return true
    }

    func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        #if STAGING
        PushNotificationCoordinator.shared.didRegisterForRemoteNotifications(deviceToken: deviceToken)
        #endif
    }

    func application(_ application: UIApplication, didFailToRegisterForRemoteNotificationsWithError error: Error) {
        #if STAGING
        PushNotificationCoordinator.shared.didFailToRegisterForRemoteNotifications()
        #endif
    }
}
