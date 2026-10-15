import Foundation
import Observation

/// `POST /v1/auth/sign-out` takes `this` or `all`. The account screen only ever ends
/// the session on this device; `all` exists for a future "sign out everywhere".
enum SignOutScope: String {
    case this
    case all
}
