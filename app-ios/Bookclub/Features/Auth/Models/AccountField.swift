import Foundation
import Observation

/// Which field an error belongs to, so the message renders next to the input that
/// caused it rather than in a single notice the reader has to hunt through.
enum AccountField: Hashable {
    case name
    case email
    case password
    case confirmPassword
}
