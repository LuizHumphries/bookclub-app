import Foundation
import Observation

@MainActor
@Observable
final class AuthService {
    @ObservationIgnored private let client: APIClient
    /// Narrow application cleanup after authoritative account deletion, before identity is discarded.
    @ObservationIgnored var onAccountDeleted: (String) -> Void = { _ in }
    @ObservationIgnored private let tokenStore: any AuthTokenStore
    @ObservationIgnored private let sessionInvalidation: APIClientSessionInvalidation
    /// A foreground refresh can overlap a deep-link confirmation or profile edit.
    /// Only the newest session projection may publish, so an older response cannot put
    /// an unverified name/image snapshot back after a newer request has completed.
    @ObservationIgnored private var sessionProjectionGeneration: UInt = 0
    @ObservationIgnored private var restoreTask: Task<Void, Error>?

    var currentUser: AuthUser? {
        didSet { if currentUser == nil { age = nil } }
    }
    /// The server's age projection for the signed-in account. Nil until `auth/me` answers;
    /// sign-in does not carry it.
    private(set) var age: AccountAge?
    var isRestoringSession = false
    /// Launch recovery is distinct from signed-out. A reader with a valid saved token
    /// can retry a transient `/auth/me` failure without signing in again.
    var restoreState: AuthRestoreState = .restoring
    /// The keychain refused the token: the session is usable now and gone at the
    /// next launch. The UI says so rather than letting the reader find out.
    var sessionIsMemoryOnly = false
    /// Changes at each authentication boundary. Push registration caches this opaque
    /// value so a fresh bearer session re-registers even when the account ID is unchanged.
    private(set) var sessionGeneration = UUID()
    /// Set only for a transport-detected expiry. ContentView consumes it to preserve
    /// an invitation link while explicit sign-out still clears that intent.
    private(set) var didDetectSessionExpiry = false

    var isAuthenticated: Bool {
        currentUser != nil
    }

    /// The app's one configured client. Other services borrow it rather than building
    /// their own: a second client would carry a second token store, and in the keychain
    /// fallback case that store is empty.
    var apiClient: APIClient { client }

    init(
        configuration: AppConfiguration,
        session: URLSession? = nil,
        tokenStore: any AuthTokenStore = ResilientTokenStore()
    ) {
        self.tokenStore = tokenStore
        let sessionInvalidation = APIClientSessionInvalidation()
        self.sessionInvalidation = sessionInvalidation
        self.client = APIClient(
            baseURL: configuration.apiBaseURL,
            session: session,
            tokenStore: tokenStore,
            sessionInvalidation: sessionInvalidation
        )
        sessionInvalidation.handler = { [weak self] requestToken in
            guard let self else { return }
            // APIClient already compared this bearer with the current token. Keep the
            // parameter in the callback so a future caller cannot omit that boundary.
            guard !requestToken.isEmpty else { return }
            self.expireSessionForAuthentication()
        }
    }

    func signIn(email: String, password: String) async throws -> AuthUser {
        let response = try await client.post(
            path: "v1/auth/sign-in",
            body: SignInRequest(email: email, password: password),
            response: AuthUserEnvelope.self
        )

        guard response.response.statusCode == 200 else { throw APIClientError.invalidResponse }
        try persistSessionToken(from: response.response)
        sessionGeneration = UUID()
        installCurrentUser(response.value.user)
        age = response.value.age
        return response.value.user
    }

    func signUp(
        name: String,
        email: String,
        password: String,
        confirmPassword: String,
        acceptedTermsVersion: String,
        termsLocale: AppLanguage,
        birthYear: Int? = nil,
        birthMonth: Int? = nil
    ) async throws {
        let response = try await client.post(
            path: "v1/auth/sign-up",
            body: SignUpRequest(
                name: name,
                email: email,
                password: password,
                confirmPassword: confirmPassword,
                acceptedTerms: true,
                acceptedTermsVersion: acceptedTermsVersion,
                termsSource: "ios",
                termsAppVersion: Self.boundedMetadata(
                    Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String,
                    maximumLength: 64
                ),
                termsBuildNumber: Self.boundedMetadata(
                    Bundle.main.infoDictionary?["CFBundleVersion"] as? String,
                    maximumLength: 32
                ),
                termsLocale: termsLocale.rawValue,
                birthYear: birthYear,
                birthMonth: birthMonth
            )
        )
        guard response.statusCode == 202 else { throw APIClientError.invalidResponse }
    }

    func currentTermsPolicy(language: AppLanguage) async throws -> CurrentTermsPolicy {
        let response = try await client.get(
            path: "v1/auth/terms",
            query: [URLQueryItem(name: "locale", value: language.rawValue)],
            cachePolicy: .reloadIgnoringLocalCacheData,
            response: CurrentTermsPolicy.self
        )
        let expectedPath = language == .portugueseBR ? "/terms" : "/terms/en"
        let expectedQuery = [URLQueryItem(name: "version", value: response.value.version)]
        let documentURL = URLComponents(url: response.value.url, resolvingAgainstBaseURL: false)
        guard response.response.statusCode == 200,
              response.value.version == response.value.documentSha256,
              response.value.version.count == 64,
              let documentURL,
              allowsTermsDocumentTransport(documentURL),
              documentURL.host != nil,
              documentURL.path == expectedPath,
              documentURL.queryItems == expectedQuery else {
            throw APIClientError.invalidResponse
        }
        return response.value
    }

