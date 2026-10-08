import Foundation
import Observation
import SwiftUI

enum AuthDeepLink: Equatable {
    case verifyEmail(token: String)
    case passwordReset(token: String)
}

func authLinkRetryIsAvailable(_ state: AuthLinkResultState) -> Bool {
    state == .retryableConnectivity
}

func authLinkNeedsRecovery(_ state: AuthLinkResultState) -> Bool {
    state == .terminalExpiredOrUsed || state == .terminalMalformed
}

func accountRecoveryRoute(for link: AuthDeepLink) -> AccountRoute {
    switch link {
    case .verifyEmail: return .verificationRecovery
    case .passwordReset: return .forgotPassword
    }
}

func authLinkBackRoute() -> AccountRoute { .signIn }

enum InvitationTokenPolicy {
    static let minimumLength = 32
    static let maximumLength = 256

    static func isValid(_ token: String) -> Bool {
        guard (minimumLength...maximumLength).contains(token.count) else {
            return false
        }

        return token.unicodeScalars.allSatisfy { scalar in
            switch scalar.value {
            case 48...57, 65...90, 97...122, 45, 95:
                return true
            default:
                return false
            }
        }
    }

    /// Manual paste may contain harmless surrounding whitespace. URL parsing never
    /// trims, because accepting a transformed link would make the URL grammar differ
    /// from the backend route grammar.
    static func normalizedManualValue(_ rawValue: String) -> String? {
        let value = rawValue.trimmingCharacters(in: .whitespacesAndNewlines)
        return isValid(value) ? value : nil
    }
}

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

enum InvitationFailureCategory: Equatable, Sendable {
    case connectivity
    case unexpectedResponse
    case deterministic
    case unauthorized
}

struct InvitationFailure: Equatable, Sendable {
    let code: String?
    let category: InvitationFailureCategory
    let isTerminal: Bool
}

/// The view uses this projection instead of inspecting `code` as an optional signal.
/// A transport or malformed response therefore still has localized visible copy.
func invitationFailureMessage(_ failure: InvitationFailure, copy: BookclubCopy) -> String {
    copy.clubEnterFailed(code: failure.code, category: failure.category)
}

enum InvitationAcceptanceState: Equatable, Sendable {
    case idle
    case pending
    case accepting
    case awaitingAuthentication
    case failed(code: String?, retryKeepsMutationID: Bool)
    case terminal(code: String?)
}

/// The only in-memory record for a received invitation. The token is immutable for the
/// lifetime of this intent. A replacement link creates a new record, including a new
/// mutation ID on its first explicit accept.
struct PendingInvitationIntent: Equatable, Sendable {
    let id: UUID
    let token: String
    var clientMutationID: String?
    var authenticationHandoffAlreadyAttempted: Bool
}

/// Owns both the pending link and the side effect that consumes it. Views do not call
/// `ClubService.acceptInvitation` themselves: that would let an old sheet keep a POST
/// alive after a newer link replaced it. Keeping the request here gives us one global
/// gate and one identity check for every callback.
@MainActor
@Observable
final class AppLinkCoordinator {
    private(set) var pendingInvitation: PendingInvitationIntent?
    private(set) var acceptanceState: InvitationAcceptanceState = .idle
    private(set) var invitationFailure: InvitationFailure?
    private(set) var activeAcceptCount = 0
    private(set) var maxConcurrentAccepts = 0
    private(set) var isManualPresentationActive = false
    private var preserveInvitationThroughAuthentication = false
    private var activeAcceptTask: Task<Void, Never>?

    private static let terminalAcceptanceCodes: Set<String> = [
        "INVITATION_EXPIRED",
        "TOKEN_EXPIRED",
        "INVITATION_REVOKED",
        "INVITATION_ALREADY_ACCEPTED",
        "INVITATION_NOT_FOUND",
        "INVALID_TOKEN",
        "MEMBERSHIP_ALREADY_EXISTS",
        "CLUB_CAPACITY_REACHED",
        "CLUB_CLOSED",
        "USER_CLUB_LIMIT_REACHED",
        "FORBIDDEN",
        "MEMBERSHIP_NOT_ACTIVE",
        "MEMBERSHIP_NOT_FOUND",
        "CLUB_NOT_FOUND",
        "NOT_FOUND",
        "BAD_REQUEST",
        "INVALID_BODY",
        "INVALID_PARAMS",
        "UNPROCESSABLE_ENTITY"
    ]

