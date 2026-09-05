import Foundation

struct AppConfiguration: Equatable, Sendable {
    let apiBaseURL: URL
    let appLinkBaseURL: URL

    init(bundle: Bundle) throws {
        try self.init(infoDictionary: bundle.infoDictionary ?? [:])
    }

    init(infoDictionary: [String: Any]) throws {
        guard let rawURL = infoDictionary["API_BASE_URL"] as? String,
              !rawURL.isEmpty else {
            throw AppConfigurationError.missingAPIBaseURL
        }

        guard let url = URL(string: rawURL),
              url.scheme == "http" || url.scheme == "https",
              url.host != nil else {
            throw AppConfigurationError.invalidAPIBaseURL(rawURL)
        }

        guard let rawAppLinkURL = infoDictionary["APP_LINK_BASE_URL"] as? String,
              !rawAppLinkURL.isEmpty else {
            throw AppConfigurationError.missingAppLinkBaseURL
        }

        guard let appLinkURL = URL(string: rawAppLinkURL),
              appLinkURL.scheme?.lowercased() == "https",
              let appLinkHost = appLinkURL.host,
              !appLinkHost.isEmpty,
              appLinkURL.user == nil,
              appLinkURL.password == nil,
              appLinkURL.query == nil,
              appLinkURL.fragment == nil else {
            throw AppConfigurationError.invalidAppLinkBaseURL(rawAppLinkURL)
        }

        apiBaseURL = url
        appLinkBaseURL = appLinkURL
    }
}

/// Build-provided public destinations. Legal documents are optional while their
/// public operator URLs are being configured; invalid values fail closed.
struct LegalAccessConfiguration: Equatable, Sendable {
    let privacyPolicyURL: URL?
    let termsURL: URL?
    let supportEmail: String?

    init(bundle: Bundle = .main) {
        self.init(infoDictionary: bundle.infoDictionary ?? [:])
    }

    init(infoDictionary: [String: Any]) {
        privacyPolicyURL = Self.httpsURL(infoDictionary["BOOKCLUB_PRIVACY_POLICY_URL"] as? String)
        termsURL = Self.httpsURL(infoDictionary["BOOKCLUB_TERMS_URL"] as? String)

        let rawEmail = (infoDictionary["BOOKCLUB_SUPPORT_EMAIL"] as? String)?
            .trimmingCharacters(in: .whitespacesAndNewlines)
        supportEmail = Self.isValidEmail(rawEmail) ? rawEmail : nil
    }

    init(privacyPolicyURL: URL?, termsURL: URL?, supportEmail: String?) {
        self.privacyPolicyURL = Self.httpsURL(privacyPolicyURL?.absoluteString)
        self.termsURL = Self.httpsURL(termsURL?.absoluteString)
        let email = supportEmail?.trimmingCharacters(in: .whitespacesAndNewlines)
        self.supportEmail = Self.isValidEmail(email) ? email : nil
    }

    var supportURL: URL? {
        guard let supportEmail else { return nil }
        var components = URLComponents()
        components.scheme = "mailto"
        components.path = supportEmail
        return components.url
    }

    private static func httpsURL(_ rawValue: String?) -> URL? {
        guard let rawValue, !rawValue.isEmpty,
              let components = URLComponents(string: rawValue),
              components.scheme?.lowercased() == "https",
              let host = components.host, !host.isEmpty,
              components.user == nil,
              components.password == nil,
              components.query == nil,
              components.fragment == nil,
              let url = components.url else { return nil }
        return url
    }

    private static func isValidEmail(_ email: String?) -> Bool {
        guard let email, !email.isEmpty,
              !email.unicodeScalars.contains(where: { $0.value < 0x20 || $0.value == 0x7F }),
              !email.contains(where: { $0.isWhitespace || $0.isNewline }),
              !email.contains(where: { "?#%/\\,;:\"<>".contains($0) }) else {
            return false
        }
        let parts = email.split(separator: "@", omittingEmptySubsequences: false)
        return parts.count == 2 && !parts[0].isEmpty && parts[1].contains(".") &&
            !parts[1].hasPrefix(".") && !parts[1].hasSuffix(".")
    }
}

enum AppConfigurationError: Error, Equatable {
    case missingAPIBaseURL
    case invalidAPIBaseURL(String)
    case missingAppLinkBaseURL
    case invalidAppLinkBaseURL(String)
}
