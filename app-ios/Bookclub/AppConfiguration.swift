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

enum AppConfigurationError: Error, Equatable {
    case missingAPIBaseURL
    case invalidAPIBaseURL(String)
    case missingAppLinkBaseURL
    case invalidAppLinkBaseURL(String)
}
