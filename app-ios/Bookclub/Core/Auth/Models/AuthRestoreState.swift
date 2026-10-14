import Foundation
import Observation

enum AuthRestoreState: Equatable, Sendable {
    case restoring
    case authenticated
    case signedOut
    case recoverableFailure
}
