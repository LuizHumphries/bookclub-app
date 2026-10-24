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
    let birthYear: Int?
    let birthMonth: Int?

    func encode(to encoder: any Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(name, forKey: .name)
        try container.encode(email, forKey: .email)
        try container.encode(password, forKey: .password)
        try container.encode(confirmPassword, forKey: .confirmPassword)
        try container.encode(acceptedTerms, forKey: .acceptedTerms)
        try container.encode(acceptedTermsVersion, forKey: .acceptedTermsVersion)
        try container.encode(termsSource, forKey: .termsSource)
        try container.encodeIfPresent(termsAppVersion, forKey: .termsAppVersion)
        try container.encodeIfPresent(termsBuildNumber, forKey: .termsBuildNumber)
        try container.encode(termsLocale, forKey: .termsLocale)
        // Sent together or not at all; an absent pair keeps older flows valid.
        if let birthYear, let birthMonth {
            try container.encode(birthYear, forKey: .birthYear)
            try container.encode(birthMonth, forKey: .birthMonth)
        }
    }

    private enum CodingKeys: String, CodingKey {
        case name, email, password, confirmPassword, acceptedTerms, acceptedTermsVersion
        case termsSource, termsAppVersion, termsBuildNumber, termsLocale, birthYear, birthMonth
    }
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