    private func allowsTermsDocumentTransport(_ documentURL: URLComponents) -> Bool {
        guard let scheme = documentURL.scheme?.lowercased() else { return false }
        if scheme == "https" { return true }

        #if DEBUG
        let localHosts: Set<String> = ["localhost", "127.0.0.1", "::1", "10.0.2.2"]
        guard scheme == "http",
              client.baseURL.scheme?.lowercased() == "http",
              let apiHost = client.baseURL.host?.lowercased(),
              localHosts.contains(apiHost),
              documentURL.host?.lowercased() == apiHost else {
            return false
        }
        let apiPort = client.baseURL.port ?? 80
        let documentPort = documentURL.port ?? 80
        return documentPort == apiPort
        #else
        return false
        #endif
    }

    func signOut(
        scope: SignOutScope = .this,
        expectedGeneration: UUID? = nil
    ) async throws {
        let generation = expectedGeneration ?? sessionGeneration
        guard sessionGeneration == generation else { return }
        do {
            let response = try await client.post(
                path: "v1/auth/sign-out",
                body: SignOutRequest(session: scope.rawValue),
                authenticated: true
            )
            guard response.statusCode == 200 else { throw APIClientError.invalidResponse }
        } catch let error as APIClientError where error.isUnauthorized {
            // The server already considers the session gone. Clearing the device is
            // then the whole job, and refusing to do it would strand the reader.
        }

        guard sessionGeneration == generation else { return }
        try clearLocalSession()
    }

    /// A protected invitation request can reveal that the bearer session expired. The
    /// app must leave the authenticated shell immediately, but the link coordinator owns
    /// the decision to preserve the pending invitation while the reader signs in again.
    func expireSessionForAuthentication() {
        didDetectSessionExpiry = true
        sessionGeneration = UUID()
        invalidateSessionProjections()
        currentUser = nil
        sessionIsMemoryOnly = false
        restoreState = .signedOut
        try? tokenStore.delete()
    }

    func consumeDetectedSessionExpiry() -> Bool {
        defer { didDetectSessionExpiry = false }
        return didDetectSessionExpiry
    }

    /// Deleting requires the current password, and the server refuses while the
    /// reader still owns clubs — both errors surface to the caller unchanged.
    func deleteAccount(password: String) async throws {
        let deletedAccountID = currentUser?.id
        let response = try await client.delete(
            path: "v1/auth/account",
            body: DeleteAccountRequest(password: password),
            authenticated: true
        )

        guard response.statusCode == 204 else { throw APIClientError.invalidResponse }
        if let deletedAccountID { onAccountDeleted(deletedAccountID) }
        try clearLocalSession()
    }

    /// `POST /v1/auth/password-reset` mails a link. Unauthenticated on purpose — a
    /// reader who cannot log in still needs it — and it answers the same way whether or
    /// not the address has an account, so nothing here reveals who is registered.
    func requestPasswordReset(email: String) async throws {
        let response = try await client.post(
            path: "v1/auth/password-reset",
            body: PasswordResetRequest(email: email)
        )
        guard response.statusCode == 202 else { throw APIClientError.invalidResponse }
    }

    /// Unauthenticated and deliberately non-enumerating. This is the recovery path
    /// available from the post-signup instructions when delivery is delayed.
    @discardableResult
    func resendEmailVerification(email: String) async throws -> HTTPURLResponse {
        let response = try await client.post(
            path: "v1/auth/email-verification/resend",
            body: EmailVerificationResendRequest(email: email)
        )
        guard response.statusCode == 202 else { throw APIClientError.invalidResponse }
        return response
    }

    /// `POST /v1/auth/email-verification` mails a fresh confirmation link to whichever
    /// address the session belongs to — bearer-only, so there is no address to get wrong.
    func requestEmailVerification() async throws {
        let response = try await client.post(path: "v1/auth/email-verification", authenticated: true)
        guard response.statusCode == 202 else { throw APIClientError.invalidResponse }
    }

    /// Confirms the address encoded in a one-time link. This endpoint is token-only,
    /// so it also works when the reader opens the link before signing in.
    func confirmEmailVerification(token: String) async throws {
        let response = try await client.post(
            path: "v1/auth/email-verification/confirm",
            body: ConfirmEmailVerificationRequest(token: token)
        )
        guard response.statusCode == 204 else { throw APIClientError.invalidResponse }
    }

    /// Consumes the one-time password link and revokes every existing session.
    func resetPassword(token: String, newPassword: String, confirmPassword: String) async throws {
        let response = try await client.post(
            path: "v1/auth/password-reset/confirm",
            body: PasswordResetConfirmationRequest(
                token: token,
                newPassword: newPassword,
                confirmPassword: confirmPassword
            )
        )
        guard response.statusCode == 204 else { throw APIClientError.invalidResponse }
        invalidateSessionProjections()
        sessionGeneration = UUID()
        currentUser = nil
        restoreState = .signedOut
        try? tokenStore.delete()
    }

