import Foundation
import Observation

struct SignInRequest: Encodable {
    let email: String
    let password: String
}

struct SignUpRequest: Encodable {
    let name: String
    let email: String
    let password: String
    let confirmPassword: String
    let acceptedTerms: Bool
    let acceptedTermsVersion: String
    let termsSource: String
    let termsAppVersion: String?
    let termsBuildNumber: String?
    let termsLocale: String
}

struct CurrentTermsPolicy: Decodable, Equatable, Sendable {
    let version: String
    let documentSha256: String
    let effectiveDate: String
    let url: URL
}

struct SignOutRequest: Encodable {
    let session: String
}

struct DeleteAccountRequest: Encodable {
    let password: String
}

struct PasswordResetRequest: Encodable {
    let email: String
}

struct EmailVerificationResendRequest: Encodable {
    let email: String
}

struct ConfirmEmailVerificationRequest: Encodable {
    let token: String
}

struct PasswordResetConfirmationRequest: Encodable {
    let token: String
    let newPassword: String
    let confirmPassword: String
}
