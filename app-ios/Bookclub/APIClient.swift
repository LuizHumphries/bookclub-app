import Foundation

struct APIResponse<Value> {
    let value: Value
    let response: HTTPURLResponse
}

struct APIErrorEnvelope: Decodable {
    let code: String
    let message: String
}

enum APIErrorCode: Equatable {
    case known(String)
    case unknown(String)

    init(rawValue: String) {
        if Self.knownValues.contains(rawValue) {
            self = .known(rawValue)
        } else {
            self = .unknown(rawValue)
        }
    }

    var rawValue: String {
        switch self {
        case let .known(value), let .unknown(value):
            return value
        }
    }

    static let knownValues: Set<String> = [
        "BAD_GATEWAY",
        "BOOK_EDITION_UNAVAILABLE",
        "BOOK_METADATA_INVALID",
        "BOOK_PROVIDER_UNAVAILABLE",
        "BAD_REQUEST",
        "CLUB_BOOK_IN_USE",
        "CLUB_BOOK_LIMIT_REACHED",
        "CLUB_BOOK_NOT_AVAILABLE",
        "CLUB_BOOK_NOT_FOUND",
        "CLUB_BOOK_PAST_READ",
        "CLUB_BOOK_NOT_CURRENT",
        "CLUB_BOOK_GRACE_ACTIVE",
        "CLUB_BOOK_NOT_FREE_CHOICE",
        "CLUB_BOOK_STATE_CONFLICT",
        "CLUB_PAST_READ_MEMBER_INVALID",
        "CLUB_CAPACITY_REACHED",
        "CLUB_CLOSED",
        "CLUB_NOT_CLOSED",
        "CLUB_OWNERSHIP_TRANSFER_REQUIRED",
        "CLUB_READING_ALREADY_EXISTS",
        "CLUB_READING_NOT_ACTIVE",
        "CLUB_READING_NOT_FOUND",
        "CLUB_READING_NOT_PENDING",
        "DATABASE_BAD_CONNECTION",
        "EMAIL_ALREADY_VERIFIED",
        "EMAIL_NOT_VERIFIED",
        "FORBIDDEN",
        "IDEMPOTENCY_KEY_REUSED",
        "INTERNAL_SERVER_ERROR",
        "INVALID_BODY",
        "INVALID_EMAIL_OR_PASSWORD",
        "INVALID_PARAMS",
        "INVALID_PASSWORD",
        "INVALID_QUERY",
        "INVALID_READING_RECORD_TRANSITION",
        "INVALID_TOKEN",
        "INVITATION_ALREADY_ACCEPTED",
        "INVITATION_EXPIRED",
        "INVITATION_NOT_FOUND",
        "INVITATION_REVOKED",
        "MEMBERSHIP_ALREADY_EXISTS",
        "MEMBERSHIP_NOT_ACTIVE",
        "MEMBERSHIP_NOT_BLOCKED",
        "MEMBERSHIP_NOT_FOUND",
        "MEMBERSHIP_ROLE_CONFLICT",
        "NOT_FOUND",
        "OWNERSHIP_TRANSFER_REQUIRED",
        "PAGE_COUNT_EXCEEDED",
        "PAGE_REACTION_ALREADY_EXISTS",
        "PAGE_REACTION_LIMIT_REACHED",
        "PAGE_REACTION_MEDIA_QUOTA_EXCEEDED",
        "PASSWORD_TOO_LONG",
        "PASSWORD_TOO_SHORT",
        "PAYLOAD_TOO_LARGE",
        "READING_RECORD_CONNECTED",
        "REVIEW_ALREADY_EXISTS",
        "SERVICE_UNAVAILABLE",
        "SHARED_READING_DEADLINE",
        "SHARED_READING_DEADLINE_PASSED",
        "SHARED_READING_POLL_ALREADY_OPEN",
        "SHARED_READING_POLL_BOOK_CONFLICT",
        "SHARED_READING_POLL_CLOSED",
        "SHARED_READING_POLL_NOT_FOUND",
        "SHARED_READING_POLL_OPTION_NOT_FOUND",
        "SHARED_READING_ROUND_ACTIVE",
        "SHARED_READING_ROUND_BOOK_CONFLICT",
        "SHARED_READING_ROUND_FINALIZED",
        "SHARED_READING_ROUND_GATE_OPEN",
        "SHARED_READING_ROUND_MODE_CONFLICT",
        "SHARED_READING_ROUND_NOT_FOUND",
        "SHARED_READING_ROUND_REQUIRED",
        "SHARED_READING_ROUND_SCHEDULED",
        "TOKEN_EXPIRED",
        "TOO_MANY_REQUESTS",
        "UNAUTHORIZED",
        "UNPROCESSABLE_ENTITY",
        "UNSUPPORTED_MEDIA_TYPE",
        "USER_ALREADY_EXISTS_USE_ANOTHER_EMAIL",
        "USER_BOOK_CONNECTED",
        "USER_BOOK_LIMIT_REACHED",
        "USER_CLUB_LIMIT_REACHED"
    ]
}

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