    /// Updates the authenticated profile and replaces the local safe user projection
    /// with the server's response so every visible surface changes together.
    @discardableResult
    func updateAccount(name: String? = nil, avatarPreset: String?? = nil) async throws -> AuthUser {
        let response = try await client.patch(
            path: "v1/auth/account",
            body: UpdateAccountRequest(name: name, avatarPreset: avatarPreset),
            response: AuthUserEnvelope.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else { throw APIClientError.invalidResponse }
        let updated = response.value.user
        installCurrentUser(updated)
        return updated
    }

    /// Quietly replaces the signed-in user's safe projection from `getSession`.
    /// This is separate from launch restoration so a foreground refresh never swaps
    /// the authenticated shell for the launch screen.
    func refreshCurrentUser() async throws {
        guard isAuthenticated else { return }
        try await fetchCurrentUser()
        if currentUser != nil {
            restoreState = .authenticated
        }
    }

    func restoreSession() async throws {
        if let restoreTask {
            try await restoreTask.value
            return
        }

        let task = Task { @MainActor [weak self] in
            guard let self else { return }
            try await self.performRestore()
        }
        restoreTask = task
        defer { restoreTask = nil }
        try await task.value
    }

    private func performRestore() async throws {
        isRestoringSession = true
        restoreState = .restoring
        defer { isRestoringSession = false }

        do {
            guard try tokenStore.read() != nil else {
                invalidateSessionProjections()
                currentUser = nil
                restoreState = .signedOut
                return
            }

            try await fetchCurrentUser()
            restoreState = currentUser == nil ? .signedOut : .authenticated
        } catch is CancellationError {
            throw CancellationError()
        } catch {
            // Keep the token and any existing projection. The next foreground event or
            // the explicit Retry action can ask the server again.
            if currentUser == nil {
                restoreState = .recoverableFailure
            }
            throw error
        }
    }

    private func fetchCurrentUser() async throws {
        sessionProjectionGeneration &+= 1
        let generation = sessionProjectionGeneration

        do {
            let response = try await client.get(
                path: "v1/auth/me",
                cachePolicy: .reloadIgnoringLocalCacheData,
                response: AuthUserEnvelope.self,
                authenticated: true
            )
            guard response.response.statusCode == 200 else { throw APIClientError.invalidResponse }
            let user = response.value.user
            guard generation == sessionProjectionGeneration else { return }
            currentUser = user
            age = response.value.age
            restoreState = .authenticated
        } catch let error as APIClientError where error.isUnauthorized {
            guard generation == sessionProjectionGeneration else { return }
            invalidateSessionProjections()
            sessionGeneration = UUID()
            try? tokenStore.delete()
            currentUser = nil
            restoreState = .signedOut
        }
    }

    /// Leaves the authenticated UI even if the keychain write fails — the caller
    /// still sees the storage error, but never on a screen it can no longer reach.
    private func clearLocalSession() throws {
        defer {
            invalidateSessionProjections()
            sessionGeneration = UUID()
            currentUser = nil
            sessionIsMemoryOnly = false
            restoreState = .signedOut
        }
        try tokenStore.delete()
    }

    /// Stores the reader's birth month once. The server owns every age rule: under-16
    /// answers 403 `AGE_UNDER_MINIMUM` and a second write answers 409 `AGE_ALREADY_SET`.
    func setBirthMonth(year: Int, month: Int) async throws {
        let response = try await client.put(
            path: "v1/auth/age",
            body: BirthMonthRequest(birthYear: year, birthMonth: month),
            response: AccountAgeEnvelope.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else { throw APIClientError.invalidResponse }
        // An older in-flight /me refresh must not overwrite this newer age.
        invalidateSessionProjections()
        age = response.value.age
    }

    /// Reports the store's adult/minor signal. The server treats it as untrusted and can
    /// only tighten assurance with it.
    func recordAgeSignal(source: String, result: String) async throws {
        let response = try await client.put(
            path: "v1/auth/age-signal",
            body: AgeSignalRequest(source: source, result: result),
            response: AccountAgeEnvelope.self,
            authenticated: true
        )
        guard response.response.statusCode == 200 else { throw APIClientError.invalidResponse }
        // An older in-flight /me refresh must not overwrite this newer age.
        invalidateSessionProjections()
        age = response.value.age
    }

    private func installCurrentUser(_ user: AuthUser) {
        invalidateSessionProjections()
        currentUser = user
        restoreState = .authenticated
    }

    private func invalidateSessionProjections() {
        sessionProjectionGeneration &+= 1
    }

    private static func boundedMetadata(
        _ rawValue: String?,
        maximumLength: Int
    ) -> String? {
        guard let value = rawValue?.trimmingCharacters(in: .whitespacesAndNewlines),
              !value.isEmpty,
              value.count <= maximumLength else {
            return nil
        }
        return value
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
