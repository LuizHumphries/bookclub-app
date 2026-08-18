import Foundation
import Observation

struct AuthUser: Decodable, Equatable {
    let id: String?
    let name: String?
    let email: String?
    let emailVerified: Bool?
    let image: String?

    var displayName: String {
        if let name, !name.isEmpty { return name }
        return email ?? "Bookclub reader"
    }
}

private struct SignInRequest: Encodable {
    let email: String
    let password: String
}

private struct SignUpRequest: Encodable {
    let name: String
    let email: String
    let password: String
    let confirmPassword: String
}

private struct SignOutRequest: Encodable {
    let session: String
}

private struct DeleteAccountRequest: Encodable {
    let password: String
}

/// `POST /v1/auth/sign-out` takes `this` or `all`. The account screen only ever ends
/// the session on this device; `all` exists for a future "sign out everywhere".
enum SignOutScope: String {
    case this
    case all
}

enum AuthServiceError: Error {
    case missingSessionToken
}

@MainActor
@Observable
final class AuthService {
    @ObservationIgnored private let client: APIClient
    @ObservationIgnored private let tokenStore: any AuthTokenStore

    var currentUser: AuthUser?
    var isRestoringSession = false
    /// The keychain refused the token: the session is usable now and gone at the
    /// next launch. The UI says so rather than letting the reader find out.
    var sessionIsMemoryOnly = false

    var isAuthenticated: Bool {
        currentUser != nil
    }

    init(
        configuration: AppConfiguration,
        session: URLSession = .shared,
        tokenStore: any AuthTokenStore = ResilientTokenStore()
    ) {
        self.tokenStore = tokenStore
        self.client = APIClient(
            baseURL: configuration.apiBaseURL,
            session: session,
            tokenStore: tokenStore
        )
    }

    func signIn(email: String, password: String) async throws -> AuthUser {
        let response = try await client.post(
            path: "v1/auth/sign-in",
            body: SignInRequest(email: email, password: password),
            response: AuthUser.self
        )

        try persistSessionToken(from: response.response)
        currentUser = response.value
        return response.value
    }

    func signUp(
        name: String,
        email: String,
        password: String,
        confirmPassword: String
    ) async throws -> AuthUser {
        let response = try await client.post(
            path: "v1/auth/sign-up",
            body: SignUpRequest(
                name: name,
                email: email,
                password: password,
                confirmPassword: confirmPassword
            ),
            response: AuthUser.self
        )

        try persistSessionToken(from: response.response)
        currentUser = response.value
        return response.value
    }

    func signOut(scope: SignOutScope = .this) async throws {
        do {
            try await client.post(
                path: "v1/auth/sign-out",
                body: SignOutRequest(session: scope.rawValue),
                authenticated: true
            )
        } catch let error as APIClientError where error.isUnauthorized {
            // The server already considers the session gone. Clearing the device is
            // then the whole job, and refusing to do it would strand the reader.
        }

        try clearLocalSession()
    }

    /// Deleting requires the current password, and the server refuses while the
    /// reader still owns clubs — both errors surface to the caller unchanged.
    func deleteAccount(password: String) async throws {
        try await client.delete(
            path: "v1/auth/account",
            body: DeleteAccountRequest(password: password),
            authenticated: true
        )

        try clearLocalSession()
    }

    func restoreSession() async throws {
        isRestoringSession = true
        defer { isRestoringSession = false }

        guard try tokenStore.read() != nil else {
            currentUser = nil
            return
        }

        do {
            currentUser = try await client.get(
                path: "v1/auth/me",
                response: AuthUser.self,
                authenticated: true
            ).value
        } catch let error as APIClientError where error.isUnauthorized {
            try? tokenStore.delete()
            currentUser = nil
        }
    }

    /// Leaves the authenticated UI even if the keychain write fails — the caller
    /// still sees the storage error, but never on a screen it can no longer reach.
    private func clearLocalSession() throws {
        defer {
            currentUser = nil
            sessionIsMemoryOnly = false
        }
        try tokenStore.delete()
    }

    private func persistSessionToken(from response: HTTPURLResponse) throws {
        guard let token = response.value(forHTTPHeaderField: "set-auth-token")?.trimmingCharacters(in: .whitespacesAndNewlines),
              !token.isEmpty else {
            throw AuthServiceError.missingSessionToken
        }

        try tokenStore.save(token)
        sessionIsMemoryOnly = (tokenStore as? ResilientTokenStore)?.isMemoryOnly ?? false
    }
}