    var pendingInvitationToken: String? { pendingInvitation?.token }
    var pendingInvitationIntentID: UUID? { pendingInvitation?.id }
    var pendingClientMutationID: String? { pendingInvitation?.clientMutationID }
    var authenticationHandoffAlreadyAttempted: Bool {
        pendingInvitation?.authenticationHandoffAlreadyAttempted ?? false
    }
    var isAccepting: Bool { activeAcceptCount > 0 }
    var shouldPresentRootInvitation: Bool {
        pendingInvitation != nil && !isManualPresentationActive
    }
    var canAdoptManualInvitation: Bool {
        activeAcceptCount == 0
    }
    var canAcceptCurrentInvitation: Bool {
        guard pendingInvitation != nil, activeAcceptCount == 0 else { return false }
        switch acceptanceState {
        case .pending, .failed:
            return true
        case .idle, .accepting, .awaitingAuthentication, .terminal:
            return false
        }
    }
    var invitationErrorCode: String? {
        switch acceptanceState {
        case let .failed(code, _), let .terminal(code):
            return code
        case .idle, .pending, .accepting, .awaitingAuthentication:
            return nil
        }
    }

    func stageInvitation(token: String) {
        guard InvitationTokenPolicy.isValid(token) else { return }
        // Reopening the exact same link is the same intent, even after a deterministic
        // error. A different link replaces the pending intent, but never cancels the
        // request already occupying the global gate.
        guard pendingInvitation?.token != token else { return }
        let intentID = UUID()
        pendingInvitation = PendingInvitationIntent(
            id: intentID,
            token: token,
            // The intent ID is the first mutation ID. It remains stable for a
            // response-less retry and for the one authentication handoff.
            clientMutationID: intentID.uuidString,
            authenticationHandoffAlreadyAttempted: false
        )
        acceptanceState = .pending
        invitationFailure = nil
    }

    /// Adopts a token typed into the manual form before any asynchronous work starts.
    /// The manual form and a received link therefore share the same immutable token,
    /// intent identity and client mutation ID. A request already occupying the global
    /// gate cannot be replaced by a manual tap.
    @discardableResult
    func adoptManualInvitation(token: String) -> PendingInvitationIntent? {
        guard let token = InvitationTokenPolicy.normalizedManualValue(token), canAdoptManualInvitation else {
            return nil
        }

        if let pendingInvitation, pendingInvitation.token == token {
            if case .terminal = acceptanceState {
                return pendingInvitation
            }
            acceptanceState = .pending
            invitationFailure = nil
            return pendingInvitation
        }

        let intentID = UUID()
        let intent = PendingInvitationIntent(
            id: intentID,
            token: token,
            clientMutationID: intentID.uuidString,
            authenticationHandoffAlreadyAttempted: false
        )
        pendingInvitation = intent
        acceptanceState = .pending
        invitationFailure = nil
        return intent
    }

    func beginManualPresentation() {
        isManualPresentationActive = true
    }

    func endManualPresentation() {
        isManualPresentationActive = false
    }

    /// The manual sheet is going away because the session is being handed to auth. The
    /// pending intent remains, but the authenticated shell must be free to present it
    /// again after sign-in.
    func releaseManualPresentationForAuthentication() {
        isManualPresentationActive = false
    }

    /// Explicit account-boundary cleanup. The active request is deliberately not
    /// cancelled; its eventual callback sees no matching intent and becomes harmless.
    func clearInvitation() {
        pendingInvitation = nil
        acceptanceState = .idle
        invitationFailure = nil
        preserveInvitationThroughAuthentication = false
    }

    /// A sheet may cancel only after the ambiguous request has finished. Session
    /// boundaries use `clearInvitation()` above, which is intentionally forceful.
    @discardableResult
    func cancelInvitation() -> Bool {
        guard activeAcceptCount == 0, acceptanceState != .awaitingAuthentication else {
            return false
        }
        clearInvitation()
        return true
    }

    /// Called by the real invitation sheet when it disappears without an explicit
    /// acceptance. The sheet supplies the intent it displayed, so a dismissal from an
    /// old sheet can never clear a newer link that replaced it. Post-success work keeps
    /// `activeAcceptCount` occupied, and authentication handoff keeps the preservation
    /// marker set; both paths deliberately retain the pending secret.
    @discardableResult
    func handleInvitationSheetDismiss(expectedIntentID: UUID) -> Bool {
        guard isCurrentIntent(expectedIntentID),
              activeAcceptCount == 0,
              acceptanceState != .awaitingAuthentication,
              !preserveInvitationThroughAuthentication else {
            return false
        }

        switch acceptanceState {
        case .pending, .failed, .terminal:
            return cancelInvitation()
        case .idle, .accepting, .awaitingAuthentication:
            return false
        }
    }

