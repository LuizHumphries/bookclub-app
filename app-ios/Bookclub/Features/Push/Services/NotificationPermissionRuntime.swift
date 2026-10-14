import Foundation
import UserNotifications

/// The native permission boundary is separate from account-scoped push
/// registration. This lets the first-launch flow run while signed out and keeps
/// it straightforward to test without invoking the system prompt.
@MainActor
protocol NotificationPermissionRuntime: AnyObject {
    var isFirebaseMappingReady: Bool { get }
    func refreshAuthorizationStatus() async -> UNAuthorizationStatus
    func requestAuthorization() async -> Bool
}