@MainActor
struct APIClient {
    /// One coder each, for the whole app. `JSONEncoder()`/`JSONDecoder()` were being
    /// allocated inside six request paths, so every call built and threw away a coder —
    /// and the club screen alone fires four of those at once. Both are value types with
    /// no shared mutable state once configured, so a `static let` is safe to share.
    private static let encoder = JSONEncoder()
    private static let decoder = JSONDecoder()

    let baseURL: URL
    let session: URLSession
    let tokenStore: any AuthTokenStore
    let sessionInvalidation: APIClientSessionInvalidation?

    init(
        baseURL: URL,
        session: URLSession? = nil,
        tokenStore: any AuthTokenStore = KeychainTokenStore(),
        sessionInvalidation: APIClientSessionInvalidation? = nil
    ) {
        self.baseURL = baseURL
        Self.removeLegacyCookies(for: baseURL)
        self.session = session ?? Self.makeCookieIsolatedSession()
        self.tokenStore = tokenStore
        self.sessionInvalidation = sessionInvalidation
    }

    func post<Body: Encodable, Response: Decodable>(
        path: String,
        body: Body,
        response: Response.Type,
        authenticated: Bool = false
    ) async throws -> APIResponse<Response> {
        let bodyData = try Self.encoder.encode(body)
        return try await send(
            method: "POST",
            path: path,
            body: bodyData,
            response: response,
            authenticated: authenticated
        )
    }

    func patch<Body: Encodable, Response: Decodable>(
        path: String,
        body: Body,
        response: Response.Type,
        authenticated: Bool = false
    ) async throws -> APIResponse<Response> {
        try await send(
            method: "PATCH",
            path: path,
            body: try Self.encoder.encode(body),
            response: response,
            authenticated: authenticated
        )
    }

    /// A bearer-only mutation such as push-installation registration answers with an
    /// empty 204 body, so callers need only the validated response status.
    @discardableResult
    func put<Body: Encodable>(
        path: String,
        body: Body,
        authenticated: Bool = false
    ) async throws -> HTTPURLResponse {
        try await perform(
            method: "PUT",
            path: path,
            body: try Self.encoder.encode(body),
            authenticated: authenticated
        ).response
    }

    func get<Response: Decodable>(
        path: String,
        query: [URLQueryItem] = [],
        cachePolicy: URLRequest.CachePolicy = .useProtocolCachePolicy,
        response: Response.Type,
        authenticated: Bool = false
    ) async throws -> APIResponse<Response> {
        try await send(
            method: "GET",
            path: path,
            query: query,
            body: nil,
            response: response,
            authenticated: authenticated,
            cachePolicy: cachePolicy
        )
    }

    /// Returns an authenticated response body without attempting JSON decoding. PageReaction
    /// media is protected binary data and must travel through this session fence rather than a
    /// bearer URL handed to an image loader.
    func getData(
        path: String,
        query: [URLQueryItem] = [],
        cachePolicy: URLRequest.CachePolicy = .useProtocolCachePolicy,
        authenticated: Bool = false
    ) async throws -> APIResponse<Data> {
        guard authenticated else { throw APIClientError.invalidResponse }
        guard Self.isPageReactionMediaPath(path) else { throw APIClientError.invalidResponse }
        guard (try? tokenStore.read())?.isEmpty == false else { throw APIClientError.invalidResponse }
        let (data, response) = try await perform(
            method: "GET",
            path: path,
            query: query,
            body: nil,
            authenticated: authenticated,
            cachePolicy: cachePolicy
        )
        guard response.statusCode == 200 else { throw APIClientError.invalidResponse }
        guard !data.isEmpty, data.count <= 1_000_000 else { throw APIClientError.invalidResponse }
        let mimeType = response.value(forHTTPHeaderField: "Content-Type")?
            .split(separator: ";", maxSplits: 1)
            .first
            .map { String($0).trimmingCharacters(in: .whitespacesAndNewlines).lowercased() }
        guard let mimeType,
              ["image/jpeg", "image/png", "image/webp", "image/gif"].contains(mimeType) else {
            throw APIClientError.invalidResponse
        }
        return APIResponse(value: data, response: response)
    }