    /// Production lifecycle hook used by ContentView. Returning whether an invitation
    /// was intentionally retained makes the auth-boundary behavior directly testable.
    @discardableResult
    func sessionDidSignOut() -> Bool {
        if consumeInvitationAuthenticationPreservation() {
            isManualPresentationActive = false
            return true
        }
        clearInvitation()
        isManualPresentationActive = false
        return false
    }

    /// Production lifecycle hook used after a successful sign-in or session restore.
    func sessionDidBecomeAuthenticated() {
        clearAuthenticationPreservation()
        resumeInvitationAfterAuthentication()
    }

    /// Explicit account sign-out is different from the one auth handoff caused by a
    /// stale bearer token: it always discards the pending intent before the session ends.
    func explicitSignOut() {
        clearInvitation()
        isManualPresentationActive = false
    }

    func isCurrentIntent(_ intentID: UUID) -> Bool {
        pendingInvitation?.id == intentID
    }

    /// Starts at most one accept request for the current intent. The closure is injected
    /// so tests can hold request A open, stage B, and prove that A's callback cannot touch
    /// B. The real caller passes `ClubService.acceptInvitation` directly.
    @discardableResult
    func acceptCurrentInvitation(
        expectedIntentID: UUID,
        accept: @escaping (String, String) async throws -> APIClub,
        reload: @escaping () async -> Void,
        onRequiresAuthentication: @escaping () -> Void,
        onAccepted: @escaping (APIClub) -> Void,
        upsertAcceptedClub: @escaping (APIClub) -> Void = { _ in }
    ) -> Bool {
        guard let intent = pendingInvitation,
              intent.id == expectedIntentID,
              activeAcceptCount == 0,
              canAcceptCurrentInvitation else {
            return false
        }

        let mutationID: String
        if let existing = intent.clientMutationID {
            mutationID = existing
        } else {
            mutationID = UUID().uuidString
            pendingInvitation?.clientMutationID = mutationID
        }

        let token = intent.token
        acceptanceState = .accepting
        invitationFailure = nil
        activeAcceptCount = 1
        maxConcurrentAccepts = max(maxConcurrentAccepts, activeAcceptCount)

        activeAcceptTask = Task { [weak self] in
            do {
                let club = try await accept(token, mutationID)
                await self?.finishAcceptSuccess(
                    intentID: expectedIntentID,
                    club: club,
                    upsertAcceptedClub: upsertAcceptedClub,
                    reload: reload,
                    onAccepted: onAccepted
                )
            } catch {
                await self?.finishAcceptFailure(
                    intentID: expectedIntentID,
                    error: error,
                    onRequiresAuthentication: onRequiresAuthentication
                )
            }
        }
        return true
    }

    /// A 401 while accepting means the bearer session, not the invitation, is the
    /// problem. The marker belongs to this intent, so a second 401 cannot send the
    /// account through another login loop.
    func preserveInvitationForAuthentication() {
        guard pendingInvitation != nil else { return }
        pendingInvitation?.authenticationHandoffAlreadyAttempted = true
        preserveInvitationThroughAuthentication = true
        acceptanceState = .awaitingAuthentication
    }

    func consumeInvitationAuthenticationPreservation() -> Bool {
        defer { preserveInvitationThroughAuthentication = false }
        return pendingInvitation != nil && preserveInvitationThroughAuthentication
    }

    func clearAuthenticationPreservation() {
        preserveInvitationThroughAuthentication = false
    }

    /// Called when sign-in completes the one allowed handoff. Keep the same intent and
    /// mutation ID, but make the explicit Join button available again. A different link
    /// staged during sign-in is already `.pending` and is left untouched.
    func resumeInvitationAfterAuthentication() {
        guard pendingInvitation != nil,
              activeAcceptCount == 0,
              acceptanceState == .awaitingAuthentication else { return }
        preserveInvitationThroughAuthentication = false
        acceptanceState = .pending
    }

    private func finishAcceptSuccess(
        intentID: UUID,
        club: APIClub,
        upsertAcceptedClub: @escaping (APIClub) -> Void,
        reload: @escaping () async -> Void,
        onAccepted: @escaping (APIClub) -> Void
    ) async {
        // The gate stays occupied through reload, identity validation, cleanup and the
        // route callback. Otherwise Cancel or a second Join can begin while the first
        // server success is still being applied locally.
        defer { finishActiveRequest() }

        // The network response is data only. Check identity before the first local effect
        // so an old acceptance cannot publish into a newer link's store or UI state.
        guard isCurrentIntent(intentID) else { return }
        upsertAcceptedClub(club)
        // A publication callback is synchronous today, but keep the boundary explicit:
        // a callback may synchronously stage a replacement intent in a test or future
        // implementation, and the old response must stop there.
        guard isCurrentIntent(intentID) else { return }
        await reload()
        guard isCurrentIntent(intentID) else { return }

        pendingInvitation = nil
        acceptanceState = .idle
        invitationFailure = nil
        onAccepted(club)
    }

