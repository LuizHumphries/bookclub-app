import Foundation

/// NotificationCenter's opaque observer token is Objective-C-owned and therefore not
/// Sendable under Swift 6. Wrap its lifetime so the main-actor model can tear it down
/// without making the model's deinitializer cross an actor boundary.
final class NotificationObserverToken: @unchecked Sendable {
    private let center: NotificationCenter
    private let token: NSObjectProtocol

    init(center: NotificationCenter, token: NSObjectProtocol) {
        self.center = center
        self.token = token
    }

    deinit {
        center.removeObserver(token)
    }
}
