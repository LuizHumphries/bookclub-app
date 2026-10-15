import Foundation

enum APIClientError: Error {
    case invalidURL
    /// A contract path identifier failed its UUID validation before any request was built.
    case invalidIdentifier
    case transport(Error)
    case invalidResponse
    case http(status: Int, code: APIErrorCode, message: String)
    /// A rate-limited response may include the server's exact retry window.
    /// Keep it distinct so resend flows can honor `Retry-After` without weakening
    /// the existing three-field HTTP error seam used by other callers.
    case rateLimited(status: Int, code: APIErrorCode, message: String, retryAfterSeconds: Int?)
    case emptyResponse
    case decoding(Error)
}

/// Shared by every service that borrows the authenticated API client. Keeping this
/// reference outside the value type means a 401 from a copied client reaches the one
/// session owner without allowing an older bearer response to invalidate a newer login.
@MainActor
final class APIClientSessionInvalidation {
    var handler: ((String) -> Void)?
}

extension APIClientError {
    var serverMessage: String? {
        switch self {
        case let .http(_, _, message), let .rateLimited(_, _, message, _):
            return message
        default:
            return nil
        }
    }

    var errorCode: APIErrorCode? {
        switch self {
        case let .http(_, code, _), let .rateLimited(_, code, _, _):
            return code
        default:
            return nil
        }
    }

    var isUnauthorized: Bool {
        let status: Int
        switch self {
        case let .http(value, _, _), let .rateLimited(value, _, _, _):
            status = value
        default:
            return false
        }
        // Only the HTTP status establishes an authentication boundary. A 400/403
        // envelope may legitimately carry the UNAUTHORIZED domain code for an
        // operation-specific validation path and must not sign out a live session.
        return status == 401
    }

    var retryAfterSeconds: Int? {
        guard case let .rateLimited(_, _, _, seconds) = self else { return nil }
        return seconds
    }

    var isRateLimited: Bool {
        if case .rateLimited = self { return true }
        return false
    }
}

/// Converts an API code to the selected product language. The server message remains
/// available through `serverMessage` for diagnostics, but never becomes UI copy.
func localizedAPIErrorMessage(
    for error: Error,
    copy: BookclubCopy,
    fallback: String
) -> String {
    guard let apiError = error as? APIClientError else { return fallback }
    return copy.apiErrorMessage(code: apiError.errorCode?.rawValue, fallback: fallback)
}