    private func finishAcceptFailure(
        intentID: UUID,
        error: Error,
        onRequiresAuthentication: @escaping () -> Void
    ) async {
        finishActiveRequest()

        // An old 401 is just as stale as an old success. It must not expire the session
        // or replace the current sheet's error.
        guard isCurrentIntent(intentID), let intent = pendingInvitation else { return }

        if let apiError = error as? APIClientError,
           apiError.isUnauthorized,
           !Self.terminalAcceptanceCodes.contains(apiError.errorCode?.rawValue ?? "") {
            if intent.authenticationHandoffAlreadyAttempted {
                pendingInvitation?.clientMutationID = nil
                let failure = InvitationFailure(
                    code: "UNAUTHORIZED_AFTER_HANDOFF",
                    category: .unauthorized,
                    isTerminal: true
                )
                invitationFailure = failure
                acceptanceState = .terminal(code: failure.code)
            } else {
                pendingInvitation?.authenticationHandoffAlreadyAttempted = true
                preserveInvitationThroughAuthentication = true
                acceptanceState = .awaitingAuthentication
                invitationFailure = nil
                guard isCurrentIntent(intentID) else { return }
                onRequiresAuthentication()
            }
            return
        }

        let failure = Self.failure(for: error)
        invitationFailure = failure

        // Only a response-less connectivity error is ambiguous. HTTP errors, decoding,
        // empty bodies, invalid responses, and all other deterministic failures end the
        // old mutation ID; the next explicit tap gets a fresh UUID.
        if failure.isTerminal {
            pendingInvitation?.clientMutationID = nil
            acceptanceState = .terminal(code: failure.code)
        } else if failure.category == .connectivity {
            acceptanceState = .failed(
                code: failure.code,
                retryKeepsMutationID: true
            )
        } else {
            pendingInvitation?.clientMutationID = nil
            acceptanceState = .failed(
                code: failure.code,
                retryKeepsMutationID: false
            )
        }
    }

    private static func failure(for error: Error) -> InvitationFailure {
        if let apiError = error as? APIClientError {
            switch apiError {
            case .transport:
                return InvitationFailure(
                    code: nil,
                    category: .connectivity,
                    isTerminal: false
                )
            case let .http(_, code, _):
                let rawCode = code.rawValue
                return InvitationFailure(
                    code: rawCode,
                    category: .deterministic,
                    isTerminal: terminalAcceptanceCodes.contains(rawCode)
                )
            case .rateLimited:
                return InvitationFailure(
                    code: "TOO_MANY_REQUESTS",
                    category: .deterministic,
                    isTerminal: false
                )
            case .invalidURL, .invalidIdentifier, .invalidResponse, .emptyResponse, .decoding:
                return InvitationFailure(
                    code: nil,
                    category: .unexpectedResponse,
                    isTerminal: false
                )
            }
        }

        if case ClubServiceError.emptyInvitationToken = error {
            return InvitationFailure(
                code: "INVALID_TOKEN",
                category: .deterministic,
                isTerminal: true
            )
        }

        return InvitationFailure(
            code: nil,
            category: .unexpectedResponse,
            isTerminal: false
        )
    }

    private func finishActiveRequest() {
        activeAcceptCount = max(0, activeAcceptCount - 1)
        activeAcceptTask = nil
    }
}

@MainActor
struct AuthSessionLifecycle {
    let authService: AuthService

    func scenePhaseDidChange(
        to phase: ScenePhase,
        afterInitialRestore: Bool
    ) async {
        guard phase == .active, afterInitialRestore else { return }

        if authService.restoreState == .recoverableFailure {
            // A launch failure is recoverable without throwing away the saved bearer.
            // One foreground transition gets one retry; restoreSession coalesces it
            // with any explicit Retry already in progress.
            try? await authService.restoreSession()
            return
        }

        guard authService.isAuthenticated else { return }

        // Verification may have completed in Safari, so the sign-in response is no
        // longer authoritative when the app returns. Connectivity failures preserve
        // the current shell; the next foreground transition makes another attempt.
        try? await authService.refreshCurrentUser()
    }
}

