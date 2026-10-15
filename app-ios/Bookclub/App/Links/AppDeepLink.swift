import Foundation
import Observation
import SwiftUI

enum AppDeepLink: Equatable {
    case verifyEmail(token: String)
    case passwordReset(token: String)
    case clubInvitation(token: String)

    /// Parses only the two app-link families published by the API. The token is returned
    /// as a value, but this parser never logs or persists the URL that contained it.
    init?(url: URL, allowedHTTPSBaseURL: URL?) {
        guard let components = URLComponents(url: url, resolvingAgainstBaseURL: false),
              components.user == nil,
              components.password == nil,
              components.fragment == nil,
              let token = Self.token(from: components) else {
            return nil
        }

        let scheme = components.scheme?.lowercased()
        let host = components.host?.lowercased()

        if scheme == "bookclub" {
            // The custom fallback has one authority form only. In particular,
            // `bookclub://invite/path` is not the same link as `bookclub://invite`.
            guard components.port == nil else { return nil }
            switch (host, components.path) {
            case ("auth", "/verify-email"):
                self = .verifyEmail(token: token)
            case ("auth", "/password-reset"):
                self = .passwordReset(token: token)
            case ("invite", ""):
                guard InvitationTokenPolicy.isValid(token) else { return nil }
                self = .clubInvitation(token: token)
            default:
                return nil
            }
            return
        }

        guard scheme == "https",
              let allowedHTTPSBaseURL,
              allowedHTTPSBaseURL.scheme?.lowercased() == "https",
              let allowedHost = allowedHTTPSBaseURL.host?.lowercased(),
              allowedHTTPSBaseURL.user == nil,
              allowedHTTPSBaseURL.password == nil,
              allowedHTTPSBaseURL.query == nil,
              allowedHTTPSBaseURL.fragment == nil,
              host == allowedHost,
              components.port == allowedHTTPSBaseURL.port else {
            return nil
        }

        switch components.path {
        // The current AUTH_CLIENT_URL emits the root paths. Keep the existing
        // `/auth/*` aliases as well because the AASA contract publishes those paths.
        case "/verify-email", "/auth/verify-email":
            self = .verifyEmail(token: token)
        case "/password-reset", "/auth/password-reset":
            self = .passwordReset(token: token)
        case "/invite":
            guard InvitationTokenPolicy.isValid(token) else { return nil }
            self = .clubInvitation(token: token)
        default:
            return nil
        }
    }

    /// Compatibility overload for existing callers and tests. A host-only trust
    /// value never authorizes an unexpected incoming port.
    init?(url: URL, allowedHTTPSHost: String?) {
        let baseURL = allowedHTTPSHost.flatMap { host in
            URL(string: host.contains("://") ? host : "https://\(host)")
        }
        self.init(url: url, allowedHTTPSBaseURL: baseURL)
    }

    private static func token(from components: URLComponents) -> String? {
        // This app deliberately rejects unrelated query parameters. That keeps the
        // accepted link grammar small and avoids accepting a future parameter whose
        // semantics have not received the same security review.
        guard let items = components.queryItems,
              items.count == 1,
              let item = items.first,
              item.name == "token",
              let value = item.value,
              !value.isEmpty,
              !value.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
            return nil
        }
        return value
    }

}