    private static func isPageReactionMediaPath(_ path: String) -> Bool {
        let components = path.split(separator: "/", omittingEmptySubsequences: true)
        let isPositivePage: (Substring) -> Bool = { value in
            guard let page = Int(value) else { return false }
            return page > 0
        }
        let hasIdentifier: (Substring) -> Bool = { !$0.isEmpty }

        if components.count == 8,
           components[0] == "v1",
           components[1] == "user-books",
           components[3] == "pages",
           components[5] == "reactions",
           components[7] == "media" {
            return hasIdentifier(components[2])
                && isPositivePage(components[4])
                && hasIdentifier(components[6])
        }
        if components.count == 10,
           components[0] == "v1",
           components[1] == "clubs",
           components[3] == "club-books",
           components[5] == "pages",
           components[7] == "reactions",
           components[9] == "media" {
            return hasIdentifier(components[2])
                && hasIdentifier(components[4])
                && isPositivePage(components[6])
                && hasIdentifier(components[8])
        }
        return false
    }

    /// `sign-out` and `deleteAccount` answer `200`/`204` with an empty body, so there
    /// is nothing to decode — only the status to validate.
    @discardableResult
    func post<Body: Encodable>(
        path: String,
        body: Body,
        authenticated: Bool = false
    ) async throws -> HTTPURLResponse {
        try await perform(
            method: "POST",
            path: path,
            body: try Self.encoder.encode(body),
            authenticated: authenticated
        ).response
    }

    /// A contract operation whose POST success is both a status and an empty body
    /// can inspect the raw payload without decoding or silently discarding it.
    func postResponse<Body: Encodable>(
        path: String,
        body: Body,
        authenticated: Bool = false
    ) async throws -> (data: Data, response: HTTPURLResponse) {
        try await perform(
            method: "POST",
            path: path,
            body: try Self.encoder.encode(body),
            authenticated: authenticated
        )
    }

    /// A POST with nothing to say: the path and the session are the whole request.
    /// `email-verification` works this way — the address comes from the token.
    @discardableResult
    func post(path: String, authenticated: Bool = false) async throws -> HTTPURLResponse {
        try await perform(
            method: "POST",
            path: path,
            body: nil,
            authenticated: authenticated
        ).response
    }

    @discardableResult
    func delete<Body: Encodable>(
        path: String,
        body: Body,
        authenticated: Bool = false
    ) async throws -> HTTPURLResponse {
        try await perform(
            method: "DELETE",
            path: path,
            body: try Self.encoder.encode(body),
            authenticated: authenticated
        ).response
    }

    /// A contract operation whose success is both a status and an empty body can
    /// inspect the raw payload without weakening the existing response-only delete
    /// seam used by other callers.
    func deleteResponse<Body: Encodable>(
        path: String,
        body: Body,
        authenticated: Bool = false
    ) async throws -> (data: Data, response: HTTPURLResponse) {
        try await perform(
            method: "DELETE",
            path: path,
            body: try Self.encoder.encode(body),
            authenticated: authenticated
        )
    }

    private func send<Response: Decodable>(
        method: String,
        path: String,
        query: [URLQueryItem] = [],
        body: Data?,
        response: Response.Type,
        authenticated: Bool,
        cachePolicy: URLRequest.CachePolicy = .useProtocolCachePolicy
    ) async throws -> APIResponse<Response> {
        let (data, httpResponse) = try await perform(
            method: method,
            path: path,
            query: query,
            body: body,
            authenticated: authenticated,
            cachePolicy: cachePolicy
        )

        guard !data.isEmpty else {
            throw APIClientError.emptyResponse
        }

        do {
            return APIResponse(
                value: try Self.decoder.decode(Response.self, from: data),
                response: httpResponse
            )
        } catch {
            throw APIClientError.decoding(error)
        }
    }

