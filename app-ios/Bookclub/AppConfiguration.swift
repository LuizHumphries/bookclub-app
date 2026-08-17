import Foundation

struct AppConfiguration: Equatable, Sendable {
    let apiBaseURL: URL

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

        apiBaseURL = url
    }
}

enum AppConfigurationError: Error, Equatable {
    case missingAPIBaseURL
    case invalidAPIBaseURL(String)
}