struct ContentView: View {
    let configuration: AppConfiguration
    let authService: AuthService

    @Environment(AppSettings.self) private var settings
    @Environment(\.scenePhase) private var scenePhase
    @State private var navigationPath = NavigationPath()
    @State private var accountModel: AccountViewModel
    @State private var hasFinishedInitialRestore = false
    @State private var pendingAuthLink: AuthDeepLink?
    @State private var appLinkCoordinator = AppLinkCoordinator()
    @State private var sessionExpiredNotice: String?

    init(configuration: AppConfiguration, authService: AuthService) {
        self.configuration = configuration
        self.authService = authService
        _accountModel = State(initialValue: AccountViewModel(authService: authService))
    }

    var body: some View {
        Group {
            if !hasFinishedInitialRestore || authService.isRestoringSession {
                BookclubLaunchView()
            } else if let pendingAuthLink {
                NavigationStack {
                    AuthLinkView(
                        link: pendingAuthLink,
                        model: accountModel,
                        onDone: finishAuthLink,
                        onRecover: recoverAuthLink
                    )
                }
            } else if authService.restoreState == .recoverableFailure {
                SessionRestoreRecoveryView {
                    Task { try? await authService.restoreSession() }
                }
            } else if authService.isAuthenticated {
                AppShellView(
                    authService: authService,
                    appLinkCoordinator: appLinkCoordinator
                )
            } else {
                NavigationStack(path: $navigationPath) {
                    AccountLandingView(
                        model: accountModel,
                        onNavigate: navigate,
                        sessionNotice: sessionExpiredNotice
                    )
                    .navigationDestination(for: AccountRoute.self) { route in
                        destination(for: route)
                    }
                }
            }
        }
        .tint(BookclubColor.primary)
        .preferredColorScheme(settings.theme.colorScheme)
        .onChange(of: authService.isAuthenticated) { _, isAuthenticated in
            if isAuthenticated {
                sessionExpiredNotice = nil
                // A successful sign-in completes the one preservation hand-off. A later
                // explicit sign-out is cleared by AppShell before AuthService changes.
                appLinkCoordinator.sessionDidBecomeAuthenticated()
                return
            }
            if authService.consumeDetectedSessionExpiry() {
                sessionExpiredNotice = BookclubCopy(language: settings.language).sessionExpired
                appLinkCoordinator.preserveInvitationForAuthentication()
            } else {
                sessionExpiredNotice = nil
            }
            // Signing out must not drop the reader back onto a stale form.
            appLinkCoordinator.sessionDidSignOut()
            // Password confirmation intentionally clears the session. Keep the success
            // state of the link screen visible until the reader chooses to return.
            guard pendingAuthLink == nil else { return }
            resetToLanding()
        }
        .onOpenURL { url in
            handleAppLink(url)
        }
        .onChange(of: scenePhase) { _, newPhase in
            let initialRestoreFinished = hasFinishedInitialRestore
            Task {
                if newPhase == .active {
                    await FirstLaunchNotificationPermissionCoordinator.shared
                        .attemptIfNeeded(settings: settings)
                }
                await AuthSessionLifecycle(authService: authService).scenePhaseDidChange(
                    to: newPhase,
                    afterInitialRestore: initialRestoreFinished
                )
            }
        }
        .task {
            if scenePhase == .active {
                await FirstLaunchNotificationPermissionCoordinator.shared
                    .attemptIfNeeded(settings: settings)
            }
            await settings.refreshLanguage()
            do {
                try await authService.restoreSession()
            } catch is CancellationError {
                return
            } catch {
                // The view below exposes the recoverable state and its explicit retry.
            }
            hasFinishedInitialRestore = true
        }
    }

    @ViewBuilder
    private func destination(for route: AccountRoute) -> some View {
        switch route {
        case .signIn:
            SignInView(
                model: accountModel,
                onNavigate: navigate,
                onReturnToLanding: resetToLanding
            )
        case .createAccount:
            CreateAccountView(
                model: accountModel,
                onNavigate: navigate
            )
        case .forgotPassword:
            PasswordResetView(model: accountModel)
        case .verifyEmail:
            EmailVerificationView(
                model: accountModel,
                onReturnToSignIn: showSignIn
            )
        case .verificationRecovery:
            VerificationRecoveryView(
                model: accountModel,
                onReturnToSignIn: showSignIn
            )
        case .emailNotVerified:
            EmailNotVerifiedView(
                model: accountModel,
                onReturnToSignIn: showSignIn
            )
        }
    }

