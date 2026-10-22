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

/// Build-provided public destinations. Missing or invalid URLs fail closed; canonical
/// Terms URLs may carry the version hash used to retrieve a historical document.
struct LegalAccessConfiguration: Equatable, Sendable {
    let privacyPolicyURL: URL?
    let termsURL: URL?
    let supportEmail: String?
    private let apiBaseURL: URL?

    init(bundle: Bundle = .main) {
        self.init(infoDictionary: bundle.infoDictionary ?? [:])
    }

    init(infoDictionary: [String: Any]) {
        apiBaseURL = Self.httpsAPIBaseURL(infoDictionary["API_BASE_URL"] as? String)
        privacyPolicyURL = Self.httpsURL(infoDictionary["BOOKCLUB_PRIVACY_POLICY_URL"] as? String)
        termsURL = Self.httpsURL(infoDictionary["BOOKCLUB_TERMS_URL"] as? String)

        let rawEmail = (infoDictionary["BOOKCLUB_SUPPORT_EMAIL"] as? String)?
            .trimmingCharacters(in: .whitespacesAndNewlines)
        supportEmail = Self.isValidEmail(rawEmail) ? rawEmail : nil
    }

    init(privacyPolicyURL: URL?, termsURL: URL?, supportEmail: String?, apiBaseURL: URL? = nil) {
        self.privacyPolicyURL = Self.httpsURL(privacyPolicyURL?.absoluteString)
        self.termsURL = Self.httpsURL(termsURL?.absoluteString)
        self.apiBaseURL = Self.httpsAPIBaseURL(apiBaseURL?.absoluteString)
        let email = supportEmail?.trimmingCharacters(in: .whitespacesAndNewlines)
        self.supportEmail = Self.isValidEmail(email) ? email : nil
    }

    func privacyPolicyURL(for language: AppLanguage) -> URL? {
        localizedURL(privacyPolicyURL, document: .privacy, language: language)
    }

    func termsURL(for language: AppLanguage) -> URL? {
        localizedURL(termsURL, document: .terms, language: language)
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
              components.fragment == nil,
              permitsQuery(components.percentEncodedQuery, path: components.path),
              let url = components.url else { return nil }
        return url
    }

    private static func httpsAPIBaseURL(_ rawValue: String?) -> URL? {
        guard let rawValue, !rawValue.isEmpty,
              let components = URLComponents(string: rawValue),
              components.scheme?.lowercased() == "https",
              let host = components.host, !host.isEmpty,
              components.user == nil,
              components.password == nil,
              components.query == nil,
              components.fragment == nil else { return nil }
        return components.url
    }

    private static func permitsQuery(_ query: String?, path: String) -> Bool {
        guard let query else { return true }
        guard path == "/terms" || path == "/terms/en" else { return false }
        return query.range(of: #"^version=[0-9a-f]{64}$"#, options: .regularExpression) != nil
    }

    private func localizedURL(_ url: URL?, document: LegalDocument, language: AppLanguage) -> URL? {
        guard let url else { return nil }
        guard let apiBaseURL,
              var current = URLComponents(url: url, resolvingAgainstBaseURL: false),
              let apiBase = URLComponents(url: apiBaseURL, resolvingAgainstBaseURL: false),
              Self.hasSameOrigin(current, apiBase) else { return url }

        let isCanonicalPath: Bool
        switch document {
        case .privacy:
            isCanonicalPath = current.path == "/privacy" || current.path == "/privacy/en"
        case .terms:
            isCanonicalPath = current.path == "/terms" || current.path == "/terms/en"
        }
        guard isCanonicalPath else { return url }

        let suffix = language == .englishUS ? "/en" : ""
        switch document {
        case .privacy:
            current.path = "/privacy\(suffix)"
        case .terms:
            current.path = "/terms\(suffix)"
        }
        return current.url ?? url
    }

    private static func hasSameOrigin(_ lhs: URLComponents, _ rhs: URLComponents) -> Bool {
        guard lhs.scheme?.lowercased() == rhs.scheme?.lowercased(),
              lhs.host?.lowercased() == rhs.host?.lowercased() else { return false }
        return effectivePort(lhs) == effectivePort(rhs)
    }

    private static func effectivePort(_ components: URLComponents) -> Int? {
        if let port = components.port { return port }
        switch components.scheme?.lowercased() {
        case "https":
            return 443
        case "http":
            return 80
        default:
            return nil
        }
    }

    private enum LegalDocument {
        case privacy
        case terms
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
