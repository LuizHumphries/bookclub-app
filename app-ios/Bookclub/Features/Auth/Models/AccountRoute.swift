import Foundation
import Observation

enum AccountRoute: Hashable {
    case signIn
    case createAccount
    case underAge
    case forgotPassword
    case verifyEmail
    case verificationRecovery
    case emailNotVerified
}