    /// Everything up to and including status validation. Whether a body is expected
    /// back is the caller's business.
    private func perform(
        method: String,
        path: String,
        query: [URLQueryItem] = [],
        body: Data?,
        authenticated: Bool,
        cachePolicy: URLRequest.CachePolicy = .useProtocolCachePolicy
    ) async throws -> (data: Data, response: HTTPURLResponse) {
        var url = baseURL.appendingPathComponent(path)

        // `URLComponents` is what percent-encodes a reader's search term; building the
        // string by hand is how "brave new world" becomes a malformed URL.
        if !query.isEmpty {
            guard var components = URLComponents(url: url, resolvingAgainstBaseURL: false) else {
                throw APIClientError.invalidURL
            }
            components.queryItems = query
            guard let composed = components.url else {
                throw APIClientError.invalidURL
            }
            url = composed
        }

        var request = URLRequest(url: url, cachePolicy: cachePolicy)
        request.httpMethod = method
        // The API uses an explicit bearer transport. Do not let a legacy Better Auth
        // cookie silently become a second session credential, even if a caller supplied
        // a URLSession with a shared cookie store.
        request.httpShouldHandleCookies = false
        request.setValue("application/json", forHTTPHeaderField: "Accept")

        if let body {
            request.httpBody = body
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        }

        let requestToken: String?
        if authenticated, let token = try tokenStore.read() {
            requestToken = token
            request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        } else {
            requestToken = nil
        }

        let data: Data
        let urlResponse: URLResponse

        do {
            (data, urlResponse) = try await session.data(for: request)
        } catch {
            // A request can outlive the session that created it. Once its bearer is
            // gone or replaced, even a transport failure belongs to the old session
            // and must not surface as a live-screen error or trigger a retry there.
            if authenticated, !isCurrentSession(requestToken) {
                throw CancellationError()
            }
            throw APIClientError.transport(error)
        }

        guard let httpResponse = urlResponse as? HTTPURLResponse else {
            throw APIClientError.invalidResponse
        }

        // Check the bearer before status handling and decoding. This covers both a
        // late 401 (which must not invalidate the newer login) and a late 2xx (which
        // must not publish old data or rotate credentials into the new session).
        if authenticated, !isCurrentSession(requestToken) {
            throw CancellationError()
        }

        guard (200...299).contains(httpResponse.statusCode) else {
            if httpResponse.statusCode == 401,
               authenticated,
               let requestToken,
               (try? tokenStore.read()) == requestToken {
                sessionInvalidation?.handler?(requestToken)
            }
            let envelope = try? Self.decoder.decode(APIErrorEnvelope.self, from: data)
            if httpResponse.statusCode == 429 {
                throw APIClientError.rateLimited(
                    status: httpResponse.statusCode,
                    code: APIErrorCode(rawValue: envelope?.code ?? "HTTP_429"),
                    message: envelope?.message ?? HTTPURLResponse.localizedString(forStatusCode: httpResponse.statusCode),
                    retryAfterSeconds: httpResponse.value(forHTTPHeaderField: "Retry-After").flatMap(Int.init)
                )
            }
            if let envelope {
                throw APIClientError.http(
                    status: httpResponse.statusCode,
                    code: APIErrorCode(rawValue: envelope.code),
                    message: envelope.message
                )
            }

            throw APIClientError.http(
                status: httpResponse.statusCode,
                code: APIErrorCode(rawValue: "HTTP_\(httpResponse.statusCode)"),
                message: HTTPURLResponse.localizedString(forStatusCode: httpResponse.statusCode)
            )
        }

        if authenticated, method.uppercased() != "GET", Self.isBadgeAffectingMutation(path: path) {
            NotificationCenter.default.post(
                name: .bookclubBadgeAffectingMutationSucceeded,
                object: nil
            )
        }

        return (data, httpResponse)
    }

    private static func isBadgeAffectingMutation(path: String) -> Bool {
        let normalized = path.hasPrefix("/") ? String(path.dropFirst()) : path
        return normalized == "v1/clubs" ||
            normalized.hasPrefix("v1/clubs/") ||
            normalized == "v1/club-invitations" ||
            normalized.hasPrefix("v1/club-invitations/") ||
            normalized == "v1/user-books" ||
            normalized.hasPrefix("v1/user-books/") ||
            normalized == "v1/reading-records" ||
            normalized.hasPrefix("v1/reading-records/")
    }

    private func isCurrentSession(_ requestToken: String?) -> Bool {
        // A protected request without a bearer is still an authenticated request,
        // but there is no old session to protect. Once a bearer was captured, every
        // response must come from that same session generation.
        guard requestToken != nil else { return true }
        return (try? tokenStore.read()) == requestToken
    }

    private static func makeCookieIsolatedSession() -> URLSession {
        let configuration = URLSessionConfiguration.ephemeral
        configuration.httpShouldSetCookies = false
        configuration.httpCookieAcceptPolicy = .never
        configuration.httpCookieStorage = nil
        return URLSession(configuration: configuration)
    }

    /// Older app builds used the shared cookie jar. Remove only cookies belonging to
    /// this configured API host; an unrelated website's cookies are not app state.
    private static func removeLegacyCookies(for baseURL: URL) {
        guard let host = baseURL.host?.lowercased() else { return }
        let storage = HTTPCookieStorage.shared

        for cookie in storage.cookies ?? [] {
            let cookieHost = cookie.domain.trimmingCharacters(in: CharacterSet(charactersIn: ".")).lowercased()
            guard cookieHost == host else { continue }
            storage.deleteCookie(cookie)
        }
    }
}