    private func navigate(to route: AccountRoute) {
        accountModel.leaveScreen()
        navigationPath.append(route)
    }

    private func showSignIn() {
        accountModel.leaveScreen()
        navigationPath = NavigationPath()
        navigationPath.append(AccountRoute.signIn)
    }

    private func recoverAuthLink(_ link: AuthDeepLink) {
        let preservedEmail = accountModel.email
        pendingAuthLink = nil
        accountModel.reset()
        accountModel.email = preservedEmail
        navigationPath = NavigationPath()
        navigationPath.append(accountRecoveryRoute(for: link))
    }

    /// A public verify-email link is a signed-out handoff. Keep the successful
    /// confirmation visible on the login screen, and retain the address when it is
    /// already known from the signup/unverified-login flow. An authenticated reader
    /// stays in the existing shell path instead.
    private func finishAuthLink() {
        let shouldReturnToSignIn: Bool
        if case .some(.verifyEmail(token: _)) = pendingAuthLink, !authService.isAuthenticated {
            shouldReturnToSignIn = accountModel.emailConfirmationSucceeded
        } else {
            shouldReturnToSignIn = false
        }

        guard shouldReturnToSignIn else {
            accountModel.finishAuthLinkHandoff()
            pendingAuthLink = nil
            guard !authService.isAuthenticated else { return }
            navigationPath = NavigationPath()
            navigationPath.append(authLinkBackRoute())
            return
        }

        let preservedEmail = accountModel.email
        accountModel.reset()
        accountModel.email = preservedEmail
        accountModel.stageRetainedNotice(BookclubCopy(language: settings.language).verificationSignInSuccess)
        pendingAuthLink = nil
        navigationPath = NavigationPath()
        navigationPath.append(authLinkBackRoute())
    }

    private func resetToLanding() {
        navigationPath = NavigationPath()
        accountModel.reset()
    }

    private func handleAppLink(_ url: URL) {
        guard let link = AppDeepLink(
            url: url,
            allowedHTTPSBaseURL: configuration.appLinkBaseURL
        ) else { return }

        switch link {
        case let .verifyEmail(token):
            if pendingAuthLink != .verifyEmail(token: token) {
                accountModel.replaceEmailVerification(token: token)
                pendingAuthLink = .verifyEmail(token: token)
            }
        case let .passwordReset(token):
            accountModel.replacePasswordReset(token: token)
            pendingAuthLink = .passwordReset(token: token)
        case let .clubInvitation(token):
            appLinkCoordinator.stageInvitation(token: token)
            pendingAuthLink = nil
        }
    }
}

private struct SessionRestoreRecoveryView: View {
    @Environment(AppSettings.self) private var settings
    let onRetry: () -> Void

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
            BookclubAuthHeader(
                title: copy.restoreSessionFailedTitle,
                subtitle: copy.restoreSessionFailedMessage
            )
            Button(copy.retryAction, action: onRetry)
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
        }
    }
}

private struct VerificationRecoveryView: View {
    @Bindable var model: AccountViewModel
    let onReturnToSignIn: () -> Void

    @Environment(AppSettings.self) private var settings
    @FocusState private var isFocused: Bool

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
            BookclubAuthHeader(
                title: copy.verificationRecoveryTitle,
                subtitle: copy.verificationRecoverySubtitle
            )
            BookclubField(
                label: copy.emailLabel,
                placeholder: copy.emailPlaceholder,
                text: $model.email,
                inputAccessibilityIdentifier: "auth.verification-recovery.email",
                isFocused: isFocused,
                errorMessage: model.invalidField == .email ? model.validationMessage : nil,
                keyboardType: .emailAddress,
                textContentType: .username,
                submitLabel: .go,
                onSubmit: resend
            )
            .focused($isFocused)
            .onChange(of: model.email) { model.fieldDidChange(.email) }

            if model.invalidField == nil, let message = model.validationMessage {
                BookclubNotice(text: message, isError: true)
                    .accessibilityIdentifier("auth.verification-recovery.message")
            }
            if let message = model.infoMessage {
                BookclubNotice(text: message, isError: false)
                    .accessibilityIdentifier("auth.verification-recovery.message")
            }

            Button(copy.resendVerificationAction, action: resend)
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .solid,
                        size: .lg,
                        isLoading: model.isResendingEmail
                    )
                )
                .disabled(model.isResendingEmail || model.resendCooldownSeconds > 0)
                .accessibilityIdentifier("auth.verification-recovery.submit")

            Button(copy.returnToSignIn, action: onReturnToSignIn)
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .accessibilityIdentifier("auth.verification-recovery.return-to-sign-in")
        }
        .accessibilityIdentifier("auth.verification-recovery")
        .navigationBarTitleDisplayMode(.inline)
        .onDisappear { model.screenDidDisappear() }
    }

    private func resend() {
        isFocused = false
        Task { await model.resendEmailVerification(language: settings.language) }
    }
}

