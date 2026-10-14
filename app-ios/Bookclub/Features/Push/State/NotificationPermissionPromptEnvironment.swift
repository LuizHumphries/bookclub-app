import Foundation

enum NotificationPermissionPromptEnvironment {
    /// SwiftUI previews and XCTest host processes must never display a native
    /// permission sheet while rendering or exercising product views.
    static func isSuppressed() -> Bool {
        ProcessInfo.processInfo.environment["XCODE_RUNNING_FOR_PREVIEWS"] == "1" ||
            NSClassFromString("XCTestCase") != nil
    }
}
