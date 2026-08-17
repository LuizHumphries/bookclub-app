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

    var isAuthenticated: Bool {
        currentUser != nil
    }

    init(
        configuration: AppConfiguration,
        session: URLSession = .shared,
        tokenStore: any AuthTokenStore = KeychainTokenStore()
    ) {
        self.tokenStore = tokenStore
        self.client = APIClient(
            baseURL: configuration.apiBaseURL,
            session: session,
            tokenStore: tokenStore
        )
    }

    func signIn(email: String, password: String) async throws -> AuthUser {
        // Operation ID: signIn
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
        // Operation ID: signUp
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

    func restoreSession() async throws {
        isRestoringSession = true
        defer { isRestoringSession = false }

        guard try tokenStore.read() != nil else {
            currentUser = nil
            return
        }

        do {
            // Operation ID: getSession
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

    private func persistSessionToken(from response: HTTPURLResponse) throws {
        guard let token = response.value(forHTTPHeaderField: "set-auth-token")?.trimmingCharacters(in: .whitespacesAndNewlines),
              !token.isEmpty else {
            throw AuthServiceError.missingSessionToken
        }

        try tokenStore.save(token)
    }
}