private struct AuthLinkView: View {
    let link: AuthDeepLink
    @Bindable var model: AccountViewModel
    let onDone: () -> Void
    let onRecover: (AuthDeepLink) -> Void

    @Environment(AppSettings.self) private var settings
    @FocusState private var focusedField: AccountField?

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        switch link {
        case let .verifyEmail(token):
            verificationView(token: token)
        case let .passwordReset(token):
            passwordResetView(token: token)
        }
    }

    @ViewBuilder
    private func verificationView(token: String) -> some View {
        let resultState = model.emailConfirmationResultState
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
            BookclubAuthHeader(
                title: verificationTitle(for: resultState),
                subtitle: verificationSubtitle(for: resultState)
            )

            if model.isConfirmingEmail {
                ProgressView().tint(BookclubColor.primary)
                    .frame(maxWidth: .infinity)
            } else if !authLinkNeedsRecovery(resultState),
                      !authLinkRetryIsAvailable(resultState),
                      let message = model.emailConfirmationMessage {
                BookclubNotice(text: message, isError: !model.emailConfirmationSucceeded)
            }

            if authLinkRetryIsAvailable(resultState), !model.isConfirmingEmail {
                Button(copy.retryAction) {
                    Task {
                        await model.retryEmailVerification(
                            token: token,
                            language: settings.language
                        )
                    }
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .accessibilityIdentifier("auth.verify-link.retry")
            }

            if authLinkNeedsRecovery(resultState), !model.isConfirmingEmail {
                Button(copy.requestNewVerificationLink) {
                    onRecover(.verifyEmail(token: token))
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .accessibilityIdentifier("auth.verify-link.recovery")
            }

            Button(model.emailConfirmationSucceeded ? copy.returnToSignIn : copy.backAction) {
                onDone()
            }
            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
            .accessibilityIdentifier("auth.verify-link.return-to-sign-in")
        }
        .accessibilityIdentifier("auth.verify-link")
        .navigationBarTitleDisplayMode(.inline)
        .task(id: token) {
            let operationID = model.beginEmailVerification(token: token)
            await model.confirmEmailVerification(
                token: token,
                language: settings.language,
                operationID: operationID
            )
        }
    }

    @ViewBuilder
    private func passwordResetView(token: String) -> some View {
        let resultState = model.resetPasswordResultState
        let isTerminal = resultState == .terminalExpiredOrUsed || resultState == .terminalMalformed
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
            BookclubAuthHeader(
                title: resetTitle(for: resultState),
                subtitle: resetSubtitle(for: resultState)
            )

            if resultState != .succeeded && !isTerminal {
                BookclubField(
                    label: copy.passwordLabel,
                    placeholder: copy.passwordMinimumPlaceholder,
                    text: $model.password,
                    inputAccessibilityIdentifier: "auth.reset-link.password",
                    isFocused: focusedField == .password,
                    errorMessage: model.invalidField == .password ? model.validationMessage : nil,
                    isSecure: true,
                    isRevealed: $model.isPasswordRevealed,
                    showsVisibilityToggle: true,
                    textContentType: .newPassword,
                    submitLabel: .next,
                    revealLabel: copy.showPassword,
                    hideLabel: copy.hidePassword,
                    onSubmit: { focusedField = .confirmPassword }
                )
                .focused($focusedField, equals: .password)

                BookclubField(
                    label: copy.confirmPasswordLabel,
                    placeholder: copy.confirmPasswordPlaceholder,
                    text: $model.confirmPassword,
                    inputAccessibilityIdentifier: "auth.reset-link.confirm-password",
                    isFocused: focusedField == .confirmPassword,
                    errorMessage: model.invalidField == .confirmPassword ? model.validationMessage : nil,
                    isSecure: true,
                    isRevealed: $model.isPasswordRevealed,
                    showsVisibilityToggle: true,
                    textContentType: .newPassword,
                    submitLabel: .go,
                    revealLabel: copy.showPassword,
                    hideLabel: copy.hidePassword,
                    onSubmit: submitPassword
                )
                .focused($focusedField, equals: .confirmPassword)
            }

            if resultState != .succeeded,
               !authLinkNeedsRecovery(resultState),
               !authLinkRetryIsAvailable(resultState),
               model.invalidField == nil,
                let message = model.validationMessage {
                BookclubNotice(text: message, isError: true)
                    .accessibilityIdentifier("auth.reset-link.message")
            }

            Button {
                if model.resetPasswordSucceeded {
                    onDone()
                } else {
                    submitPassword()
                }
            } label: {
                Text(resetAction(for: resultState))
            }
            .buttonStyle(
                BookclubButtonStyle(
                    variant: .solid,
                    size: .lg,
                    isLoading: model.isResettingPassword
                )
            )
            .disabled(model.isResettingPassword || isTerminal || resultState == .failed)
            .accessibilityIdentifier("auth.reset-link.submit")

            if isTerminal, !model.isResettingPassword {
                Button(copy.requestNewResetLink) {
                    onRecover(.passwordReset(token: token))
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .accessibilityIdentifier("auth.reset-link.recovery")
            }
        }
        .accessibilityIdentifier("auth.reset-link")
        .navigationBarTitleDisplayMode(.inline)
        .task(id: token) {
            model.beginPasswordReset(token: token)
        }
    }

    private func submitPassword() {
        focusedField = nil
        guard case let .passwordReset(token) = link else { return }
        guard let operationID = model.passwordResetRequestID(for: token) else { return }
        Task {
            await model.resetPassword(
                token: token,
                language: settings.language,
                operationID: operationID
            )
        }
    }

    private func verificationTitle(for state: AuthLinkResultState) -> String {
        switch state {
        case .succeeded: return copy.verificationConfirmedTitle
        case .terminalExpiredOrUsed: return copy.verificationLinkExpiredTitle
        case .terminalMalformed: return copy.verificationLinkMalformedTitle
        case .retryableConnectivity: return copy.verificationLinkConnectivityTitle
        case .failed: return copy.authLinkFailureTitle
        default: return copy.verificationTitle
        }
    }

    private func verificationSubtitle(for state: AuthLinkResultState) -> String {
        switch state {
        case .succeeded: return copy.verificationConfirmedBody
        case .terminalExpiredOrUsed: return copy.verificationLinkExpired
        case .terminalMalformed: return copy.verificationLinkMalformed
        case .retryableConnectivity: return copy.authLinkConnectivityFailure
        case .failed: return copy.authLinkFailure
        default: return copy.verificationSubtitle
        }
    }

    private func resetTitle(for state: AuthLinkResultState) -> String {
        switch state {
        case .succeeded: return copy.resetPasswordConfirmedTitle
        case .terminalExpiredOrUsed: return copy.resetPasswordLinkExpiredTitle
        case .terminalMalformed: return copy.resetPasswordLinkMalformedTitle
        case .retryableConnectivity: return copy.resetPasswordLinkConnectivityTitle
        case .failed: return copy.authLinkFailureTitle
        default: return copy.resetPasswordTitle
        }
    }

    private func resetSubtitle(for state: AuthLinkResultState) -> String {
        switch state {
        case .succeeded: return copy.resetPasswordSuccess
        case .terminalExpiredOrUsed:
            return copy.resetPasswordLinkExpired
        case .terminalMalformed:
            return copy.resetPasswordLinkMalformed
        case .retryableConnectivity:
            return copy.authLinkConnectivityFailure
        case .failed:
            return copy.authLinkFailure
        default: return copy.resetPasswordSubtitle
        }
    }

    private func resetAction(for state: AuthLinkResultState) -> String {
        switch state {
        case .succeeded: return copy.returnToSignIn
        case .retryableConnectivity: return copy.retryAction
        default: return copy.saveChanges
        }
    }
}

struct BookclubLaunchView: View {
    @Environment(AppSettings.self) private var settings
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var isVisible = false

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        ZStack(alignment: .bottomLeading) {
            BookclubColor.surface
                .ignoresSafeArea()

            BookclubHeroArtwork(heightFraction: 0.68)
                .opacity(isVisible ? 1 : 0)

            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.launchTitle)
                        .bookclubText(.displayLg)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(copy.launchSubtitle)
                        .bookclubText(.bodyLg)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                ProgressView()
                    .tint(BookclubColor.primary)
                    .accessibilityLabel(copy.launchSubtitle)
            }
            .padding(.horizontal, BookclubSpace.containerMargin)
            .padding(.bottom, BookclubSpace.s6)
            .opacity(isVisible ? 1 : 0)
            .offset(y: isVisible ? 0 : BookclubSpace.s1)
        }
        .onAppear {
            withAnimation(reduceMotion ? nil : BookclubMotion.expressive) {
                isVisible = true
            }
        }
    }
}
