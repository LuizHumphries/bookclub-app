import Foundation
import ImageIO
import Observation
import SwiftUI
import UIKit
import UniformTypeIdentifiers

enum AppLanguage: String, CaseIterable, Identifiable, Sendable {
    case englishUS = "en-US"
    case portugueseBR = "pt-BR"

    var id: String { rawValue }

    var locale: Locale {
        Locale(identifier: rawValue)
    }

    var displayName: String {
        switch self {
        case .englishUS: return "English"
        case .portugueseBR: return "Português"
        }
    }

    /// The default only. The reader can override it in Account.
    static func forRegion(_ regionCode: String?) -> AppLanguage {
        switch regionCode?.uppercased() {
        case "BR":
            return .portugueseBR
        default:
            return .englishUS
        }
    }
}

/// How the page history is ordered. Raw values are the API `order` query values.
/// The app only ever asks for insertion order (`recorded`).
enum ProgressHistorySort: String, CaseIterable, Sendable {
    case recorded
    case read
}

/// Resolves the region the reader is in.
///
/// The authoritative source is the API, which can read the region off the request IP
/// without the client ever talking to a geolocation vendor or asking for location
/// permission. That endpoint does not exist yet, so `DeviceRegionProvider` stands in.
/// When it lands, add a provider that calls it and pass it to `AppSettings`.
protocol RegionProviding: Sendable {
    func currentRegionCode() async -> String?
}

struct DeviceRegionProvider: RegionProviding {
    func currentRegionCode() async -> String? {
        Locale.current.region?.identifier
    }
}

enum AppTheme: String, CaseIterable, Identifiable, Sendable {
    case light
    case dark

    var id: String { rawValue }

    var colorScheme: ColorScheme {
        switch self {
        case .light: return .light
        case .dark: return .dark
        }
    }
}

/// The six Nookling home-screen icons the reader can pick between.
///
/// A1 is the primary icon in the asset catalog, so it has no alternate name — that is
/// how UIKit spells "go back to the default".
enum AppIcon: String, CaseIterable, Identifiable, Sendable {
    case nooklingA1 = "nookling-a1"
    case nooklingA2 = "nookling-a2"
    case nooklingA3 = "nookling-a3"
    case nooklingA4 = "nookling-a4"
    case nooklingA5 = "nookling-a5"
    case nooklingA6 = "nookling-a6"

    var id: String { rawValue }

    var alternateName: String? {
        switch self {
        case .nooklingA1: return nil
        case .nooklingA2: return "AppIconA2"
        case .nooklingA3: return "AppIconA3"
        case .nooklingA4: return "AppIconA4"
        case .nooklingA5: return "AppIconA5"
        case .nooklingA6: return "AppIconA6"
        }
    }

    /// The square artwork used to preview the choice inside the app.
    var previewAsset: String {
        switch self {
        case .nooklingA1: return "AppIconPreviewA1"
        case .nooklingA2: return "AppIconPreviewA2"
        case .nooklingA3: return "AppIconPreviewA3"
        case .nooklingA4: return "AppIconPreviewA4"
        case .nooklingA5: return "AppIconPreviewA5"
        case .nooklingA6: return "AppIconPreviewA6"
        }
    }

    static func forAlternateName(_ name: String?) -> AppIcon {
        allCases.first { $0.alternateName == name } ?? .nooklingA1
    }
}

enum ProfileImageError: Error {
    case unreadable
    case tooLarge
}

extension String {
    /// Account images are either compact data references written by this app or a URL
    /// returned by a future image host. Keeping the decoding here lets every surface use
    /// the same server value without copying transport details into views.
    var bookclubImage: UIImage? {
        guard hasPrefix("data:image/"),
              let separator = firstIndex(of: ",") else { return nil }
        let encoded = String(self[index(after: separator)...])
        guard let data = Data(base64Encoded: encoded) else { return nil }
        return UIImage(data: data)
    }

    var bookclubImageURL: URL? {
        guard !hasPrefix("data:") else { return nil }
        // Compact Club references are authenticated API resources. They are hydrated
        // by ClubService; treating them as public URLs would omit the bearer boundary.
        if hasPrefix("/v1/clubs/") && contains("/image") { return nil }
        if hasPrefix("http://") {
            return URL(string: "https://" + dropFirst("http://".count))
        }
        return URL(string: self)
    }
}

extension UIImage {
    /// Centre-cropped to a square and scaled down, preserving orientation.
    func squareThumbnail(side: CGFloat) -> UIImage {
        let source = min(size.width, size.height)
        let target = min(side, source)
        let format = UIGraphicsImageRendererFormat.default()
        format.scale = 1
        format.opaque = true

        return UIGraphicsImageRenderer(size: CGSize(width: target, height: target), format: format)
            .image { _ in
                let scale = target / source
                let width = size.width * scale
                let height = size.height * scale
                draw(in: CGRect(
                    x: (target - width) / 2,
                    y: (target - height) / 2,
                    width: width,
                    height: height
                ))
            }
    }
}

/// The reader's profile picture cache. The account owns the image reference now; this
/// file keeps a local thumbnail so the Account tab never waits on the network.
struct ProfileImageStore: Sendable {
    private let fileURL: URL

    init(directory: URL? = nil) {
        let base = directory ?? FileManager.default
            .urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
        try? FileManager.default.createDirectory(at: base, withIntermediateDirectories: true)
        fileURL = base.appendingPathComponent("profile-image.jpg")
    }

    func load() -> Data? {
        try? Data(contentsOf: fileURL)
    }

    func save(_ data: Data) throws {
        try data.write(to: fileURL, options: [.atomic, .completeFileProtection])
    }

    func clear() {
        try? FileManager.default.removeItem(at: fileURL)
    }
}

@MainActor
@Observable
final class AppSettings {
    private enum Key {
        static let language = "settings.language"
        static let theme = "settings.theme"
        /// Device-local, versioned guard for the one-time native notification prompt.
        /// This is deliberately not account state: the OS permission belongs to the app
        /// installation, even when the reader signs out or changes accounts.
        static let notificationPermissionPromptV1Attempted =
            "settings.notificationPermissionPrompt.v1.attempted"
    }

    /// Region decides until the reader picks a language in Account; after that the
    /// choice sticks, and `refreshLanguage()` stops overriding it.
    private(set) var language: AppLanguage

    var theme: AppTheme {
        didSet {
            guard theme != oldValue else { return }
            defaults.set(theme.rawValue, forKey: Key.theme)
        }
    }

    private(set) var icon: AppIcon
    private(set) var profileImage: UIImage?
    private(set) var notificationPermissionPromptV1Attempted: Bool

    @ObservationIgnored private let regionProvider: RegionProviding
    @ObservationIgnored private let defaults: UserDefaults
    @ObservationIgnored private let profileImages: ProfileImageStore
    @ObservationIgnored private var hasChosenLanguage: Bool

    init(
        regionProvider: RegionProviding = DeviceRegionProvider(),
        defaults: UserDefaults = .standard,
        profileImages: ProfileImageStore = ProfileImageStore()
    ) {
        self.regionProvider = regionProvider
        self.defaults = defaults
        self.profileImages = profileImages

        let stored = defaults.string(forKey: Key.language).flatMap(AppLanguage.init(rawValue:))
        hasChosenLanguage = stored != nil
        language = stored ?? .forRegion(Locale.current.region?.identifier)
        theme = defaults.string(forKey: Key.theme).flatMap(AppTheme.init(rawValue:)) ?? .light
        icon = .forAlternateName(UIApplication.shared.alternateIconName)
        profileImage = profileImages.load().flatMap(UIImage.init(data:))
        notificationPermissionPromptV1Attempted = defaults.bool(
            forKey: Key.notificationPermissionPromptV1Attempted
        )
    }

    /// Claims the first-launch permission attempt exactly once. UserDefaults is the
    /// correct boundary for this ordinary, non-sensitive device preference; callers must
    /// invoke this before presenting the native permission request.
    @discardableResult
    func claimNotificationPermissionPromptV1() -> Bool {
        guard !notificationPermissionPromptV1Attempted else { return false }
        notificationPermissionPromptV1Attempted = true
        defaults.set(true, forKey: Key.notificationPermissionPromptV1Attempted)
        return true
    }

    func setLanguage(_ language: AppLanguage) {
        guard language != self.language else { return }
        hasChosenLanguage = true
        defaults.set(language.rawValue, forKey: Key.language)
        self.language = language
    }

    /// Resolves the region-derived language, unless the reader has already chosen one.
    func refreshLanguage() async {
        guard !hasChosenLanguage else { return }
        language = .forRegion(await regionProvider.currentRegionCode())
    }

    func setIcon(_ icon: AppIcon) async {
        guard icon != self.icon, UIApplication.shared.supportsAlternateIcons else { return }
        do {
            try await UIApplication.shared.setAlternateIconName(icon.alternateName)
            self.icon = icon
        } catch {
            self.icon = .forAlternateName(UIApplication.shared.alternateIconName)
        }
    }

    /// Stores a square thumbnail rather than the original: the avatar is never shown
    /// larger than 88pt, and a full-resolution photo would be megabytes on disk.
    func setProfileImage(_ data: Data) throws {
        guard let square = UIImage(data: data)?.squareThumbnail(side: 512),
              let jpeg = square.jpegData(compressionQuality: 0.85) else {
            throw ProfileImageError.unreadable
        }
        try profileImages.save(jpeg)
        profileImage = square
    }

    /// Encodes the selected Club image without transforming its bytes, format, or
    /// dimensions. The API owns the same three-megabyte limit, so reject an oversized
    /// selection before constructing a request body that cannot succeed.
    func imageReference(_ data: Data) throws -> String {
        guard data.count <= 3_000_000,
              let source = CGImageSourceCreateWithData(data as CFData, nil),
              let typeIdentifier = CGImageSourceGetType(source),
              let mimeType = UTType(typeIdentifier as String)?.preferredMIMEType,
              Self.clubImageMIMETypes.contains(mimeType) else {
            throw data.count > 3_000_000 ? ProfileImageError.tooLarge : ProfileImageError.unreadable
        }

        return "data:\(mimeType);base64,\(data.base64EncodedString())"
    }

    private static let clubImageMIMETypes: Set<String> = [
        "image/jpeg", "image/png", "image/gif", "image/webp", "image/heic", "image/heif"
    ]

    /// Account images retain the historical compact thumbnail contract. Club image
    /// selection uses `imageReference(_:)` above and never passes through this path.
    func profileImageReference(_ data: Data) throws -> String {
        guard let image = UIImage(data: data) else { throw ProfileImageError.unreadable }
        for side in [64.0, 48.0, 32.0] {
            let square = image.squareThumbnail(side: side)
            for quality in [0.55, 0.35, 0.2] {
                guard let jpeg = square.jpegData(compressionQuality: quality) else { continue }
                let reference = "data:image/jpeg;base64,\(jpeg.base64EncodedString())"
                if reference.utf8.count <= 1_900 {
                    return reference
                }
            }
        }

        throw ProfileImageError.tooLarge
    }

    func clearProfileImage() {
        profileImages.clear()
        profileImage = nil
    }
}

/// Every user-facing string in the app.
///
/// Rules, from `design-system/foundations.md` and the copy pass:
/// - Sentence case. Second person. Buttons name the action in 1–3 words.
/// - Errors say what to do next, never just what failed.
/// - A field's label is persistent; the placeholder is an example, never a repeat
///   of the label.
/// - The reader's own collection is a **library** (`biblioteca`), never a "shelf".
struct BookclubCopy {
    let language: AppLanguage

    // MARK: Landing

    var landingTitle: String { localized("Read together.", "Leia junto.") }
    var landingSubtitle: String {
        localized(
            "Track your reading, note what matters, and follow a book with your club.",
            "Acompanhe suas leituras, anote o que importa e siga um livro junto com seu clube."
        )
    }
    var createAccountAction: String { localized("Create account", "Criar conta") }
    var signInAction: String { localized("Log in", "Entrar") }
    var privacyPolicy: String { localized("Privacy policy", "Política de privacidade") }
    var termsAndCommunityStandards: String {
        localized("Terms and Community Standards", "Termos e padrões da comunidade")
    }
    var support: String { localized("Contact support", "Falar com o suporte") }
    var legalLinkUnavailable: String {
        localized("This link is not available yet.", "Este link ainda não está disponível.")
    }
    var legalLinkOpenFailed: String {
        localized("We couldn't open that link. Try again later.", "Não foi possível abrir o link. Tente novamente.")
    }
    var supportUnavailable: String {
        localized("Support contact is not available yet.", "O contato do suporte ainda não está disponível.")
    }

    // MARK: Sign in

    var signInTitle: String {
        localized("Pick up where you left off.", "Continue de onde você parou.")
    }
    var signInSubtitle: String {
        localized(
            "Use the email you signed up with.",
            "Entre com o e-mail que você usou para criar a conta."
        )
    }
    var signInForgotPassword: String { localized("Forgot my password", "Esqueci a senha") }
    var newToBookclub: String { localized("New here?", "Novo por aqui?") }
    var createAccountLink: String { localized("Create account", "Criar conta") }
    var backToWelcome: String { localized("Back", "Voltar") }

    // MARK: Create account

    var createTitle: String { localized("Create account", "Criar conta") }
    var createSubtitle: String {
        localized(
            "Takes a minute. Then pick your first book.",
            "Leva um minuto. Depois é só escolher o primeiro livro."
        )
    }
    var createTerms: String {
        localized(
            "Review our Terms and Community Standards before creating an account.",
            "Consulte nossos Termos e padrões da comunidade antes de criar sua conta."
        )
    }
    var alreadyHaveAccount: String { localized("Already have an account?", "Já tem conta?") }
    var signInInstead: String { localized("Log in", "Entrar") }

    // MARK: Fields

    var nameLabel: String { localized("Name", "Nome") }
    var namePlaceholder: String { localized("Your first name", "Seu primeiro nome") }
    var emailLabel: String { localized("Email", "E-mail") }
    var emailPlaceholder: String { localized("you@example.com", "voce@exemplo.com") }
    var passwordLabel: String { localized("Password", "Senha") }
    var passwordMinimumPlaceholder: String {
        localized("At least 8 characters", "Pelo menos 8 caracteres")
    }
    var confirmPasswordLabel: String { localized("Confirm password", "Confirmar senha") }
    var confirmPasswordPlaceholder: String { localized("Repeat the password", "Repita a senha") }
    var showPassword: String { localized("Show password", "Mostrar senha") }
    var hidePassword: String { localized("Hide password", "Ocultar senha") }

    // MARK: Password reset

    var resetTitle: String { localized("Reset password", "Redefinir senha") }
    var resetSubtitle: String {
        localized(
            "Give us your email and we'll send a secure link to set a new password.",
            "Informe seu e-mail e enviamos um link seguro para criar uma nova senha."
        )
    }
    var sendResetLink: String { localized("Send link", "Enviar link") }
    var resetSecurityNote: String {
        localized(
            "For your safety we never say whether an account exists for an email.",
            "Por segurança, nunca informamos se existe conta para um e-mail."
        )
    }
    var resetPasswordTitle: String { localized("Choose a new password", "Escolha uma nova senha") }
    var resetPasswordSubtitle: String {
        localized(
            "Set a new password for your Bookclub account.",
            "Defina uma nova senha para sua conta do Bookclub."
        )
    }
    var resetPasswordSuccess: String {
        localized(
            "Your password was changed. Log in with the new one.",
            "Sua senha mudou. Entre com a nova senha."
        )
    }
    var resetPasswordConfirmedTitle: String {
        localized("Password updated", "Senha atualizada")
    }
    var resetPasswordLinkExpiredTitle: String {
        localized("Password reset link expired", "O link de redefinição expirou")
    }
    var resetPasswordLinkMalformedTitle: String {
        localized("Invalid password reset link", "Link de redefinição inválido")
    }
    var resetPasswordLinkConnectivityTitle: String {
        localized(
            "We couldn't reset your password",
            "Não foi possível redefinir sua senha"
        )
    }
    var resetPasswordLinkExpired: String {
        localized(
            "This password reset link has expired or was already used. Request a new one.",
            "Este link de redefinição expirou ou já foi usado. Peça um novo."
        )
    }
    var resetPasswordLinkMalformed: String {
        localized(
            "This password reset link is invalid. Request a new one.",
            "Este link de redefinição é inválido. Peça um novo."
        )
    }
    var requestNewResetLink: String {
        localized("Request a new reset link", "Pedir um novo link")
    }

    // MARK: Email verification

    var signupPasswordSetupTitle: String { localized("Check your email", "Confira seu e-mail") }
    func signupPasswordSetupMessage(_ email: String) -> String {
        localized(
            "We sent instructions to \(email). Open the message to finish setting up your account.",
            "Enviamos instruções para \(email). Abra a mensagem para concluir seu cadastro."
        )
    }
    var resendVerificationAction: String { localized("Resend email", "Reenviar e-mail") }
    var resendVerificationPending: String { localized("Sending…", "Enviando…") }
    var resendVerificationAccepted: String {
        localized(
            "Request sent. Check your inbox and spam folder.",
            "Solicitação enviada. Confira sua caixa de entrada e a pasta de spam."
        )
    }
    func resendVerificationCooldown(_ seconds: Int) -> String {
        localized("Try again in \(seconds)s", "Tente novamente em \(seconds)s")
    }
    var resendVerificationFailed: String {
        localized("We couldn't resend the verification email. Try again later.", "Não foi possível reenviar o e-mail de confirmação. Tente novamente mais tarde.")
    }

    var verificationTitle: String { localized("Check your email", "Confira seu e-mail") }
    var verificationSubtitle: String {
        localized("We sent a confirmation link to:", "Enviamos um link de confirmação para:")
    }
    var verificationNote: String {
        localized(
            "Open the link to confirm your address. Nothing arrived? Check your spam folder.",
            "Abra o link para confirmar seu endereço. Não chegou? Veja no spam."
        )
    }
    var returnToSignIn: String { localized("Back to log in", "Voltar ao login") }
    var verificationConfirmedTitle: String {
        localized("Email verified", "E-mail confirmado")
    }
    var verificationConfirmedBody: String {
        localized(
            "Your address is confirmed. You can go back to Bookclub.",
            "Seu endereço foi confirmado. Você já pode voltar ao Bookclub."
        )
    }
    var verificationLinkExpiredTitle: String {
        localized("Verification link unavailable", "Link de confirmação indisponível")
    }
    var verificationLinkMalformedTitle: String {
        localized("Invalid verification link", "Link de confirmação inválido")
    }
    var verificationLinkConnectivityTitle: String {
        localized(
            "We couldn't confirm your email",
            "Não foi possível confirmar seu e-mail"
        )
    }
    var verificationLinkExpired: String {
        localized(
            "This link has expired or was already used. Enter your email to request a new one.",
            "Este link expirou ou já foi usado. Informe seu e-mail para pedir um novo."
        )
    }
    var verificationLinkMalformed: String {
        localized(
            "This verification link is invalid. Enter your email to request a new one.",
            "Este link de confirmação é inválido. Informe seu e-mail para pedir um novo."
        )
    }
    var requestNewVerificationLink: String {
        localized("Request a new verification link", "Pedir um novo link de confirmação")
    }
    var authLinkConnectivityFailure: String {
        localized(
            "We couldn't reach Bookclub. Check your connection and try again.",
            "Não foi possível conectar ao Bookclub. Confira sua conexão e tente novamente."
        )
    }
    var authLinkFailureTitle: String {
        localized(
            "We couldn't process this link",
            "Não foi possível processar este link"
        )
    }
    var authLinkFailure: String {
        localized(
            "We couldn't process this link. Try again later.",
            "Não foi possível processar este link. Tente novamente mais tarde."
        )
    }
    var verificationRecoveryTitle: String {
        localized("Request a new verification link", "Pedir um novo link de confirmação")
    }
    var verificationRecoverySubtitle: String {
        localized(
            "Enter your email and we'll send a new confirmation link.",
            "Informe seu e-mail e enviaremos um novo link de confirmação."
        )
    }
    var emailNotVerifiedTitle: String {
        localized("Verify your email", "Verifique seu e-mail")
    }
    var emailNotVerifiedBody: String {
        localized(
            "You need to verify your email to access Bookclub. Check the message sent during sign-up or request a new link.",
            "Você precisa verificar seu e-mail para acessar. Confira a mensagem enviada no cadastro ou solicite um novo link."
        )
    }
    var verificationSignInSuccess: String {
        localized(
            "Your email is verified. You can log in now.",
            "Seu e-mail foi confirmado. Agora você pode entrar."
        )
    }
    var restoreSessionFailedTitle: String { localized("Your library is taking a moment", "Sua biblioteca está demorando um pouco") }
    var restoreSessionFailedMessage: String {
        localized(
            "We couldn't restore your saved session. Your account is safe; try again when you're ready.",
            "Não foi possível restaurar sua sessão salva. Sua conta está segura; tente novamente quando quiser."
        )
    }
    var mutationReconciliationTitle: String {
        localized("Check your latest changes", "Confira as alterações mais recentes")
    }
    var mutationReconciliationMessage: String {
        localized(
            "A previous change may already be saved. Refresh to check, then try again if needed.",
            "Uma alteração anterior pode já ter sido salva. Atualize para conferir e tente novamente, se necessário."
        )
    }
    var mutationReconciliationAction: String { localized("Refresh", "Atualizar") }
    var mutationReconciliationCancel: String { localized("Cancel", "Cancelar") }
    var retryAction: String { localized("Try again", "Tentar novamente") }

    // MARK: Home

    /// The greeting sits on its own line above the name, so it carries no punctuation
    /// and no name — the name is the headline underneath it.
    func homeGreeting(at hour: Int) -> String {
        switch hour {
        case 5..<12:
            return localized("Good morning", "Bom dia")
        case 12..<18:
            return localized("Good afternoon", "Boa tarde")
        default:
            return localized("Good evening", "Boa noite")
        }
    }

    func homeGreetingResume(_ title: String) -> String {
        localized("Back to \(title)?", "Voltar para \(title)?")
    }

    var homeReadingSection: String { localized("Reading now", "Lendo agora") }
    var homeClubSection: String { localized("Your club", "Seu clube") }
    var homeStatsSection: String { localized("Your reading", "Sua leitura") }
    var homeStatsReading: String { localized("On the go", "Em andamento") }
    var homeStatsWantToRead: String { localized("Want to read", "Quero ler") }
    var homeStatsFinished: String { localized("Finished", "Concluídos") }
    var homeStatsPages: String { localized("Pages read", "Páginas lidas") }
    func homeStatsOpensLibrary(_ label: String) -> String {
        localized("Opens your library filtered to \(label)", "Abre sua biblioteca filtrada por \(label)")
    }

    /// One word, because a toast is read on the way past it.
    var savedToast: String { localized("Saved", "Salvo") }

    func homePageOf(_ page: Int, _ total: Int) -> String {
        localized("Page \(page) of \(total)", "Página \(page) de \(total)")
    }

    /// The compact page marker sits beside a Home section title. Its visual form is
    /// language-neutral, while the spoken value below carries the localized relation.
    func homeCarouselPage(_ page: Int, _ total: Int) -> String {
        localized("\(page)/\(total)", "\(page)/\(total)")
    }

    func homeCarouselPageAccessibility(_ page: Int, _ total: Int) -> String {
        localized("Item \(page) of \(total)", "Item \(page) de \(total)")
    }

    var homeNoReadingTitle: String {
        localized("Nothing on the go", "Nada em andamento")
    }
    var homeNoReadingBody: String {
        localized(
            "Add the book you're reading and Bookclub keeps the page you stopped on.",
            "Adicione o livro que você está lendo e o Bookclub guarda a página em que você parou."
        )
    }
    var addFirstBook: String { localized("Add a book", "Adicionar livro") }

    // MARK: Badges

    var badgesTitle: String { localized("Badges", "Medalhas") }
    var badgesSubtitle: String {
        localized(
            "A record of the reading milestones you earn from here on.",
            "Um registro dos marcos de leitura que você conquistar daqui para frente."
        )
    }
    var badgesLoading: String { localized("Loading your badges", "Carregando suas medalhas") }
    var badgesFailedTitle: String { localized("Badges are unavailable", "As medalhas estão indisponíveis") }
    var badgesFailedBody: String {
        localized(
            "We couldn't load your badge collection. Check your connection and try again.",
            "Não foi possível carregar suas medalhas. Confira sua conexão e tente de novo."
        )
    }
    var badgesEmptyTitle: String { localized("No badges yet", "Nenhuma medalha ainda") }
    var badgesEmptyBody: String {
        localized(
            "Your first badge is one book away. Keep reading.",
            "Falta um livro para sua primeira medalha. Siga lendo."
        )
    }
    var badgeRow: String { localized("Badges", "Medalhas") }
    var badgeRowNote: String { localized("See your reading milestones", "Veja seus marcos de leitura") }
    var badgeViewAll: String { localized("View all", "Ver tudo") }
    var badgeFeaturedInvitation: String {
        localized("Tap to revisit this milestone.", "Toque para rever este marco.")
    }
    var badgeExploreInvitation: String {
        localized("Explore all badges and find your next milestone.", "Explore todas as medalhas e encontre seu próximo marco.")
    }
    var badgeEarned: String { localized("Earned", "Conquistada") }
    var badgeInProgress: String { localized("In progress", "Em andamento") }
    var badgeLocked: String { localized("Not earned yet", "A conquistar") }
    var badgeDetailHint: String { localized("Double tap Close to dismiss this detail.", "Toque duas vezes em Fechar para fechar os detalhes.") }
    var badgeClose: String { localized("Close", "Fechar") }
    var badgeSpin: String { localized("Spin medal", "Girar medalha") }
    var badgeUnknownCriterion: String { localized("No details about this badge yet.", "Ainda não há detalhes sobre esta medalha.") }
    var badgeAwardTitle: String { localized("Badge earned", "Medalha conquistada") }
    var badgeAwardBody: String { localized("You reached a new reading milestone.", "Você alcançou um novo marco de leitura.") }
    var badgeAwardViewAll: String { localized("View all badges", "Ver todas as medalhas") }
    var badgeAwardDone: String { localized("Done", "Concluído") }
    var badgeAwardPrevious: String { localized("Previous badge", "Medalha anterior") }
    var badgeAwardNext: String { localized("Next badge", "Próxima medalha") }

    func badgeAwardPage(_ page: Int, _ total: Int) -> String {
        localized("Badge \(page) of \(total)", "Medalha \(page) de \(total)")
    }

    func badgeCollectionHeader(_ earned: Int, _ total: Int) -> String {
        guard earned > 0 else {
            return localized(
                "\(total) badges to discover",
                "\(total) medalhas para descobrir"
            )
        }
        let remaining = max(total - earned, 0)
        if remaining == 0 {
            return localized("All \(total) badges earned", "Todas as \(total) medalhas conquistadas")
        }
        return localized(
            "\(earned) earned · \(remaining) to discover",
            "\(earned) conquistadas · \(remaining) para descobrir"
        )
    }

    func badgeEarnedSummary(_ earned: Int, _ total: Int) -> String {
        localized("\(earned) of \(total) earned", "\(earned) de \(total) conquistadas")
    }

    func badgeFamilyTitle(_ family: BadgeFamily) -> String {
        switch family {
        case .firstEvents: localized("First milestones", "Primeiras conquistas")
        case .specials: badgeSpecialsTitle
        case .libraryMilestones: localized("Library milestones", "Marcos da biblioteca")
        case .readingMilestones: localized("Reading milestones", "Marcos de leitura")
        case .duration: localized("Reading duration", "Duração da leitura")
        case .streakMilestones: localized("Reading streaks", "Sequências de leitura")
        case let .unknown(value):
            switch value.trimmingCharacters(in: .whitespacesAndNewlines).lowercased() {
            case "special", "specials": badgeSpecialsTitle
            default: value
            }
        }
    }

    var badgeSpecialsTitle: String { localized("Specials", "Especiais") }

    func badgeFamilyProgress(_ family: BadgeFamily, _ current: Int?, _ next: Int?, total: Int) -> String {
        guard let current else { return localized("No progress data", "Sem dados de progresso") }
        // The first-events family reports how many of its independent events have
        // been earned. It is not a threshold progression, so "complete" would
        // incorrectly imply that the family has no remaining events.
        if family == .firstEvents {
            return badgeEarnedSummary(current, total)
        }
        if let next { return localized("\(current) · next milestone: \(next)", "\(current) · próximo marco: \(next)") }
        return localized("\(current) · all milestones reached", "\(current) · todos os marcos alcançados")
    }

    func badgeProgress(_ current: Int, _ threshold: Int) -> String {
        localized("Progress: \(current) of \(threshold)", "Progresso: \(current) de \(threshold)")
    }

    func badgeEarnedDate(_ date: Date) -> String {
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: language == .englishUS ? "en_US" : "pt_BR")
        formatter.dateStyle = .medium
        return localized("Earned \(formatter.string(from: date))", "Conquistada em \(formatter.string(from: date))")
    }

    func badgeTitle(id: String, fallback: String) -> String {
        switch id {
        case "first_book_added": localized("First book in your library", "Primeiro livro na biblioteca")
        case "first_club_created": localized("First club created", "Primeiro clube criado")
        case "first_club_joined": localized("First club invitation accepted", "Primeiro convite aceito")
        case "first_book_completed": localized("First book read", "Primeiro livro lido")
        case "first_club_book_completed": localized("First book read with a club", "Primeira leitura no clube")
        case "first_reaction": localized("First reaction", "Primeira reação")
        case "first_annotation": localized("First annotation", "Primeira anotação")
        case "library_books_2": localized("2 books in your library", "2 livros na biblioteca")
        case "library_books_5": localized("5 books in your library", "5 livros na biblioteca")
        case "library_books_10": localized("10 books in your library", "10 livros na biblioteca")
        case "library_books_15": localized("15 books in your library", "15 livros na biblioteca")
        case "library_books_25": localized("25 books in your library", "25 livros na biblioteca")
        case "library_books_50": localized("50 books in your library", "50 livros na biblioteca")
        case "library_books_100": localized("100 books in your library", "100 livros na biblioteca")
        case "library_books_150": localized("150 books in your library", "150 livros na biblioteca")
        case "library_books_200": localized("200 books in your library", "200 livros na biblioteca")
        case "library_books_250": localized("250 books in your library", "250 livros na biblioteca")
        case "library_books_500": localized("500 books in your library", "500 livros na biblioteca")
        case "library_books_1000": localized("1,000 books in your library", "1.000 livros na biblioteca")
        case "reading_books_2": localized("2 books read", "2 livros lidos")
        case "reading_books_5": localized("5 books read", "5 livros lidos")
        case "reading_books_10": localized("10 books read", "10 livros lidos")
        case "reading_books_15": localized("15 books read", "15 livros lidos")
        case "reading_books_25": localized("25 books read", "25 livros lidos")
        case "reading_books_50": localized("50 books read", "50 livros lidos")
        case "reading_books_100": localized("100 books read", "100 livros lidos")
        case "reading_books_150": localized("150 books read", "150 livros lidos")
        case "reading_books_200": localized("200 books read", "200 livros lidos")
        case "reading_books_250": localized("250 books read", "250 livros lidos")
        case "reading_books_500": localized("500 books read", "500 livros lidos")
        case "reading_books_1000": localized("1,000 books read", "1.000 livros lidos")
        case "duration_under_1_day": localized("Fast reader I", "Leitor rápido I")
        case "duration_under_2_days": localized("Fast reader II", "Leitor rápido II")
        case "duration_under_7_days": localized("Fast reader III", "Leitor rápido III")
        case "duration_under_30_days": localized("Fast reader IV", "Leitor rápido IV")
        case "duration_over_100_through_200_days": localized("Persistent reader I", "Leitor persistente I")
        case "duration_over_200_through_365_days": localized("Persistent reader II", "Leitor persistente II")
        case "duration_over_365_days": localized("Persistent reader III", "Leitor persistente III")
        case "streak_days_3": localized("3 days in a row", "3 dias em sequência")
        case "streak_days_5": localized("5 days in a row", "5 dias em sequência")
        case "streak_days_7": localized("7 days in a row", "7 dias em sequência")
        case "streak_days_14": localized("14 days in a row", "14 dias em sequência")
        case "streak_days_21": localized("21 days in a row", "21 dias em sequência")
        case "streak_days_30": localized("30 days in a row", "30 dias em sequência")
        case "streak_days_50": localized("50 days in a row", "50 dias em sequência")
        case "streak_days_100": localized("100 days in a row", "100 dias em sequência")
        case "streak_days_200": localized("200 days in a row", "200 dias em sequência")
        case "streak_days_365": localized("365 days in a row", "365 dias em sequência")
        case "alpha_tester": localized("Alpha tester", "Testador alfa")
        default: fallback
        }
    }

    func badgeDescription(id: String, fallback: String) -> String {
        switch id {
        case "first_book_added": localized("Add your first book to your library.", "Adicione seu primeiro livro à biblioteca.")
        case "first_club_created": localized("Create your first club.", "Crie seu primeiro clube.")
        case "first_club_joined": localized("Accept your first club invitation.", "Aceite seu primeiro convite para um clube.")
        case "first_book_completed": localized("Finish reading your first book.", "Conclua a leitura do seu primeiro livro.")
        case "first_club_book_completed": localized("Finish a book with your club while tracking your progress.", "Conclua um livro com o clube, registrando seu progresso durante a leitura.")
        case "first_reaction": localized("Share your first reaction on a book page.", "Compartilhe sua primeira reação em uma página do livro.")
        case "first_annotation": localized("Write your first annotation on a book page.", "Escreva sua primeira anotação em uma página do livro.")
        case "library_books_2": localized("Add 2 books to your library. Each edition counts once.", "Adicione 2 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_5": localized("Add 5 books to your library. Each edition counts once.", "Adicione 5 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_10": localized("Add 10 books to your library. Each edition counts once.", "Adicione 10 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_15": localized("Add 15 books to your library. Each edition counts once.", "Adicione 15 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_25": localized("Add 25 books to your library. Each edition counts once.", "Adicione 25 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_50": localized("Add 50 books to your library. Each edition counts once.", "Adicione 50 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_100": localized("Add 100 books to your library. Each edition counts once.", "Adicione 100 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_150": localized("Add 150 books to your library. Each edition counts once.", "Adicione 150 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_200": localized("Add 200 books to your library. Each edition counts once.", "Adicione 200 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_250": localized("Add 250 books to your library. Each edition counts once.", "Adicione 250 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_500": localized("Add 500 books to your library. Each edition counts once.", "Adicione 500 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_1000": localized("Add 1,000 books to your library. Each edition counts once.", "Adicione 1.000 livros à sua biblioteca. Cada edição conta uma vez.")
        case "reading_books_2": localized("Finish reading 2 books. Each edition counts once.", "Conclua a leitura de 2 livros. Cada edição conta uma vez.")
        case "reading_books_5": localized("Finish reading 5 books. Each edition counts once.", "Conclua a leitura de 5 livros. Cada edição conta uma vez.")
        case "reading_books_10": localized("Finish reading 10 books. Each edition counts once.", "Conclua a leitura de 10 livros. Cada edição conta uma vez.")
        case "reading_books_15": localized("Finish reading 15 books. Each edition counts once.", "Conclua a leitura de 15 livros. Cada edição conta uma vez.")
        case "reading_books_25": localized("Finish reading 25 books. Each edition counts once.", "Conclua a leitura de 25 livros. Cada edição conta uma vez.")
        case "reading_books_50": localized("Finish reading 50 books. Each edition counts once.", "Conclua a leitura de 50 livros. Cada edição conta uma vez.")
        case "reading_books_100": localized("Finish reading 100 books. Each edition counts once.", "Conclua a leitura de 100 livros. Cada edição conta uma vez.")
        case "reading_books_150": localized("Finish reading 150 books. Each edition counts once.", "Conclua a leitura de 150 livros. Cada edição conta uma vez.")
        case "reading_books_200": localized("Finish reading 200 books. Each edition counts once.", "Conclua a leitura de 200 livros. Cada edição conta uma vez.")
        case "reading_books_250": localized("Finish reading 250 books. Each edition counts once.", "Conclua a leitura de 250 livros. Cada edição conta uma vez.")
        case "reading_books_500": localized("Finish reading 500 books. Each edition counts once.", "Conclua a leitura de 500 livros. Cada edição conta uma vez.")
        case "reading_books_1000": localized("Finish reading 1,000 books. Each edition counts once.", "Conclua a leitura de 1.000 livros. Cada edição conta uma vez.")
        case "duration_under_1_day": localized("Track a book from start to finish. Pauses count toward the total time.", "Acompanhe a leitura de um livro do início ao fim. As pausas também contam no tempo total.")
        case "duration_under_2_days": localized("Track a book from start to finish. Pauses count toward the total time.", "Acompanhe a leitura de um livro do início ao fim. As pausas também contam no tempo total.")
        case "duration_under_7_days": localized("Track a book from start to finish. Pauses count toward the total time.", "Acompanhe a leitura de um livro do início ao fim. As pausas também contam no tempo total.")
        case "duration_under_30_days": localized("Track a book from start to finish. Pauses count toward the total time.", "Acompanhe a leitura de um livro do início ao fim. As pausas também contam no tempo total.")
        case "duration_over_100_through_200_days": localized("Track a book from start to finish. Pauses count toward the total time.", "Acompanhe a leitura de um livro do início ao fim. As pausas também contam no tempo total.")
        case "duration_over_200_through_365_days": localized("Track a book from start to finish. Pauses count toward the total time.", "Acompanhe a leitura de um livro do início ao fim. As pausas também contam no tempo total.")
        case "duration_over_365_days": localized("Track a book from start to finish. Pauses count toward the total time.", "Acompanhe a leitura de um livro do início ao fim. As pausas também contam no tempo total.")
        case "streak_days_3": localized("Read on 3 days in a row.", "Leia em 3 dias seguidos.")
        case "streak_days_5": localized("Read on 5 days in a row.", "Leia em 5 dias seguidos.")
        case "streak_days_7": localized("Read on 7 days in a row.", "Leia em 7 dias seguidos.")
        case "streak_days_14": localized("Read on 14 days in a row.", "Leia em 14 dias seguidos.")
        case "streak_days_21": localized("Read on 21 days in a row.", "Leia em 21 dias seguidos.")
        case "streak_days_30": localized("Read on 30 days in a row.", "Leia em 30 dias seguidos.")
        case "streak_days_50": localized("Read on 50 days in a row.", "Leia em 50 dias seguidos.")
        case "streak_days_100": localized("Read on 100 days in a row.", "Leia em 100 dias seguidos.")
        case "streak_days_200": localized("Read on 200 days in a row.", "Leia em 200 dias seguidos.")
        case "streak_days_365": localized("Read on 365 days in a row.", "Leia em 365 dias seguidos.")
        case "alpha_tester": localized("Help test Bookclub before launch.", "Ajude a testar o Bookclub antes do lançamento.")
        default: fallback
        }
    }

    func badgeCriterion(id: String, threshold: Int?) -> String? {
        switch id {
        case "duration_under_1_day": localized("Criterion: Read a book in under 1 day.", "Critério: Ler um livro em menos de 1 dia.")
        case "duration_under_2_days": localized("Criterion: Read a book in 1 to 2 days.", "Critério: Ler um livro entre 1 e 2 dias.")
        case "duration_under_7_days": localized("Criterion: Read a book in 2 to 7 days.", "Critério: Ler um livro entre 2 e 7 dias.")
        case "duration_under_30_days": localized("Criterion: Read a book in 7 to 30 days.", "Critério: Ler um livro entre 7 e 30 dias.")
        case "duration_over_100_through_200_days": localized("Criterion: Read a book in 100 to 200 days.", "Critério: Ler um livro entre 100 e 200 dias.")
        case "duration_over_200_through_365_days": localized("Criterion: Read a book in 200 to 365 days.", "Critério: Ler um livro entre 200 e 365 dias.")
        case "duration_over_365_days": localized("Criterion: Read a book in over 365 days.", "Critério: Ler um livro em mais de 365 dias.")
        default: nil
        }
    }

    func badgeState(_ state: BadgeDisplayState) -> String {
        switch state {
        case .earned: badgeEarned
        case .inProgress: badgeInProgress
        case .locked: badgeLocked
        }
    }

    func badgeAccessibilityLabel(
        id: String,
        fallbackTitle: String,
        description: String,
        earned: Bool,
        threshold: Int? = nil,
        earnedAt: String?,
        displayState: BadgeDisplayState? = nil
    ) -> String {
        let title = badgeTitle(id: id, fallback: fallbackTitle)
        let state = badgeState(displayState ?? (earned ? .earned : .locked))
        var details = [title, state, badgeDescription(id: id, fallback: description)]
        if let criterion = badgeCriterion(id: id, threshold: threshold) {
            details.append(criterion)
        }
        if let earnedAt, let date = APITimestamp.parse(earnedAt) {
            details.append(badgeEarnedDate(date))
        }
        return details.joined(separator: ". ")
    }

    func clubMemberCount(_ count: Int) -> String {
        if count == 1 {
            return localized("1 member", "1 integrante")
        }
        return localized("\(count) members", "\(count) integrantes")
    }
    func clubBookCount(_ count: Int) -> String {
        if count == 1 {
            return localized("1 book", "1 livro")
        }
        return localized("\(count) books", "\(count) livros")
    }
    func clubSummary(_ memberCount: Int, _ bookCount: Int) -> String {
        localized(
            "\(clubMemberCount(memberCount)) · \(clubBookCount(bookCount))",
            "\(clubMemberCount(memberCount)) · \(clubBookCount(bookCount))"
        )
    }
    func clubActiveReaderCount(_ count: Int) -> String {
        if count == 1 {
            return localized("1 reader now", "1 pessoa lendo")
        }
        return localized("\(count) readers now", "\(count) pessoas lendo")
    }
    var clubYouAreReading: String { localized("You are reading", "Você está lendo") }
    var clubOnPace: String { localized("You're on pace", "Você está no ritmo") }
    func clubBehind(_ pages: Int) -> String {
        if pages == 1 {
            return localized("1 page behind", "1 página atrás")
        }
        return localized("\(pages) pages behind", "\(pages) páginas atrás")
    }
    func clubTargetPage(_ page: Int) -> String {
        localized("This week: page \(page)", "Nesta semana: página \(page)")
    }
    var clubNoBookYet: String {
        localized("Open the club to see its books", "Abra o clube para ver os livros")
    }
    var clubNoBooksYet: String {
        localized("Open the club to plan your next read", "Abra o clube para combinar a próxima leitura")
    }
    var homeClubClosed: String {
        localized("This club is closed.", "Este clube está fechado.")
    }

    // MARK: Clubs
    //
    // A club is created or joined with an invite. There is no directory to browse and
    // no public search — never offer one.

    var clubsTitle: String { localized("Clubs", "Clubes") }
    var clubsCreateAction: String { localized("Create a club", "Criar clube") }
    var clubLimitSheetTitle: String { localized("Two clubs, for now", "Dois clubes, por enquanto") }
    var clubLimitSheetBody: String {
        localized(
            "The Free tier includes up to 2 clubs, whether you create or join them. A paid membership will unlock more clubs.",
            "O plano gratuito inclui até 2 clubes, criados por você ou acessados por convite. Uma assinatura paga vai liberar mais clubes."
        )
    }
    var clubLimitSheetTiming: String {
        localized(
            "Memberships are coming soon. As a thank-you for helping test Bookclub, testers will get this power too.",
            "As assinaturas chegam em breve. Como agradecimento por ajudar a testar o Bookclub, quem participa dos testes também vai ganhar esse poder."
        )
    }
    var clubLimitSheetCTA: String { localized("Got it", "Entendi") }
    var clubLimitSheetTag: String { localized("Coming soon", "Em breve") }
    var clubCreateTitle: String { localized("Create a club", "Criar clube") }
    var clubCreateSubtitle: String {
        localized(
            "Choose a name now. You can add the book and invite people next.",
            "Escolha um nome agora. Depois você adiciona o livro e convida as pessoas."
        )
    }
    var clubNameLabel: String { localized("Club name", "Nome do clube") }
    var clubNamePlaceholder: String { localized("Thursday readers", "Leitores de quinta") }
    var clubDescriptionLabel: String { localized("Description", "Descrição") }
    var clubDescriptionPlaceholder: String {
        localized("What are you reading together?", "O que vocês vão ler juntos?")
    }
    var clubCreateSubmit: String { localized("Create club", "Criar clube") }
    var clubRulesTitle: String { localized("Club rules", "Regras do clube") }
    var clubRulesInfoTitle: String { localized("How club rules work", "Como funcionam as regras") }
    var clubRulesInfoIntro: String {
        localized(
            "These choices shape shared progress. They never change your personal reading history.",
            "Estas escolhas definem o progresso compartilhado. Elas nunca mudam seu histórico pessoal."
        )
    }
    var clubRulesSubtitle: String {
        localized(
            "Set the reading mode, pace, late joining, and past-reading rules for this club.",
            "Defina o modo de leitura, o ritmo, a entrada tardia e as regras para leituras anteriores."
        )
    }
    var clubRuleModeInfoBody: String {
        localized(
            "Choose how members pick their next club book.",
            "Escolha como as pessoas escolhem o próximo livro do clube."
        )
    }
    var clubRuleModeFreeInfo: String {
        localized(
            "Free Choice: members can start a club book whenever they choose.",
            "Escolha livre: cada pessoa pode começar um livro do clube quando quiser."
        )
    }
    var clubRuleModeFreeInfoLabel: String { localized("Free Choice", "Escolha livre") }
    var clubRuleModeFreeInfoExplanation: String {
        localized(
            "Members can start a club book whenever they choose.",
            "Cada pessoa pode começar um livro do clube quando quiser."
        )
    }
    var clubRuleModeSharedInfo: String {
        localized(
            "Shared Reading: the club reads one selected book at a time, with a shared deadline.",
            "Leitura compartilhada: o clube lê um livro escolhido por vez, com um prazo compartilhado."
        )
    }
    var clubRuleModeSharedInfoLabel: String { localized("Shared Reading", "Leitura compartilhada") }
    var clubRuleModeSharedInfoExplanation: String {
        localized(
            "The club reads one selected book at a time, with a shared deadline.",
            "O clube lê um livro escolhido por vez, com um prazo compartilhado."
        )
    }
    var clubRuleDurationInfoBody: String {
        localized(
            "Set the default number of days for new shared rounds. The deadline is a target; a manager ends or extends the round.",
            "Defina a duração padrão das novas rodadas compartilhadas. O prazo é uma meta; uma pessoa gestora encerra ou estende a rodada."
        )
    }
    var clubRuleDurationInfoDetail: String {
        localized(
            "Choose from 1 to 365 days.",
            "Escolha de 1 a 365 dias."
        )
    }
    var clubRuleLateJoinInfoBody: String {
        localized(
            "Choose what happens when someone joins after a shared round has started.",
            "Escolha o que acontece quando alguém entra depois do início de uma rodada compartilhada."
        )
    }
    var clubRuleLateJoinCurrentInfo: String {
        localized(
            "Join current lets a member join the active round before its shared deadline and keep that same deadline.",
            "Entrar na atual permite participar da rodada ativa antes do prazo compartilhado e manter esse mesmo prazo."
        )
    }
    var clubRuleLateJoinCurrentInfoLabel: String { localized("Join current", "Entrar na atual") }
    var clubRuleLateJoinCurrentInfoExplanation: String {
        localized(
            "A member can join the active round before its shared deadline and keep that same deadline.",
            "A pessoa pode entrar na rodada ativa antes do prazo compartilhado e manter esse mesmo prazo."
        )
    }
    var clubRuleLateJoinNextInfo: String {
        localized(
            "Wait for next keeps a late member for the following round.",
            "Aguardar próxima deixa a entrada para a rodada seguinte."
        )
    }
    var clubRuleLateJoinNextInfoLabel: String { localized("Wait for next", "Aguardar próxima") }
    var clubRuleLateJoinNextInfoExplanation: String {
        localized(
            "A late member waits for the following round.",
            "A entrada tardia fica para a rodada seguinte."
        )
    }
    var clubRuleImportLabel: String { localized("Allow past reading imports?", "Permitir importar leituras anteriores?") }
    var clubRuleImportAllowed: String { localized("Yes, allow imports", "Sim, permitir importações") }
    var clubRuleImportNotAllowed: String { localized("No, start new only", "Não, apenas começar novas") }
    var clubRuleImportInfoTitle: String { localized("Past reading imports", "Importação de leituras anteriores") }
    var clubRuleImportInfoBody: String {
        localized(
            "Choose whether members can bring an existing reading into the club. New readings are always available.",
            "Escolha se as pessoas podem trazer uma leitura existente para o clube. Leituras novas continuam disponíveis."
        )
    }
    var clubRuleImportAllowedInfoLabel: String { localized("Imports allowed", "Importações permitidas") }
    var clubRuleImportAllowedInfoExplanation: String {
        localized(
            "Members can select an existing reading when they join a club book. The complete record counts, including progress already made.",
            "As pessoas podem selecionar uma leitura existente ao entrar em um livro do clube. O registro completo conta, incluindo o progresso já feito."
        )
    }
    var clubRuleImportNotAllowedInfoLabel: String { localized("Imports not allowed", "Importações não permitidas") }
    var clubRuleImportNotAllowedInfoExplanation: String {
        localized(
            "Members must start a new reading when they join a club book. Existing personal reading records stay unchanged.",
            "As pessoas precisam começar uma nova leitura ao entrar em um livro do clube. Os registros pessoais existentes não mudam."
        )
    }
    var clubRulesSaveFailed: String {
        localized(
            "The club was created, but its rules could not be saved. Try again from the club.",
            "O clube foi criado, mas não foi possível salvar as regras do clube. Tente de novo no clube."
        )
    }
    var clubCreateFailed: String {
        localized(
            "We couldn't create the club. Check your connection and try again.",
            "Não foi possível criar o clube. Confira sua conexão e tente de novo."
        )
    }
    var clubLoadFailed: String {
        localized(
            "We couldn't load this club. Try again.",
            "Não foi possível carregar este clube. Tente de novo."
        )
    }
    var clubLoadFailedTitle: String {
        localized("This club didn't load", "Este clube não carregou")
    }
    var clubsLoadFailed: String {
        localized("Your clubs didn't load. Try again.", "Seus clubes não carregaram. Tente de novo.")
    }
    var clubRetry: String { localized("Try again", "Tentar de novo") }
    var clubOpen: String { localized("Open", "Aberto") }
    var clubClosed: String { localized("Closed", "Fechado") }
    var clubStateUnavailable: String { localized("State unavailable", "Estado indisponível") }
    var clubCloseAction: String { localized("Close club", "Fechar clube") }
    var clubReopenAction: String { localized("Reopen club", "Reabrir clube") }
    func clubReopenTitle(_ name: String) -> String {
        localized("Reopen \(name)?", "Reabrir \(name)?")
    }
    func clubReopenBody(_ name: String) -> String {
        localized(
            "\(name) will become active again. New invitations, books, and club readings can be created. Existing ClubReadings, progress, and outcomes remain available.",
            "\(name) ficará ativo novamente. Novos convites, livros e leituras do clube poderão ser criados. As ClubReadings existentes, o progresso e os resultados continuam disponíveis."
        )
    }
    func clubCloseTitle(_ name: String) -> String {
        localized("Close \(name)?", "Fechar \(name)?")
    }
    func clubCloseBody(_ name: String) -> String {
        localized(
            "\(name) will become read-only. You won't be able to create new invitations, ClubBooks, or ClubReadings. Existing ClubReadings stay connected to their personal readings, so Club progress and outcomes remain available while the club is closed and after it reopens. Personal notes and ratings stay unchanged.",
            "\(name) ficará somente leitura. Você não poderá criar novos convites, ClubBooks ou ClubReadings. As ClubReadings existentes continuam vinculadas às leituras pessoais; o progresso e os resultados do clube permanecem disponíveis enquanto ele estiver fechado e depois de reaberto. Notas e avaliações pessoais não mudam."
        )
    }
    var clubClosedNotice: String {
        localized(
            "This club is read-only. You can still view its books, readings, members, notes, and ratings.",
            "Este clube é somente leitura. Você ainda pode ver seus livros, leituras, integrantes, notas e avaliações."
        )
    }
    var clubUnknownStateNotice: String {
        localized(
            "This club's state is unavailable, so changes are temporarily disabled. You can still read its content.",
            "O estado deste clube está indisponível, então as alterações estão temporariamente desativadas. Você ainda pode ler o conteúdo."
        )
    }
    var clubLifecycleClosing: String { localized("Closing club", "Fechando clube") }
    var clubLifecycleReopening: String { localized("Reopening club", "Reabrindo clube") }
    var clubLifecycleRefreshing: String { localized("Refreshing club", "Atualizando clube") }
    var clubCloseSuccess: String { localized("Club closed", "Clube fechado") }
    var clubReopenSuccess: String { localized("Club reopened", "Clube reaberto") }
    var clubLifecycleRetry: String { localized("Try again", "Tentar de novo") }
    var clubLifecycleRefresh: String { localized("Refresh club", "Atualizar clube") }
    var clubLifecycleRefreshFailed: String {
        localized(
            "The club was updated, but its content could not refresh. Try again.",
            "O clube foi atualizado, mas o conteúdo não pôde ser atualizado. Tente de novo."
        )
    }
    var clubLifecycleConnectivityFailed: String {
        localized(
            "We couldn't reach the club. Try again to continue.",
            "Não foi possível acessar o clube. Tente de novo para continuar."
        )
    }
    var clubLifecycleAccessChanged: String {
        localized(
            "Your access to this club changed. The available actions were updated.",
            "Seu acesso a este clube mudou. As ações disponíveis foram atualizadas."
        )
    }
    var clubLifecycleNotFound: String {
        localized(
            "This club is no longer available.",
            "Este clube não está mais disponível."
        )
    }
    var clubLifecycleFailed: String {
        localized(
            "This club could not be updated. Refresh and try again.",
            "Não foi possível atualizar este clube. Atualize e tente de novo."
        )
    }
    var clubLeaveAction: String {
        localized("Leave club", "Sair do clube")
    }
    func clubLeaveAccessibility(_ name: String) -> String {
        localized("Leave \(name)", "Sair de \(name)")
    }
    func clubLeaveTitle(_ name: String) -> String {
        localized("Leave \(name)?", "Sair de \(name)?")
    }
    func clubLeaveBody(_ name: String) -> String {
        localized(
            "Leaving \(name) permanently removes your membership and ends your access to this private Club.",
            "Sair de \(name) remove permanentemente sua participação e encerra seu acesso a este clube privado."
        )
    }
    func clubLeaveFacts(_ name: String) -> [String] {
        [
            localized(
                "Your membership in \(name) is removed permanently.",
                "Sua participação em \(name) será removida permanentemente."
            ),
            localized(
                "ClubReading participation and Club history for this membership are deleted.",
                "A participação em ClubReadings e o histórico do clube desta participação serão apagados."
            ),
            localized(
                "Your personal books, progress, notes, and ratings stay in your library.",
                "Seus livros, progresso, notas e avaliações pessoais continuam na sua biblioteca."
            ),
            localized(
                "Access to this private Club ends immediately.",
                "Seu acesso a este clube privado termina imediatamente."
            ),
            localized(
                "Rejoining requires another invitation and does not restore this Club history.",
                "Para voltar, você precisará de outro convite, e este histórico do clube não será restaurado."
            )
        ]
    }
    var clubLeaveProgress: String {
        localized("Leaving club", "Saindo do clube")
    }
    var clubLeaveConverging: String {
        localized("Checking club access", "Conferindo acesso ao clube")
    }
    var clubLeaveRefreshing: String {
        localized("Refreshing club", "Atualizando clube")
    }
    var clubLeaveRetry: String { localized("Try again", "Tentar de novo") }
    var clubLeaveSuccess: String {
        localized("You left the club.", "Você saiu do clube.")
    }
    var clubLeaveConverged: String {
        localized("You left the club. Your clubs were refreshed.", "Você saiu do clube. Seus clubes foram atualizados.")
    }
    var clubLeaveRefreshFailed: String {
        localized(
            "You left the club, but your clubs could not refresh. Try again.",
            "Você saiu do clube, mas seus clubes não puderam ser atualizados. Tente de novo."
        )
    }
    var clubLeaveConnectivityFailed: String {
        localized(
            "We couldn't confirm that you left. Try again with the same request or cancel.",
            "Não foi possível confirmar sua saída. Tente de novo com a mesma solicitação ou cancele."
        )
    }
    var clubLeaveConvergenceRetry: String {
        localized(
            "We couldn't confirm your club access. Refresh and try again.",
            "Não foi possível confirmar seu acesso ao clube. Atualize e tente de novo."
        )
    }
    var clubLeaveStillPresent: String {
        localized(
            "This club is still in your list. Your membership was not removed locally. Refresh and try again.",
            "Este clube ainda está na sua lista. Sua participação não foi removida localmente. Atualize e tente de novo."
        )
    }
    var clubLeaveOwnerRequired: String {
        localized(
            "Transfer ownership before leaving this club.",
            "Transfira a propriedade antes de sair deste clube."
        )
    }
    var clubLeaveAccessChanged: String {
        localized(
            "Your club access changed. The available actions were updated.",
            "Seu acesso ao clube mudou. As ações disponíveis foram atualizadas."
        )
    }
    var clubLeaveIdempotencyFailed: String {
        localized(
            "This leave request was already used. Refresh the club or cancel.",
            "Esta solicitação de saída já foi usada. Atualize o clube ou cancele."
        )
    }
    func clubLeaveUnknownFailure(_ code: String) -> String {
        localized(
            "We couldn't leave this club safely. Refresh and try again.",
            "Não foi possível sair deste clube com segurança. Atualize e tente de novo."
        )
    }
    var clubMembersTitle: String { localized("Members", "Integrantes") }
    var clubNoMembers: String { localized("No members yet.", "Nenhum integrante ainda.") }
    var clubMemberFallback: String { localized("Bookclub member", "Integrante do clube") }
    var clubRestrictedFallback: String { localized("Club unavailable", "Clube indisponível") }
    var clubRestrictedNotice: String {
        localized("Some club details are unavailable.", "Alguns detalhes do clube estão indisponíveis.")
    }
    var clubMemberRestrictedFallback: String { localized("Member unavailable", "Integrante indisponível") }
    var clubMemberRestrictedNotice: String {
        localized("This member's profile is unavailable.", "O perfil deste integrante está indisponível.")
    }
    var safetyReportAction: String { localized("Report", "Denunciar") }
    var safetyReportClubAction: String { localized("Report Club", "Denunciar clube") }
    var safetyReportProfileAction: String { localized("Report profile", "Denunciar perfil") }
    var safetyReportNotesAction: String { localized("Report notes", "Denunciar anotações") }
    var safetyReportTitle: String { localized("Report a safety concern", "Denunciar um problema de segurança") }
    var safetyReportBody: String {
        localized(
            "Choose the reason that best describes what you saw. Reports are reviewed by the Bookclub team.",
            "Escolha o motivo que melhor descreve o que você viu. As denúncias são analisadas pela equipe do Bookclub."
        )
    }
    var safetyReportTargetClub: String { localized("About this club", "Sobre este clube") }
    var safetyReportTargetMember: String { localized("About this member", "Sobre este integrante") }
    var safetyReportTargetNote: String { localized("About these shared notes", "Sobre estas anotações compartilhadas") }
    var safetyReportTargetPageReaction: String { localized("About this page reaction", "Sobre esta reação de página") }
    var safetyReportTargetCommunityNote: String { localized("About this community note", "Sobre esta anotação da comunidade") }
    var safetyReportReasonLabel: String { localized("Reason", "Motivo") }
    var safetyReportExplanationLabel: String { localized("Details (optional)", "Detalhes (opcional)") }
    var safetyReportExplanationPlaceholder: String { localized("Tell us what happened", "Conte o que aconteceu") }
    var safetyReportSubmit: String { localized("Send report", "Enviar denúncia") }
    var safetyReportRetry: String { localized("Try again", "Tentar de novo") }
    var safetyReportSent: String { localized("Report sent. Thank you for helping keep Bookclub safe.", "Denúncia enviada. Obrigado por ajudar a manter o Bookclub seguro.") }
    var safetyReportFailed: String { localized("We couldn't send this report. Try again later.", "Não foi possível enviar a denúncia. Tente novamente.") }
    var safetyReportChooseReason: String { localized("Choose a reason before sending.", "Escolha um motivo antes de enviar.") }
    var safetyReportBadRequest: String { localized("Check the report details and try again.", "Confira os detalhes da denúncia e tente novamente.") }
    var safetyReportForbidden: String { localized("You can't report this item from your current membership.", "Você não pode denunciar este item com sua participação atual.") }
    var safetyReportNotFound: String { localized("This item is no longer available to report.", "Este item não está mais disponível para denúncia.") }
    var safetyReportConflict: String { localized("This report was already submitted.", "Esta denúncia já foi enviada.") }
    var safetyReportRateLimited: String { localized("Too many reports were sent. Try again later.", "Muitas denúncias foram enviadas. Tente novamente mais tarde.") }
    var safetyReportReference: String { localized("Report reference", "Referência da denúncia") }
    var safetyReportCopyReference: String { localized("Copy reference", "Copiar referência") }
    var safetyReportReferenceCopied: String { localized("Reference copied.", "Referência copiada.") }
    var safetyReportSupport: String { localized("Contact support", "Falar com o suporte") }
    var safetyReportHarassment: String { localized("Harassment", "Assédio") }
    var safetyReportHate: String { localized("Hate or discrimination", "Ódio ou discriminação") }
    var safetyReportSexualContent: String { localized("Sexual content", "Conteúdo sexual") }
    var safetyReportThreats: String { localized("Threats", "Ameaças") }
    var safetyReportPrivacy: String { localized("Privacy", "Privacidade") }
    var safetyReportSpam: String { localized("Spam or scam", "Spam ou golpe") }
    var safetyReportOther: String { localized("Something else", "Outro motivo") }
    var clubMemberBlocked: String { localized("Blocked", "Bloqueado") }
    var clubBooksTitle: String { localized("Books", "Livros") }
    var sharedReadingTitle: String { localized("Shared Reading", "Leitura compartilhada") }
    var sharedReadingSubtitle: String { localized("One book, one deadline, read together.", "Um livro, um prazo, lido em conjunto.") }
    var sharedReadingChoose: String { localized("Choose the next book", "Escolher o próximo livro") }
    var sharedReadingOpenCard: String { localized("Choose the next book together", "Escolham juntos o próximo livro") }
    var sharedReadingNoRound: String { localized("No round is scheduled", "Nenhuma rodada agendada") }
    var sharedReadingHistory: String { localized("Round history", "Histórico de rodadas") }
    var sharedReadingStart: String { localized("Start shared reading", "Iniciar leitura compartilhada") }
    var sharedReadingLoading: String { localized("Loading rounds…", "Carregando rodadas…") }
    var sharedReadingNow: String { localized("Reading now", "Lendo agora") }
    var sharedReadingStartsSoon: String { localized("Starts soon", "Começa em breve") }
    var sharedReadingActiveBook: String { localized("Active book", "Livro em leitura") }
    var sharedReadingScheduledBook: String { localized("Up next", "Próximo livro") }
    var sharedReadingOpenDetailsHint: String {
        localized(
            "Opens the reading schedule and participation details.",
            "Abre a agenda e os detalhes de participação da leitura."
        )
    }
    var sharedReadingManage: String {
        localized("Manage shared reading", "Gerenciar leitura compartilhada")
    }
    var sharedReadingManageHint: String {
        localized(
            "Opens shared reading management.",
            "Abre o gerenciamento da leitura compartilhada."
        )
    }
    var sharedReadingDetails: String {
        localized("Shared Reading details", "Detalhes da leitura compartilhada")
    }
    var sharedReadingPendingHint: String {
        localized("Choose your reading", "Escolha sua leitura")
    }
    func sharedReadingPendingBodyLabel(_ title: String) -> String {
        localized(
            "\(title), choose your personal reading",
            "\(title), escolha sua leitura pessoal"
        )
    }
    func sharedReadingPendingBodyHint() -> String {
        localized(
            "Opens choices for the reading you will use in this round.",
            "Abre as opções da leitura que você usará nesta rodada."
        )
    }
    func sharedReadingClubBookBodyLabel(_ title: String) -> String {
        localized(
            "\(title), open Club book details",
            "\(title), abrir detalhes do livro do clube"
        )
    }
    var sharedReadingClubBookBodyHint: String {
        localized(
            "Opens Club book details.",
            "Abre os detalhes do livro do clube."
        )
    }
    var sharedReadingViewAllBooks: String {
        localized("View all club books", "Ver todos os livros do clube")
    }
    var sharedReadingViewAllBooksHint: String {
        localized(
            "Opens the Club book collection.",
            "Abre a coleção de livros do clube."
        )
    }
    var sharedReadingManagerPrompt: String {
        localized("Choose the next book", "Escolha o próximo livro")
    }
    var sharedReadingManagerBody: String {
        localized(
            "Pick it now or let the club vote.",
            "Escolha agora ou deixe o clube votar."
        )
    }
    var sharedReadingChooseManual: String { localized("Choose manually", "Escolher manualmente") }
    var sharedReadingChooseRandom: String { localized("Pick randomly", "Sortear um livro") }
    var sharedReadingManualHint: String { localized("One book that feels right.", "Um livro que combina com o momento.") }
    var sharedReadingRandomHint: String { localized("Let the covers decide.", "Deixe a sorte virar a página.") }
    var sharedReadingPollHint: String { localized("One reader, one vote.", "Cada leitor, um voto.") }
    var sharedReadingManualTitle: String { localized("Which book is next?", "Qual é o próximo livro?") }
    var sharedReadingManualBody: String { localized("Tap one book to choose it.", "Toque em um livro para escolher.") }
    var sharedReadingDrawTitle: String { localized("A little bookish luck", "Uma dose de sorte literária") }
    var sharedReadingDrawing: String { localized("Finding your next adventure…", "Buscando a próxima aventura…") }
    var sharedReadingDrawWinner: String { localized("Hooray! We have a book.", "Oba! Temos um livro.") }
    var sharedReadingUseBook: String { localized("Use this book", "Escolher este livro") }
    var sharedReadingSetPace: String { localized("Set the reading pace", "No ritmo do clube") }
    var sharedReadingPaceQuick: String { localized("A quick read", "Leitura rápida") }
    var sharedReadingPaceSteady: String { localized("A steady pace", "Ritmo tranquilo") }
    var sharedReadingPaceLeisurely: String { localized("Time to linger", "Sem pressa") }
    var sharedReadingDaysUnit: String { localized("days", "dias") }
    var sharedReadingCustomDuration: String { localized("Make it your own", "Ajuste ao seu ritmo") }
    var sharedReadingWaitingTitle: String {
        localized("Next book still not selected", "Próximo livro ainda não escolhido")
    }
    var sharedReadingWaitingBody: String {
        localized(
            "A book choice or poll will appear here.",
            "Uma escolha de livro ou votação aparecerá aqui."
        )
    }
    var sharedReadingPollTitle: String {
        localized("Vote for the next book", "Vote no próximo livro")
    }
    var sharedReadingPollBody: String {
        localized(
            "Choose one. You can change your vote while voting is open.",
            "Escolha um. Você pode mudar o voto enquanto a votação estiver aberta."
        )
    }
    var sharedReadingStartPoll: String { localized("Start poll", "Iniciar votação") }
    var sharedReadingCancelPoll: String { localized("Cancel poll", "Cancelar votação") }
    var sharedReadingPollSetupTitle: String { localized("Start a poll", "Iniciar uma votação") }
    var sharedReadingPollSetupBody: String {
        localized("These books are on the ballot. Each reader chooses one.", "Estes livros vão para a votação. Cada leitor escolhe um.")
    }
    var sharedReadingPollOpenAction: String { localized("Open voting", "Abrir votação") }
    var sharedReadingPollYourVote: String { localized("Your vote", "Seu voto") }
    func sharedReadingPollVoteCount(_ count: Int) -> String {
        if count == 1 {
            return localized("1 vote", "1 voto")
        }
        return localized("\(count) votes", "\(count) votos")
    }
    var sharedReadingPollNeedsBooks: String {
        localized(
            "Add at least two eligible books to start a poll.",
            "Adicione pelo menos dois livros elegíveis para iniciar uma votação."
        )
    }
    var sharedReadingPollCreateFailed: String {
        localized(
            "The poll could not be started.",
            "Não foi possível iniciar a votação."
        )
    }
    var sharedReadingPollVoteFailed: String {
        localized(
            "Your vote could not be saved.",
            "Não foi possível salvar seu voto."
        )
    }
    var sharedReadingPollCancelFailed: String {
        localized(
            "The poll could not be canceled.",
            "Não foi possível cancelar a votação."
        )
    }
    var sharedReadingPollStarted: String { localized("Voting is open", "Votação aberta") }
    var sharedReadingPollCanceled: String { localized("Voting canceled", "Votação cancelada") }
    var sharedReadingVoteSaved: String { localized("Vote saved", "Voto salvo") }
    var sharedReadingBookSelected: String { localized("Next book selected", "Próximo livro escolhido") }
    var sharedReadingStateUnavailable: String {
        localized("Round status unavailable", "Status da rodada indisponível")
    }
    var sharedReadingBookFallback: String { localized("Selected book", "Livro escolhido") }
    func sharedReadingDeadline(_ date: String) -> String {
        localized("Deadline: \(date)", "Prazo: \(date)")
    }
    func sharedReadingFinished(_ date: String) -> String {
        localized("Finished \(date)", "Concluída em \(date)")
    }
    var sharedReadingCompletionTitle: String {
        localized("You finished together", "Vocês concluíram juntos")
    }
    var sharedReadingCompletionDone: String { localized("Done", "Concluído") }
    var sharedReadingEditSchedule: String { localized("Edit schedule", "Editar agenda") }
    var sharedReadingSaveSchedule: String { localized("Save schedule", "Salvar agenda") }
    var sharedReadingStartNow: String { localized("Start now", "Começar agora") }
    var sharedReadingCancelRound: String { localized("Cancel round", "Cancelar rodada") }
    var sharedReadingFinalize: String { localized("Finalize", "Finalizar") }
    var sharedReadingExtend: String { localized("Extend", "Prorrogar") }
    func sharedReadingExtendDays(_ days: Int) -> String {
        localized("Add \(days) days", "Adicionar \(days) dias")
    }
    var sharedReadingReopen: String { localized("Reopen", "Reabrir") }
    var sharedReadingPending: String {
        localized("Choose how to join this reading", "Escolha como participar desta leitura")
    }
    var sharedReadingParticipantTitle: String {
        localized("Choose how to join this round", "Escolha como participar desta rodada")
    }
    var sharedReadingParticipantBody: String {
        localized(
            "Keep your current progress or start a separate reading from the beginning.",
            "Mantenha seu progresso atual ou comece uma leitura separada desde o início."
        )
    }
    var sharedReadingLinkProgress: String {
        localized(
            "Link your reading to track progress",
            "Vincule sua leitura para acompanhar o progresso"
        )
    }
    var sharedReadingUseExistingReading: String {
        localized("Use my reading", "Usar minha leitura")
    }
    func sharedReadingUseExistingReadingDetail(_ pages: Int, _ total: Int) -> String {
        localized(
            "Continue from page \(pages) of \(total). Your current progress carries over.",
            "Continue da página \(pages) de \(total). Seu progresso atual será levado para esta rodada."
        )
    }
    var sharedReadingOtherCycles: String {
        localized("Other reading cycles", "Outros ciclos de leitura")
    }
    var sharedReadingStartNew: String {
        localized("Start a new reading", "Começar nova leitura")
    }
    var sharedReadingStartNewDetail: String {
        localized(
            "Start a separate reading from the beginning. Your existing records stay unchanged.",
            "Comece uma leitura separada desde o início. Seus registros existentes permanecem inalterados."
        )
    }
    var sharedReadingImportTitle: String {
        localized("Use an existing reading", "Usar uma leitura existente")
    }
    func sharedReadingImportRecord(_ status: String, _ date: String) -> String {
        localized("Use \(status) from \(date)", "Usar \(status) de \(date)")
    }
    var sharedReadingDeadlinePassed: String {
        localized(
            "The deadline has passed. You can only join with a completed reading of this book.",
            "O prazo terminou. Você só pode participar com uma leitura concluída deste livro."
        )
    }
    var sharedReadingSuspended: String {
        localized(
            "This reading is paused. It will remain in the round without counting new progress.",
            "Esta leitura está pausada. Ela continuará na rodada sem contabilizar novo progresso."
        )
    }
    var sharedReadingNoEligibleBooks: String {
        localized(
            "Add an available book before starting a new round.",
            "Adicione um livro disponível antes de iniciar uma nova rodada."
        )
    }
    var sharedReadingBookSection: String { localized("Book", "Livro") }
    var sharedReadingSelectBook: String { localized("Select a book", "Escolher um livro") }
    var sharedReadingSurprise: String { localized("Surprise me", "Escolher por mim") }
    var sharedReadingReroll: String { localized("Draw again", "Sortear novamente") }
    func sharedReadingSelectedBook(_ title: String) -> String {
        localized("Selected: \(title)", "Escolhido: \(title)")
    }
    var sharedReadingTimingSection: String { localized("Timing", "Período") }
    var sharedReadingTimingLabel: String { localized("Starts", "Início") }
    var sharedReadingSchedule: String { localized("Schedule", "Agendar") }
    var sharedReadingStartsLabel: String { localized("Starts", "Começa") }
    func sharedReadingScheduledFor(_ date: String) -> String {
        localized("Scheduled for \(date)", "Agendada para \(date)")
    }
    var sharedReadingRoundDuration: String { localized("Round duration", "Duração da rodada") }
    func sharedReadingDays(_ days: Int) -> String {
        localized("\(days) days", "\(days) dias")
    }
    var sharedReadingLoadFailed: String { localized("Shared Reading could not be loaded.", "Não foi possível carregar a leitura compartilhada.") }
    var sharedReadingUpdateFailed: String { localized("The round could not be updated.", "Não foi possível atualizar a rodada.") }
    var sharedReadingSelectFailed: String { localized("That book could not be selected.", "Não foi possível selecionar esse livro.") }
    var sharedReadingModeLabel: String { localized("Reading mode", "Modo de leitura") }
    var sharedReadingModeFree: String { localized("Free choice", "Escolha livre") }
    var sharedReadingModeShared: String { localized("Shared Reading", "Leitura compartilhada") }
    var sharedReadingDurationLabel: String { localized("Days", "Dias") }
    var sharedReadingLateJoinLabel: String { localized("Late join", "Entrada tardia") }
    var sharedReadingLateJoinCurrent: String { localized("Join current", "Entrar na atual") }
    var sharedReadingLateJoinNext: String { localized("Wait for next", "Aguardar próxima") }
    var clubResumeReading: String { localized("Resume reading", "Retomar leitura") }
    var clubReadingResumed: String { localized("Reading resumed", "Leitura retomada") }
    var clubReadingResumeFailed: String {
        localized(
            "This reading could not be resumed. Refresh the club and try again.",
            "Não foi possível retomar esta leitura. Atualize o clube e tente de novo."
        )
    }
    var clubAddBookAction: String { localized("Add book", "Adicionar livro") }
    var clubAddBookTitle: String { localized("Add a club book", "Adicionar livro ao clube") }
    var clubBookSearchPlaceholder: String { localized("Title or author", "Título ou autor") }
    var clubBookSearchEmpty: String {
        localized("Search for a title to add.", "Busque um título para adicionar.")
    }
    var clubBookSearchNoResults: String {
        localized("No books found. Try a different title.", "Nenhum livro encontrado. Tente outro título.")
    }
    var clubBookSearchFailed: String {
        localized("Book search is unavailable. Check your connection and try again.", "A busca de livros está indisponível. Confira sua conexão e tente de novo.")
    }
    var clubBookAddFailed: String {
        localized("That book could not be added. Try again.", "Não foi possível adicionar esse livro. Tente de novo.")
    }
    var clubBookLimitTitle: String {
        localized("More books, soon", "Mais livros, em breve")
    }
    var clubBookLimitBody: String {
        localized(
            "On the free plan, a Club can have up to 4 books lined up for future reading. Books the Club has already finished do not count toward this limit and have no planned limit.",
            "No plano gratuito, um clube pode ter até 4 livros na fila para leitura futura. Livros que o clube já terminou não entram nesse limite e não têm limite planejado."
        )
    }
    var clubBookLimitTiming: String {
        localized(
            "Finish the current reading to make room for another future book. You can also archive or delete a book. Paid memberships are coming soon and will raise this limit. Testers will get this power too.",
            "Termine a leitura atual para abrir espaço para outro livro futuro. Você também pode arquivar ou excluir um livro. Assinaturas pagas chegam em breve e aumentarão esse limite. Quem participa dos testes também vai ganhar esse poder."
        )
    }
    var clubBookFull: String {
        localized(
            "This club is full. Archive a book before adding another.",
            "Este clube está cheio. Arquive um livro antes de adicionar outro."
        )
    }
    var clubBookAdded: String { localized("Added", "Adicionado") }
    var clubBookAlreadyAdded: String { localized("Already in club", "Já está no clube") }
    var clubBookNotAddable: String { localized("Can't add this title", "Não é possível adicionar este título") }
    var clubAddBookMode: String { localized("To read", "Para ler") }
    var clubAddToClubAction: String { localized("Add to club", "Adicionar ao clube") }
    var clubAddPastReadAction: String { localized("Add to Past Reads", "Adicionar às leituras anteriores") }
    var clubAddPastReadTitle: String { localized("Add a past read", "Adicionar leitura anterior") }
    var clubPastReadsTitle: String { localized("Read", "Lidos") }
    var clubPastReadMemberCompletionLabel: String { localized("Who read it?", "Quem leu?") }
    var clubPastReadAllRead: String { localized("Everyone", "Todos") }
    var clubPastReadSomeNotRead: String { localized("Not everyone", "Nem todos") }
    var clubPastReadMemberSelectionLabel: String { localized("Which members?", "Quais membros?") }
    var clubPastReadDateLabel: String { localized("When did the club read it?", "Quando o clube leu?") }
    var clubPastReadDateUnknown: String { localized("Club reading date unknown", "Data de leitura do clube desconhecida") }
    var partialDateReadingDateUnknown: String { localized("Reading date unknown", "Data de leitura desconhecida") }
    var partialDateSectionTitle: String { localized("Reading date", "Data de leitura") }
    /// Comma-separated, case-sensitive phrases the explanation sheet sets in the strong body weight.
    var partialDateInfoBoldWords: String { localized("Reading date unknown,Club reading date unknown,Day,Month,Year", "Data de leitura desconhecida,Data de leitura do clube desconhecida,Dia,Mês,Ano") }
    var partialDateInfoLabel: String { localized("How reading dates are saved", "Como as datas de leitura são salvas") }
    var partialDateInfoTitle: String { localized("How reading dates are saved", "Como as datas de leitura são salvas") }
    var partialDateInfoUnknown: String {
        localized(
            "Reading date unknown or Club reading date unknown: no date is saved. The book is still recorded.",
            "Data de leitura desconhecida ou Data de leitura do clube desconhecida: nenhuma data é salva. O livro continua registrado."
        )
    }
    var partialDateInfoDay: String {
        localized(
            "Day: saves the full date. Example: you pick 14 March 2025 and it is saved as 14 March 2025.",
            "Dia: salva a data completa. Exemplo: você escolhe 14 de março de 2025 e é salvo 14 de março de 2025."
        )
    }
    var partialDateInfoMonth: String {
        localized(
            "Month: saves the month and year only. Example: you pick March 2025 and it is saved as March 2025, with no day.",
            "Mês: salva só o mês e o ano. Exemplo: você escolhe março de 2025 e é salvo março de 2025, sem dia."
        )
    }
    var partialDateInfoYear: String {
        localized(
            "Year: saves the year only. Example: you pick 2025 and it is saved as 2025, with no month or day.",
            "Ano: salva só o ano. Exemplo: você escolhe 2025 e é salvo 2025, sem mês nem dia."
        )
    }
    var partialDatePrecisionLabel: String { localized("Precision", "Precisão") }
    func partialDatePrecision(_ precision: DatePrecision) -> String {
        switch precision {
        case .day: return localized("Day", "Dia")
        case .month: return localized("Month", "Mês")
        case .year: return localized("Year", "Ano")
        }
    }
    var partialDateMonthLabel: String { localized("Month", "Mês") }
    var partialDateYearLabel: String { localized("Year", "Ano") }
    var clubPastReadSave: String { localized("Add past read", "Adicionar leitura anterior") }
    var clubPastReadMembersLoading: String { localized("Loading current members…", "Carregando membros atuais…") }
    var clubPastReadMembersFailed: String { localized("Members could not be loaded. Try again.", "Não foi possível carregar os membros. Tente de novo.") }
    var clubPastReadNoMembers: String { localized("There are no current members to select.", "Não há membros atuais para selecionar.") }
    var clubPastReadReviewNotice: String { localized("Review past readings", "Revisar leituras anteriores") }
    var clubPastReadReviewAction: String { localized("Review past readings", "Revisar leituras anteriores") }
    var clubPastReadReviewTitle: String { localized("Review past readings", "Revisar leituras anteriores") }
    var clubPastReadReviewSubtitle: String { localized("Tell us whether you read each imported book.", "Diga se você leu cada livro importado.") }
    var clubPastReadReviewLoading: String { localized("Loading reviews…", "Carregando revisões…") }
    var clubPastReadReviewEmpty: String { localized("Nothing needs your review.", "Nada precisa da sua revisão.") }
    var clubPastReadReviewError: String { localized("Reviews could not be loaded.", "Não foi possível carregar as revisões.") }
    var clubPastReadReviewRetry: String { localized("Try again", "Tentar de novo") }
    var clubPastReadReviewRead: String { localized("I’ve read it", "Eu li") }
    var clubPastReadReviewNotRead: String { localized("Haven’t read it", "Ainda não li") }
    var clubPastReadReviewResolved: String { localized("Review saved", "Revisão salva") }
    var clubPastReadReviewDecisionFailed: String { localized("That review could not be saved. Try again.", "Não foi possível salvar essa revisão. Tente de novo.") }
    var clubNoBooksTitle: String { localized("No books here yet", "Nenhum livro por aqui ainda") }
    var clubNoBooks: String {
        localized(
            "The first book needs to be added before the club can read together.",
            "O primeiro livro precisa ser adicionado antes de o clube começar a ler junto."
        )
    }
    var clubBookDrawerOpenAction: String { localized("View books", "Ver livros") }
    var clubBookDrawerOpenHint: String {
        localized(
            "Opens every club book in a bottom drawer.",
            "Abre todos os livros do clube em uma gaveta inferior."
        )
    }

    // MARK: ClubBook management

    var clubBookArchiveAction: String { localized("Archive", "Arquivar") }
    var clubBookUnarchiveAction: String { localized("Make available", "Tornar disponível") }
    var clubBookDeleteAction: String { localized("Delete", "Excluir") }
    var clubBookArchiveConfirm: String { localized("Archive book", "Arquivar livro") }
    var clubBookDeleteConfirm: String { localized("Delete book", "Excluir livro") }
    func clubPastReadDeleteTitle(_ bookTitle: String, _ clubName: String) -> String {
        localized(
            "Remove “\(bookTitle)” from “\(clubName)” Past Reads?",
            "Remover “\(bookTitle)” das Leituras anteriores de “\(clubName)”?"
        )
    }
    func clubPastReadDeleteBody(_ clubName: String) -> String {
        localized(
            "This removes the club's Past Read entry and keeps your personal progress, notes, ratings, and reading history unchanged.",
            "Isso remove a entrada de Leituras anteriores do clube e mantém seu progresso, notas, avaliações e histórico pessoal de leitura."
        )
    }
    var clubBookArchiveProgress: String { localized("Archiving book", "Arquivando livro") }
    var clubBookUnarchiveProgress: String { localized("Making book available", "Tornando livro disponível") }
    var clubBookDeleteProgress: String { localized("Deleting book", "Excluindo livro") }
    var clubBookRefreshProgress: String { localized("Refreshing club", "Atualizando clube") }
    var clubBookRetry: String { localized("Try again", "Tentar de novo") }
    var clubBookRefreshAction: String { localized("Refresh club", "Atualizar clube") }
    var clubBookArchiveAlternative: String { localized("Archive book instead", "Arquivar livro em vez disso") }
    var clubBookStateUnavailable: String { localized("Book state unavailable", "Estado do livro indisponível") }
    var clubBookFinishAction: String { localized("Finish club book", "Finalizar livro do clube") }
    var clubBookGraceAction: String { localized("Give 7 more days", "Dar mais 7 dias") }
    var clubBookFinishConfirm: String { localized("Move book to Past Reads", "Mover livro para Leituras anteriores") }
    var clubBookFinishProgress: String { localized("Finishing club book", "Finalizando livro do clube") }
    var clubBookGraceProgress: String { localized("Adding 7 days", "Adicionando 7 dias") }
    var clubBookFinishBody: String {
        localized(
            "This ends the club's current reading and moves the book to Past Reads. Unresolved club readings become Not read; personal reading progress and notes stay unchanged.",
            "Isso encerra a leitura atual do clube e move o livro para Leituras anteriores. Leituras do clube sem resolução viram Não lido; o progresso e as notas pessoais permanecem iguais."
        )
    }
    var clubBookGraceBody: String {
        localized(
            "Readers who are still reading get seven more days. You can finish the book after everyone resolves or the grace ends.",
            "Quem ainda estiver lendo terá mais sete dias. Você poderá finalizar o livro quando todos resolverem ou quando o prazo acabar."
        )
    }
    var clubBookFinishedToast: String { localized("Book moved to Past Reads", "Livro movido para Leituras anteriores") }
    var clubBookGraceToast: String { localized("Seven days added", "Sete dias adicionados") }

    func clubBookManagementTitle(
        _ bookTitle: String,
        _ clubName: String,
        _ intent: ClubBookManagementIntent?
    ) -> String {
        switch intent {
        case .archive:
            return localized(
                "Archive “\(bookTitle)” from “\(clubName)”?",
                "Arquivar “\(bookTitle)” de “\(clubName)”?"
            )
        case .delete:
            return localized(
                "Delete “\(bookTitle)” from “\(clubName)”?",
                "Excluir “\(bookTitle)” de “\(clubName)”?"
            )
        case .unarchive:
            return localized(
                "Make “\(bookTitle)” available in “\(clubName)”",
                "Tornar “\(bookTitle)” disponível em “\(clubName)”"
            )
        case nil:
            return localized("Manage club book", "Gerenciar livro do clube")
        }
    }

    func clubBookManagementBody(
        _ bookTitle: String,
        _ clubName: String,
        _ intent: ClubBookManagementIntent?
    ) -> String {
        switch intent {
        case .archive:
            return localized(
                "\(bookTitle) will leave the club's available collection. New ClubReadings cannot start while it is archived; existing readings and history remain. You can make it available again if capacity allows.",
                "\(bookTitle) sairá da coleção disponível do clube. Novas ClubReadings não podem começar enquanto estiver arquivado; as leituras existentes e o histórico permanecem. Você pode torná-lo disponível de novo se houver capacidade."
            )
        case .delete:
            return localized(
                "This removes the ClubBook from \(clubName). Your personal book, ReadingRecord, pages, notes, ratings, and personal status stay unchanged.",
                "Isso remove o ClubBook de \(clubName). Seu livro pessoal, ReadingRecord, páginas, notas, avaliações e status pessoal permanecem iguais."
            )
        case .unarchive:
            return localized(
                "The book will return to the club's available collection when the server confirms it.",
                "O livro voltará para a coleção disponível do clube quando o servidor confirmar."
            )
        case nil:
            return localized(
                "Choose an action for this club book.",
                "Escolha uma ação para este livro do clube."
            )
        }
    }

    func clubBookManagementFacts(
        _ bookTitle: String,
        _ clubName: String,
        _ intent: ClubBookManagementIntent?
    ) -> [String] {
        switch intent {
        case .archive:
            return [
                localized(
                    "Existing ClubReadings and their history stay in \(clubName).",
                    "As ClubReadings existentes e seu histórico permanecem em \(clubName)."
                ),
                localized(
                    "Archiving is reversible when the club has an available slot.",
                    "Arquivar é reversível quando o clube tiver uma vaga disponível."
                )
            ]
        case .delete:
            return [
                localized(
                    "Only this club's ClubBook is removed.",
                    "Somente o ClubBook deste clube é removido."
                ),
                localized(
                    "Archive is the alternative when you want to keep the book and its history.",
                    "Arquivar é a alternativa quando você quer manter o livro e seu histórico."
                )
            ]
        case .unarchive:
            return [
                localized(
                    "The server's current capacity policy decides whether it can return.",
                    "A política de capacidade atual do servidor decide se ele pode voltar."
                )
            ]
        case nil:
            return []
        }
    }

    func clubBookManagementMenuAccessibility(
        _ bookTitle: String,
        _ state: ClubBookState
    ) -> String {
        localized(
            "Actions for \(bookTitle), \(clubBookManagementStateText(state))",
            "Ações para \(bookTitle), \(clubBookManagementStateText(state))"
        )
    }

    func clubBookManagementStateText(_ state: ClubBookState) -> String {
        switch state {
        case .available:
            return localized("available", "disponível")
        case .archived:
            return clubArchivedBook.lowercased()
        case .pastRead:
            return clubPastRead.lowercased()
        case .unknown:
            return clubBookStateUnavailable.lowercased()
        }
    }

    func clubBookArchiveAccessibility(_ bookTitle: String) -> String {
        localized(
            "Archive \(bookTitle). Available ClubReadings will stop; existing history stays.",
            "Arquivar \(bookTitle). Novas ClubReadings disponíveis serão impedidas; o histórico existente permanece."
        )
    }

    func clubBookInUseTitle(_ bookTitle: String) -> String {
        localized(
            "Keep “\(bookTitle)” because it has reading history",
            "Mantenha “\(bookTitle)” porque ele tem histórico de leitura"
        )
    }

    var clubBookInUseBody: String {
        localized(
            "This book has reading history in the club. Archive it to keep the history and prevent new club readings.",
            "Este livro tem histórico de leitura no clube. Arquive-o para preservar o histórico e impedir novas leituras no clube."
        )
    }

    func clubBookCapacity(available: Int, maximum: Int) -> String {
        localized(
            "Available capacity: \(available) of \(maximum).",
            "Capacidade disponível: \(available) de \(maximum)."
        )
    }

    func clubBookManagementFailure(
        _ failure: ClubBookManagementFailure,
        policy: ClubBookPolicy?
    ) -> String {
        switch failure {
        case .connectivity:
            return localized(
                "We couldn't confirm this action. Try again with the same request.",
                "Não foi possível confirmar esta ação. Tente de novo com a mesma solicitação."
            )
        case .refresh:
            return localized(
                "The server accepted the action, but the club could not refresh. Refresh before trying again.",
                "O servidor aceitou a ação, mas o clube não pôde ser atualizado. Atualize antes de tentar de novo."
            )
        case .inUse:
            return clubBookInUseBody
        case .limitReached:
            if let policy,
               let available = policy.availableClubBooks,
               let maximum = policy.maxAvailableClubBooks {
                return localized(
                    "The club has no available slot right now (\(available) of \(maximum) available). Refresh before trying again.",
                    "O clube não tem vaga disponível agora (\(available) de \(maximum) disponíveis). Atualize antes de tentar de novo."
                )
            }
            return localized(
                "The club has no available slot right now. Refresh to see the current capacity.",
                "O clube não tem vaga disponível agora. Atualize para ver a capacidade atual."
            )
        case .notAvailable:
            return localized(
                "This book is not available for that action. The club was refreshed.",
                "Este livro não está disponível para essa ação. O clube foi atualizado."
            )
        case .notFound:
            return localized(
                "This ClubBook no longer exists. The club was refreshed.",
                "Este ClubBook não existe mais. O clube foi atualizado."
            )
        case .clubClosed:
            return localized(
                "This club is closed, so its books cannot be changed.",
                "Este clube está fechado, então seus livros não podem ser alterados."
            )
        case .membershipNotActive, .forbidden:
            return localized(
                "Your club access changed. The available actions were updated.",
                "Seu acesso ao clube mudou. As ações disponíveis foram atualizadas."
            )
        case .idempotencyKeyReused:
            return localized(
                "This request ID was already used. Do not submit a new action from this screen.",
                "Este ID de solicitação já foi usado. Não envie uma nova ação por esta tela."
            )
        case .responseMismatch:
            return localized(
                "The server returned a different book. The club was not changed locally; refresh before trying again.",
                "O servidor retornou outro livro. O clube não foi alterado localmente; atualize antes de tentar de novo."
            )
        case .unknown:
            return localized(
                "The club book could not be changed safely. Refresh before trying again.",
                "Não foi possível alterar o livro do clube com segurança. Atualize antes de tentar de novo."
            )
        }
    }

    var clubBookArchivedToast: String { localized("Book archived", "Livro arquivado") }
    var clubBookUnarchivedToast: String { localized("Book is available again", "Livro disponível novamente") }
    var clubBookDeletedToast: String { localized("Book removed from club", "Livro removido do clube") }
    var clubImageLabel: String { localized("Club image", "Imagem do clube") }
    var clubImageAdd: String { localized("Add image", "Adicionar imagem") }
    var clubImageChange: String { localized("Change image", "Trocar imagem") }
    var clubImageRemove: String { localized("Remove image", "Remover imagem") }
    var clubImageFailed: String {
        localized("That image could not be used. Try another one.", "Não foi possível usar essa imagem. Tente outra.")
    }
    var clubImageTooLarge: String {
        localized("That image is too large. Choose an image up to 3 MB.", "Essa imagem é grande demais. Escolha uma imagem de até 3 MB.")
    }
    var clubCompetitionTitle: String { localized("Reading leaderboard", "Ranking de leitura") }
    var clubMoreActions: String { localized("Club actions", "Ações do clube") }
    var clubTransferOwnershipAction: String {
        localized("Transfer ownership", "Transferir propriedade")
    }
    var clubTransferOwnershipTitle: String {
        localized("Transfer club ownership", "Transferir propriedade do clube")
    }
    var clubTransferOwnershipSubtitle: String {
        localized(
            "Choose a member. The server will check whether the transfer is allowed.",
            "Escolha um integrante. O servidor verificará se a transferência é permitida."
        )
    }
    var clubTransferCandidatesTitle: String {
        localized("Choose a new owner", "Escolha a nova pessoa proprietária")
    }
    var clubTransferNoCandidates: String {
        localized(
            "No member is currently available for ownership transfer.",
            "Nenhum integrante está disponível para transferir a propriedade agora."
        )
    }
    var clubTransferSelectHint: String {
        localized(
            "Select a member to check the current transfer policy.",
            "Selecione um integrante para consultar a política atual de transferência."
        )
    }
    var clubTransferPreviewing: String {
        localized("Checking transfer eligibility", "Verificando se a transferência é permitida")
    }
    var clubTransferEligible: String {
        localized(
            "This member can become the club owner.",
            "Este integrante pode se tornar a pessoa proprietária do clube."
        )
    }
    var clubTransferIneligible: String {
        localized(
            "This transfer is not available right now.",
            "Esta transferência não está disponível agora."
        )
    }
    var clubTransferConfirm: String { localized("Confirm transfer", "Confirmar transferência") }
    var clubTransferCancel: String { localized("Cancel", "Cancelar") }
    var clubTransferRetry: String { localized("Try again", "Tentar de novo") }
    var clubTransferRefresh: String { localized("Refresh club", "Atualizar clube") }
    var clubTransferRefreshing: String { localized("Refreshing club", "Atualizando clube") }
    var clubTransferCommitProgress: String {
        localized("Transferring ownership", "Transferindo a propriedade")
    }
    var clubTransferSuccess: String {
        localized("Club ownership transferred", "Propriedade do clube transferida")
    }
    var clubTransferUnknownReason: String {
        localized(
            "The server did not provide a reason. Refresh before trying again.",
            "O servidor não informou o motivo. Atualize antes de tentar de novo."
        )
    }
    var clubTransferMembershipNotFound: String {
        localized(
            "That membership is no longer available. Refresh the club.",
            "Essa associação não está mais disponível. Atualize o clube."
        )
    }
    var clubTransferMembershipNotActive: String {
        localized(
            "That member is no longer active. Refresh the club.",
            "Esse integrante não está mais ativo. Atualize o clube."
        )
    }
    var clubTransferMembershipRoleConflict: String {
        localized(
            "The member's role changed. Refresh and preview again.",
            "A função do integrante mudou. Atualize e consulte novamente."
        )
    }
    func clubTransferPolicy(current: Int, after: Int, max: Int) -> String {
        localized(
            "Owned clubs: \(current) now, \(after) after transfer, \(max) maximum.",
            "Clubes próprios: \(current) agora, \(after) após a transferência, \(max) no máximo."
        )
    }
    func clubTransferRole(_ role: String) -> String {
        switch role {
        case "owner": return localized("Owner", "Proprietário")
        case "admin": return localized("Admin", "Admin")
        case "member": return localized("Member", "Integrante")
        default: return localized("Role unavailable", "Função indisponível")
        }
    }
    func clubTransferState(_ state: String) -> String {
        switch state {
        case "active": return localized("Active", "Ativo")
        case "blocked": return localized("Blocked", "Bloqueado")
        default: return localized("State unavailable", "Estado indisponível")
        }
    }
    func clubTransferEligibility(_ eligible: Bool?) -> String {
        switch eligible {
        case true:
            return localized("Eligible for preview", "Elegível para consulta")
        case false:
            return localized("Not eligible", "Não elegível")
        case nil:
            return localized("Eligibility not checked", "Elegibilidade não consultada")
        }
    }
    func clubTransferRejection(_ reason: OwnershipTransferRejectionReason?) -> String {
        guard let reason else { return clubTransferUnknownReason }
        switch reason {
        case .membershipNotFound: return clubTransferMembershipNotFound
        case .membershipNotActive: return clubTransferMembershipNotActive
        case .membershipRoleConflict: return clubTransferMembershipRoleConflict
        case .userClubLimitReached:
            return localized(
                "This transfer would exceed the owner's club limit.",
                "Esta transferência ultrapassaria o limite de clubes próprios."
            )
        case .unknown: return clubTransferUnknownReason
        }
    }
    func clubTransferConfirmationTitle(clubName: String, candidateName: String) -> String {
        localized(
            "Make \(candidateName) the owner of \(clubName)?",
            "Tornar \(candidateName) proprietário de \(clubName)?"
        )
    }
    func clubTransferConfirmationConsequences(
        clubName: String,
        candidateName: String
    ) -> [String] {
        [
            localized(
                "\(candidateName) becomes the owner of \(clubName) immediately.",
                "\(candidateName) se torna proprietário de \(clubName) imediatamente."
            ),
            localized(
                "You become an admin of the club.",
                "Você se torna admin do clube."
            ),
            localized(
                "Only the new owner can use owner-only actions.",
                "Somente a nova pessoa proprietária pode usar ações exclusivas de proprietário."
            ),
            localized(
                "You can leave this club only after the transfer succeeds.",
                "Você só poderá sair deste clube depois que a transferência for concluída."
            )
        ]
    }
    func clubTransferAccessibility(
        name: String,
        role: String,
        state: String,
        eligible: Bool?
    ) -> String {
        localized(
            "\(name), \(clubTransferRole(role)), \(clubTransferState(state)), \(clubTransferEligibility(eligible))",
            "\(name), \(clubTransferRole(role)), \(clubTransferState(state)), \(clubTransferEligibility(eligible))"
        )
    }
    func clubTransferFailure(_ failure: OwnershipTransferFailure) -> String {
        switch failure {
        case .connectivity:
            return localized(
                "We couldn't confirm the transfer. Retry with the same request.",
                "Não foi possível confirmar a transferência. Tente de novo com a mesma solicitação."
            )
        case .resultMismatch:
            return localized(
                "The server returned an unexpected transfer. Refresh the club.",
                "O servidor retornou uma transferência inesperada. Atualize o clube."
            )
        case .refresh:
            return localized(
                "The transfer was received, but the club could not refresh. Try again.",
                "A transferência foi recebida, mas o clube não pôde ser atualizado. Tente de novo."
            )
        case .implementation:
            return localized(
                "The transfer could not be completed. Refresh before trying again.",
                "Não foi possível concluir a transferência. Atualize antes de tentar de novo."
            )
        case let .semantic(code):
            switch code {
            case "USER_CLUB_LIMIT_REACHED":
                return localized(
                    "This transfer would exceed your club limit. Preview again after refreshing.",
                    "Esta transferência ultrapassaria seu limite de clubes. Atualize e consulte novamente."
                )
            case "MEMBERSHIP_NOT_FOUND":
                return clubTransferMembershipNotFound
            case "MEMBERSHIP_NOT_ACTIVE":
                return clubTransferMembershipNotActive
            case "MEMBERSHIP_ROLE_CONFLICT",
                 "OWNERSHIP_TRANSFER_REQUIRED",
                 "CLUB_OWNERSHIP_TRANSFER_REQUIRED",
                 "CLUB_CLOSED":
                return clubTransferMembershipRoleConflict
            case "FORBIDDEN":
                return localized(
                    "You no longer have permission to transfer this club. Refresh it.",
                    "Você não tem mais permissão para transferir este clube. Atualize-o."
                )
            case "IDEMPOTENCY_KEY_REUSED":
                return localized(
                    "This transfer request was already used. Do not submit it again.",
                    "Esta solicitação de transferência já foi usada. Não a envie novamente."
                )
            default:
                return localized(
                    "The server could not complete this transfer. Refresh before trying again.",
                    "O servidor não pôde concluir esta transferência. Atualize antes de tentar de novo."
                )
            }
        }
    }
    var clubLeaderboardAll: String { localized("All books", "Todos os livros") }
    var clubLeaderboardScope: String { localized("Leaderboard book", "Livro do ranking") }
    func clubLeaderboardRank(_ rank: Int) -> String {
        localized("Rank \(rank)", "Posição \(rank)")
    }
    var clubCompetitionEmpty: String {
        localized(
            "No club reading is active right now.",
            "Nenhuma leitura do clube está ativa agora."
        )
    }
    var clubStartReading: String { localized("Start reading", "Começar a ler") }
    var clubReadAgain: String { localized("Read again", "Ler de novo") }
    var clubReadingNow: String { localized("Reading now", "Lendo agora") }
    /// A club reading the server has left open while its *reading record* is paused —
    /// which is what happens to every other club book the moment the reader starts one.
    var clubReadingPaused: String { localized("Paused", "Pausado") }
    var clubOpenBookHint: String { localized("Opens your notes and progress", "Abre suas notas e seu progresso") }
    var clubMostReaders: String { localized("Most active", "Mais ativo") }
    var clubBookNotStarted: String { localized("Not started", "Ainda não começou") }
    func clubReadingNowCount(_ count: Int) -> String {
        if count == 1 {
            return localized("1 reader now", "1 pessoa lendo agora")
        }
        return localized("\(count) readers now", "\(count) pessoas lendo agora")
    }
    var clubReadingFinished: String { localized("Finished", "Concluído") }
    var clubBookFinished: String { localized("Book finished", "Livro concluído") }
    var clubPastRead: String { localized("Read", "Lidos") }
    var clubArchivedBook: String { localized("Archived", "Arquivado") }
    func clubPagesLeft(_ pages: Int) -> String {
        localized("\(pages) pages left", "Faltam \(pages) páginas")
    }
    var clubReadingsTitle: String { localized("Reading history", "Histórico de leitura") }
    var clubNoReadings: String { localized("No shared reading yet.", "Nenhuma leitura compartilhada ainda.") }
    var clubStatsMembers: String { localized("Members", "Membros") }
    var clubStatsBooks: String { localized("Books", "Livros") }
    var clubStatsPages: String { localized("Pages", "Páginas") }
    var clubStatsDays: String { localized("Days", "Dias") }
    var clubStatsOpensMembers: String { localized("Opens the member list", "Abre a lista de integrantes") }
    var clubStatsOpensBooks: String { localized("Opens the club's books", "Abre os livros do clube") }
    var clubSettingsAction: String { localized("Club settings", "Configurações do clube") }
    var clubSettingsTitle: String { localized("Club settings", "Configurações do clube") }
    var clubSettingsSave: String { localized("Save changes", "Salvar alterações") }
    var clubSettingsSaved: String { localized("Club settings saved", "Configurações salvas") }
    var clubSettingsFailed: String {
        localized("Those changes could not be saved. Try again.", "Não foi possível salvar essas alterações. Tente de novo.")
    }
    var clubSettingsNameLabel: String { localized("Club name", "Nome do clube") }
    var clubSettingsDescriptionLabel: String { localized("Description", "Descrição") }
    var clubSettingsDescriptionPlaceholder: String { localized("What are you reading together?", "O que vocês estão lendo juntos?") }
    var clubReadingSetupTitle: String { localized("Start this book", "Começar este livro") }
    var clubReadingSetupImportSubtitle: String {
        localized(
            "Choose an existing reading to bring into the club, or start a new one.",
            "Escolha uma leitura existente para levar ao clube ou comece uma nova."
        )
    }
    var clubReadingSetupFreshSubtitle: String {
        localized(
            "Start a new reading in the club.",
            "Comece uma leitura nova no clube."
        )
    }
    var clubStartFresh: String { localized("Start a new reading", "Começar uma leitura nova") }
    var clubUseCurrentReading: String { localized("Use current reading", "Usar leitura atual") }
    var clubReadingStartedToast: String { localized("Reading started", "Leitura iniciada") }
    var clubBookAddedToast: String { localized("Book added to the club", "Livro adicionado ao clube") }
    var clubReadingSetupFailed: String {
        localized("This book could not be added to your reading. Try again.", "Não foi possível adicionar este livro à sua leitura. Tente de novo.")
    }
    var clubDeleteAction: String { localized("Delete club", "Excluir clube") }
    var clubDeleteTitle: String { localized("Delete this club?", "Excluir este clube?") }
    var clubDeleteBody: String {
        localized(
            "This permanently removes the club and its shared reading activity.",
            "Isso remove permanentemente o clube e sua atividade de leitura compartilhada."
        )
    }
    var clubDeleteUnavailable: String {
        localized(
            "Deletion is not available for this club yet. Finish the required club changes first.",
            "A exclusão ainda não está disponível para este clube. Conclua as mudanças necessárias primeiro."
        )
    }
    var clubDeleteFailed: String {
        localized("This club could not be deleted. Review the club requirements and try again.", "Não foi possível excluir este clube. Revise os requisitos do clube e tente de novo.")
    }
    var clubMemberActions: String { localized("Member actions", "Ações do integrante") }
    var clubPromoteMember: String { localized("Promote to admin", "Promover a admin") }
    var clubDemoteMember: String { localized("Demote to member", "Rebaixar a integrante") }
    var clubMemberPromotedToast: String { localized("Now an admin", "Agora é admin") }
    var clubMemberDemotedToast: String { localized("Now a member", "Agora é integrante") }
    var clubMemberRemovedToast: String { localized("Member removed", "Integrante removido") }
    var clubRemoveMember: String { localized("Remove member", "Remover integrante") }
    var clubRemoveMemberTitle: String { localized("Remove this member?", "Remover este integrante?") }
    var clubRemoveMemberBody: String {
        localized("Their club reading activity will be removed from this club.", "A atividade de leitura deste integrante será removida deste clube.")
    }
    var clubBlockMember: String { localized("Block member", "Bloquear integrante") }
    var clubUnblockMember: String { localized("Unblock member", "Desbloquear integrante") }
    var clubBlockMemberTitle: String { localized("Block this member?", "Bloquear este integrante?") }
    var clubBlockMemberBody: String {
        localized(
            "They stay on the roster, but their club readings close and any invite they sent stops working. You can unblock them later.",
            "Continua na lista de integrantes, mas as leituras no clube são encerradas e os convites enviados param de funcionar. Você pode desbloquear depois."
        )
    }
    var clubMemberBlockedToast: String { localized("Member blocked", "Integrante bloqueado") }
    var clubMemberUnblockedToast: String { localized("Member unblocked", "Integrante desbloqueado") }
    var clubMemberActionFailed: String {
        localized("That member change could not be saved. Try again.", "Não foi possível salvar essa mudança de integrante. Tente de novo.")
    }
    var clubInviteAction: String { localized("Invite", "Convidar") }
    var clubInviteTitle: String { localized("Invite someone", "Convidar alguém") }
    var clubInviteSubtitle: String {
        localized(
            "Create a one-time invite for this club. It expires in seven days.",
            "Crie um convite de uso único para este clube. Ele expira em sete dias."
        )
    }
    var clubInviteCreate: String { localized("Create invite", "Criar convite") }
    var clubInviteCreating: String { localized("Creating invite", "Criando convite") }
    var clubInviteShare: String { localized("Share invite", "Compartilhar convite") }
    func clubInviteShareSubject(_ clubName: String) -> String {
        localized("Bookclub invite for \(clubName)", "Convite do Bookclub para \(clubName)")
    }
    func clubInviteShareMessage(_ clubName: String) -> String {
        localized(
            "Join \(clubName) on Bookclub.",
            "Entre em \(clubName) no Bookclub."
        )
    }
    var clubInviteLinkLabel: String { localized("Invite link", "Link do convite") }
    var clubInviteLinkBody: String {
        localized(
            "Share this link with the person you want to invite. It can be used once.",
            "Compartilhe este link com a pessoa que você quer convidar. Ele pode ser usado uma vez."
        )
    }
    var clubInviteTokenLabel: String { localized("Invite token", "Token do convite") }
    var clubInviteTokenBody: String {
        localized(
            "Share this token with the person you want to invite. It can be used once.",
            "Compartilhe este token com a pessoa que você quer convidar. Ele pode ser usado uma vez."
        )
    }
    var clubInviteReady: String {
        localized("Your invite is ready.", "Seu convite está pronto.")
    }
    var clubInviteFailed: String {
        localized("We couldn't create an invite. Check your connection and try again.", "Não foi possível criar um convite. Confira sua conexão e tente de novo.")
    }
    var clubInvitationsAction: String { localized("Invitations", "Convites") }
    var clubInvitationsTitle: String { localized("Invitations", "Convites") }
    var clubInvitationsEmptyTitle: String { localized("No invitations yet.", "Nenhum convite ainda.") }
    var clubInvitationsEmptyBody: String {
        localized(
            "Create an invite to bring someone into this club.",
            "Crie um convite para trazer alguém para este clube."
        )
    }
    var clubInvitationsLoading: String { localized("Loading invitations", "Carregando convites") }
    var clubInvitationsCreatedLabel: String { localized("Created", "Criado") }
    var clubInvitationsExpiresLabel: String { localized("Expires", "Expira") }
    func clubInvitationCreated(_ date: String) -> String {
        localized("Created \(date)", "Criado em \(date)")
    }
    func clubInvitationExpires(_ date: String) -> String {
        localized("Expires \(date)", "Expira em \(date)")
    }
    var clubInvitationDateUnavailable: String { localized("Date unavailable", "Data indisponível") }
    var clubInvitationStatusOpen: String { localized("Open", "Aberto") }
    var clubInvitationStatusAccepted: String { localized("Accepted", "Aceito") }
    var clubInvitationStatusRevoked: String { localized("Revoked", "Revogado") }
    var clubInvitationStatusCapacityRejected: String {
        localized("Capacity rejected", "Recusado por lotação")
    }
    var clubInvitationStatusCreatorBlocked: String {
        localized("Creator blocked", "Criador bloqueado")
    }
    var clubInvitationStatusExpired: String { localized("Expired", "Expirado") }
    var clubInvitationStatusUnavailable: String {
        localized("Status unavailable", "Status indisponível")
    }
    var clubInvitationStatusAcceptedExplanation: String {
        localized("This invite was used.", "Este convite foi usado.")
    }
    var clubInvitationStatusRevokedExplanation: String {
        localized("This invite no longer works.", "Este convite não funciona mais.")
    }
    var clubInvitationStatusCapacityRejectedExplanation: String {
        localized("The club had no open seat when it was used.", "O clube não tinha vaga quando ele foi usado.")
    }
    var clubInvitationStatusCreatorBlockedExplanation: String {
        localized("The creator was blocked, so this invite stopped working.", "O criador foi bloqueado, então este convite parou de funcionar.")
    }
    var clubInvitationStatusExpiredExplanation: String {
        localized("This invite passed its expiry date.", "Este convite passou da data de validade.")
    }
    var clubInvitationRevokeAction: String { localized("Revoke invite", "Revogar convite") }
    func clubInvitationRevokeTitle(_ createdDate: String) -> String {
        localized("Revoke the invite from \(createdDate)?", "Revogar o convite de \(createdDate)?")
    }
    var clubInvitationRevokeBody: String {
        localized(
            "The existing link will stop working and cannot be restored.",
            "O link existente vai parar de funcionar e não poderá ser restaurado."
        )
    }
    var clubInvitationRevokeConfirm: String { localized("Revoke", "Revogar") }
    var clubInvitationRevokedToast: String { localized("Invite revoked", "Convite revogado") }
    var clubInvitationsInitialFailed: String {
        localized("Invitations could not be loaded. Try again.", "Não foi possível carregar os convites. Tente de novo.")
    }
    var clubInvitationsInitialFailureBody: String {
        localized("Check your connection and try again.", "Confira sua conexão e tente de novo.")
    }
    var clubInvitationsRefreshFailed: String {
        localized("The list could not be refreshed. Your invitations are still here.", "Não foi possível atualizar a lista. Seus convites continuam aqui.")
    }
    var clubInvitationsRefreshFailedTitle: String {
        localized("Invitations could not be refreshed.", "Não foi possível atualizar os convites.")
    }
    var clubInvitationsLostAccess: String {
        localized("You no longer have access to invitation management.", "Você não tem mais acesso ao gerenciamento de convites.")
    }
    var clubInvitationNoLongerAvailable: String {
        localized("That invite is no longer available. The list was refreshed.", "Esse convite não está mais disponível. A lista foi atualizada.")
    }
    var clubInvitationExpiredNotice: String {
        localized("That invite expired. The list was refreshed.", "Esse convite expirou. A lista foi atualizada.")
    }
    var clubInvitationAlreadyRevokedNotice: String {
        localized("That invite was already revoked. The list was refreshed.", "Esse convite já foi revogado. A lista foi atualizada.")
    }
    var clubInvitationAlreadyAcceptedNotice: String {
        localized("That invite was already used. The list was refreshed.", "Esse convite já foi usado. A lista foi atualizada.")
    }
    var clubInvitationConflictNotice: String {
        localized("The club changed while you were revoking this invite. The list was refreshed.", "O clube mudou enquanto você revogava este convite. A lista foi atualizada.")
    }
    var clubInvitationRevokeFailed: String {
        localized("The invite could not be revoked. Try again or cancel.", "Não foi possível revogar o convite. Tente de novo ou cancele.")
    }
    var clubInvitationRetry: String { localized("Try again", "Tentar de novo") }
    var clubInvitationIdempotencyFailed: String {
        localized("This revoke could not be safely retried. Cancel and start again.", "Não foi possível repetir esta revogação com segurança. Cancele e comece de novo.")
    }
    var clubsCreateAccessibility: String { localized("Create a club", "Criar um clube") }
    var clubsEnterAccessibility: String { localized("Enter a club", "Entrar em um clube") }
    var clubEnterTitle: String { localized("Enter a club", "Entrar em um clube") }
    var clubEnterSubtitle: String {
        localized(
            "Paste the invite token someone shared with you.",
            "Cole o token do convite que alguém compartilhou com você."
        )
    }
    var clubEnterTokenLabel: String { localized("Invite token", "Token do convite") }
    var clubEnterTokenPlaceholder: String { localized("Paste your token", "Cole seu token") }
    var clubEnterAction: String { localized("Enter club", "Entrar no clube") }
    var clubInviteJoinAction: String { localized("Join club", "Entrar no clube") }
    var clubInviteJoinBody: String {
        localized(
            "Joining creates a membership in this club. Confirm when you are ready.",
            "Ao entrar, você cria uma participação neste clube. Confirme quando estiver pronto."
        )
    }
    var clubEntering: String { localized("Entering club", "Entrando no clube") }
    var clubEnteredNotice: String { localized("You joined the club.", "Você entrou no clube.") }
    func clubEnterFailed(
        code: String?,
        category: InvitationFailureCategory = .deterministic
    ) -> String {
        switch code {
        case "INVITATION_EXPIRED", "TOKEN_EXPIRED":
            return localized("This invite has expired. Ask for a new one.", "Este convite expirou. Peça um novo.")
        case "INVITATION_REVOKED":
            return localized("The sender revoked this invite. Ask for a new one.", "Quem enviou revogou este convite. Peça um novo.")
        case "INVITATION_ALREADY_ACCEPTED":
            return localized("This invite has already been used. Ask for a new one.", "Este convite já foi usado. Peça um novo.")
        case "MEMBERSHIP_ALREADY_EXISTS":
            return localized("You are already in this club.", "Você já está neste clube.")
        case "INVITATION_NOT_FOUND", "INVALID_TOKEN":
            return localized("This invite link is invalid. Ask for a new one.", "Este link de convite é inválido. Peça um novo.")
        case "CLUB_CAPACITY_REACHED":
            return localized("This club has no open seat right now.", "Este clube não tem vaga agora.")
        case "CLUB_CLOSED":
            return localized("This club is closed. Ask an owner to reopen it.", "Este clube está fechado. Peça ao proprietário para reabri-lo.")
        case "USER_CLUB_LIMIT_REACHED":
            return localized("You have reached your club limit. Leave a club and try again.", "Você atingiu o limite de clubes. Saia de um clube e tente de novo.")
        case "UNAUTHORIZED_AFTER_HANDOFF":
            return localized("We couldn't confirm your session. Close this invite and try again.", "Não foi possível confirmar sua sessão. Feche este convite e tente de novo.")
        case "UNAUTHORIZED":
            return localized("Your session ended. Sign in and try the invite again.", "Sua sessão terminou. Entre na conta e tente o convite novamente.")
        default:
            switch category {
            case .connectivity:
                return localized(
                    "Check your connection and try the invite again.",
                    "Confira sua conexão e tente o convite novamente."
                )
            case .unexpectedResponse:
                return localized(
                    "We couldn't understand the server response. Try again later.",
                    "Não foi possível entender a resposta do servidor. Tente novamente mais tarde."
                )
            case .deterministic, .unauthorized:
                return localized(
                    "That invite could not be used. Check the token and try again.",
                    "Não foi possível usar esse convite. Confira o token e tente de novo."
                )
            }
        }
    }
    var clubReading: String { localized("Reading", "Lendo") }
    var clubReadingRead: String { localized("Read", "Lido") }
    var clubReadingAbandoned: String { localized("Dropped", "Abandonado") }
    var clubReadingWithdrawn: String { localized("Withdrawn", "Retirado") }
    var clubReadingUnavailable: String {
        localized("Reading status unavailable", "Status da leitura indisponível")
    }
    func clubReadingOutcome(_ outcome: String?) -> String {
        switch outcome {
        case nil: return clubReading
        case "read": return clubReadingRead
        case "abandoned": return clubReadingAbandoned
        case "withdrawn": return clubReadingWithdrawn
        default: return clubReadingUnavailable
        }
    }

    // MARK: ClubReading withdrawal

    var clubRemoveReadingAction: String {
        localized("Remove reading from club", "Retirar leitura do clube")
    }
    func clubRemoveReadingAccessibility(_ bookTitle: String) -> String {
        localized(
            "Remove \(bookTitle) reading from the club",
            "Retirar a leitura de \(bookTitle) do clube"
        )
    }
    var clubRemoveReadingHint: String {
        localized(
            "Opens a confirmation. Your personal reading stays unchanged.",
            "Abre uma confirmação. Sua leitura pessoal permanece igual."
        )
    }
    func clubRemoveReadingTitle(_ bookTitle: String, _ clubName: String) -> String {
        localized(
            "Remove the reading of “\(bookTitle)” from “\(clubName)”?",
            "Retirar a leitura de “\(bookTitle)” do clube “\(clubName)”?"
        )
    }
    func clubRemoveReadingBody(_ bookTitle: String, _ clubName: String) -> String {
        localized(
            "This stops \(bookTitle) from participating in \(clubName). Its Club progress is frozen and marked withdrawn. Your personal book, ReadingRecord, page, notes, rating, and personal status stay unchanged. This does not mark the personal book as abandoned.",
            "Isso tira \(bookTitle) da participação em \(clubName). O progresso do clube fica congelado e marcado como retirado. Seu livro pessoal, ReadingRecord, página, notas, avaliação e status pessoal permanecem iguais. Isso não marca o livro pessoal como abandonado."
        )
    }
    func clubRemoveReadingFacts(_ bookTitle: String, _ clubName: String) -> [String] {
        [
            localized(
                "Only the Club participation for \(bookTitle) in \(clubName) changes.",
                "Somente a participação de \(bookTitle) em \(clubName) muda."
            ),
            localized(
                "Your personal library and ReadingRecord remain available.",
                "Sua biblioteca pessoal e o ReadingRecord continuam disponíveis."
            )
        ]
    }
    var clubRemoveReadingConfirm: String {
        localized("Remove reading", "Retirar leitura")
    }
    var clubRemoveReadingInProgress: String {
        localized("Removing reading", "Retirando leitura")
    }
    var clubRemoveReadingRefreshing: String {
        localized("Refreshing club", "Atualizando clube")
    }
    var clubRemoveReadingRetry: String {
        localized("Try again", "Tentar de novo")
    }
    var clubRemoveReadingRefresh: String {
        localized("Refresh club", "Atualizar clube")
    }
    var clubRemoveReadingConnectivityFailed: String {
        localized(
            "We couldn't reach the club. Try again with the same reading.",
            "Não foi possível acessar o clube. Tente de novo com a mesma leitura."
        )
    }
    var clubRemoveReadingRefreshFailed: String {
        localized(
            "The reading was updated, but the club could not refresh. Try again.",
            "A leitura foi atualizada, mas o clube não pôde ser atualizado. Tente de novo."
        )
    }
    var clubRemoveReadingNotActive: String {
        localized(
            "This ClubReading is already resolved. The club was refreshed.",
            "Esta ClubReading já foi encerrada. O clube foi atualizado."
        )
    }
    var clubRemoveReadingNotFound: String {
        localized(
            "This ClubReading no longer exists. The club was refreshed.",
            "Esta ClubReading não existe mais. O clube foi atualizado."
        )
    }
    var clubRemoveReadingClubClosed: String {
        localized(
            "This club is closed. Its readings were updated.",
            "Este clube está fechado. As leituras foram atualizadas."
        )
    }
    var clubRemoveReadingMembershipInactive: String {
        localized(
            "Your club access changed. The reading action was removed.",
            "Seu acesso ao clube mudou. A ação da leitura foi removida."
        )
    }
    var clubRemoveReadingForbidden: String {
        localized(
            "You can no longer change this ClubReading. The club was refreshed.",
            "Você não pode mais alterar esta ClubReading. O clube foi atualizado."
        )
    }
    var clubRemoveReadingIdempotencyFailed: String {
        localized(
            "This reading could not be safely removed. Cancel and start again.",
            "Não foi possível retirar esta leitura com segurança. Cancele e comece de novo."
        )
    }
    var clubRemoveReadingUnknown: String {
        localized(
            "The reading could not be removed. The club was refreshed; try again later.",
            "Não foi possível retirar a leitura. O clube foi atualizado; tente mais tarde."
        )
    }
    var clubRemoveReadingSuccess: String {
        localized("Reading removed from club", "Leitura retirada do clube")
    }
    var clubRemoveReadingConverged: String {
        localized("Club reading updated", "Leitura do clube atualizada")
    }
    func clubPages(_ pages: Int) -> String {
        localized("\(pages) pages", "\(pages) páginas")
    }
    func clubMemberRole(_ role: String) -> String {
        switch role {
        case "owner": return localized("Owner", "Dono")
        case "admin": return localized("Admin", "Admin")
        default: return localized("Member", "Integrante")
        }
    }
    /// The club's side of one book: member ratings/progress from `shared` plus every
    /// Club-authorized annotation from its paginated annotations projection. The reader's
    /// rating is still local because the shared metadata omits it.
    var clubVaultTitle: String { localized("Notes", "Anotações") }
    var clubVaultOpenHint: String {
        localized(
            "Opens what the club said about this book",
            "Abre o que o clube disse sobre este livro"
        )
    }
    var clubVaultLoading: String { localized("Loading notes", "Carregando anotações") }
    var clubVaultVerdictTitle: String { localized("What the club said", "O que o clube disse") }
    var clubVaultOutOfFive: String { localized("out of 5", "de 5") }
    var clubVaultUnrated: String { localized("No stars yet", "Sem estrelas ainda") }
    func clubVaultVerdicts(_ count: Int) -> String {
        count == 1
            ? localized("1 verdict", "1 veredito")
            : localized("\(count) verdicts", "\(count) vereditos")
    }
    var clubVaultYourNotes: String { localized("Your notes", "Suas notas") }
    var clubVaultAddNote: String { localized("Add note", "Adicionar nota") }
    var clubVaultAddReview: String { localized("Add review", "Adicionar resenha") }
    var clubVaultReviewUpdated: String { localized("Review updated", "Resenha atualizada") }
    var clubVaultReviewsEmptyTitle: String { localized("No reviews yet", "Ainda não há resenhas") }
    var clubVaultReviewsEmptyBody: String {
        localized(
            "Be the first to say how this book landed.",
            "Seja o primeiro a dizer como este livro te atingiu."
        )
    }
    var clubVaultPersonalRatingTitle: String { localized("Your rating", "Sua avaliação") }
    var clubVaultPersonalEditBody: String {
        localized(
            "Add this book to your library to rate it or add notes.",
            "Adicione este livro à biblioteca para avaliá-lo ou adicionar anotações."
        )
    }
    var clubVaultOpenLibrary: String { localized("Open in library", "Abrir na biblioteca") }
    var clubVaultAddToLibrary: String { localized("Add to library", "Adicionar à biblioteca") }
    var clubVaultAddingToLibrary: String { localized("Adding to library", "Adicionando à biblioteca") }
    var clubVaultNotesOnly: String { localized("Notes, no stars", "Anotações, sem estrelas") }
    var clubVaultStillReading: String { localized("Still reading", "Ainda lendo") }
    var clubVaultNotesRestrictedNotice: String {
        localized("Shared notes are unavailable.", "As anotações compartilhadas estão indisponíveis.")
    }
    var clubVaultEmptyTitle: String { localized("No shared notes yet", "Ainda não há anotações compartilhadas") }
    var clubVaultEmptyBody: String {
        localized(
            "Notes from this club appear here.",
            "As anotações deste clube aparecem aqui."
        )
    }
    /// The spread rail says how many readers landed on each rung. The bars carry that
    /// visually; this is the same fact for VoiceOver, which cannot read a bar's height.
    func clubVaultStarCount(_ star: Int, _ count: Int) -> String {
        count == 1
            ? localized("1 reader gave it \(star)", "1 leitor deu \(star)")
            : localized("\(count) readers gave it \(star)", "\(count) leitores deram \(star)")
    }
    func clubVaultRatingValue(_ name: String, _ rating: Double) -> String {
        localized(
            "\(name) gave it \(rating.formatted()) out of 5",
            "\(name) deu \(rating.formatted()) de 5"
        )
    }
    /// One dry line about where the club landed. The spread is what makes it worth
    /// saying: a club that agrees and a club that has split are two different pieces of
    /// news, and neither is arithmetic the reader should have to do themselves.
    func clubVaultMood(count: Int, average: Double, spread: Double) -> String {
        if count == 0 {
            return localized(
                "The notes are in. Nobody has committed to a number.",
                "As anotações chegaram. Ninguém se comprometeu com uma nota."
            )
        }
        if count == 1 {
            return localized(
                "One verdict. It counts double until somebody disagrees.",
                "Um veredito. Vale em dobro até alguém discordar."
            )
        }
        if spread == 0 {
            return localized(
                "Everyone landed on the same number. Suspicious.",
                "Todo mundo chegou no mesmo número. Suspeito."
            )
        }
        if spread >= 2.5 {
            return localized(
                "This one split the club down the middle.",
                "Este livro dividiu o clube ao meio."
            )
        }
        if average >= 4.5 {
            return localized(
                "The club would defend this one in public.",
                "O clube defenderia este livro em público."
            )
        }
        if average >= 3.5 {
            return localized("The club approves, with notes.", "O clube aprova, com ressalvas.")
        }
        if average >= 2.5 {
            return localized(
                "The club is being polite about this one.",
                "O clube está sendo educado com este livro."
            )
        }
        return localized(
            "The club would like a word with whoever picked this.",
            "O clube quer uma conversa com quem escolheu este livro."
        )
    }
    var noClubsTitle: String { localized("No clubs yet", "Nenhum clube ainda") }
    var noClubsBody: String {
        localized(
            "A club is a few people reading the same book at the same pace. Start one and invite whoever you want in it.",
            "Um clube é um grupo lendo o mesmo livro no mesmo ritmo. Crie o seu e convide quem você quiser."
        )
    }
    var clubOwnerBadge: String { localized("You started it", "Você criou") }

    // MARK: Library

    var libraryTitle: String { localized("Library", "Biblioteca") }
    var libraryGridView: String { localized("Grid view", "Visualização em grade") }
    var libraryListView: String { localized("List view", "Visualização em lista") }
    var libraryFilterReading: String { localized("Reading", "Lendo") }
    var libraryFilterPaused: String { localized("Paused", "Pausados") }
    var libraryFilterOnTheGo: String { localized("On the go", "Em andamento") }
    var libraryFilterWantToRead: String { localized("Want to read", "Quero ler") }
    var libraryFilterFinished: String { localized("Finished", "Concluídos") }
    var libraryFilterAll: String { localized("All", "Todos") }
    var librarySortLabel: String { localized("Sort", "Ordenar") }
    var libraryQueryFilterLabel: String { localized("Filter", "Filtrar") }
    func libraryQueryFilterActive(_ count: Int) -> String {
        localized("Filters (\(count))", "Filtros (\(count))")
    }
    var selectedOption: String { localized("Selected", "Selecionado") }
    var unselectedOption: String { localized("Not selected", "Não selecionado") }
    var librarySortLatestActivity: String { localized("Latest activity", "Atividade recente") }
    var librarySortDateAdded: String { localized("Date added", "Adicionado em") }
    var librarySortTitleAZ: String { localized("Title A–Z", "Título A–Z") }
    var librarySortTitleZA: String { localized("Title Z–A", "Título Z–A") }
    var libraryGenreLabel: String { localized("Genre", "Gênero") }
    var libraryGenreAll: String { localized("All genres", "Todos os gêneros") }
    var libraryGenreUnknown: String { localized("Unknown", "Sem categoria") }
    var libraryDateLabel: String { localized("Date", "Data") }
    var libraryDateAll: String { localized("All dates", "Todas as datas") }
    var libraryDateYear: String { localized("Year", "Ano") }
    var libraryDateCustom: String { localized("Custom range", "Período personalizado") }
    var libraryDateStart: String { localized("Start", "Início") }
    var libraryDateEnd: String { localized("End", "Fim") }
    var libraryDateApply: String { localized("Apply", "Aplicar") }
    var libraryDateInvalid: String { localized("Choose an end date on or after the start date.", "Escolha um fim igual ou posterior ao início.") }
    var libraryCancel: String { localized("Cancel", "Cancelar") }
    var libraryEmptyTitle: String {
        localized("Your library is empty", "Sua biblioteca está vazia")
    }
    var libraryLoadFailedTitle: String {
        localized("Library unavailable", "Biblioteca indisponível")
    }
    var libraryEmptyBody: String {
        localized(
            "Every book you add lands here, with the page you're on and the notes you took.",
            "Todo livro que você adiciona fica aqui, com a página atual e as suas anotações."
        )
    }
    var libraryReadingEmptyTitle: String {
        localized("Your next chapter is waiting", "Seu próximo capítulo está esperando")
    }
    var libraryPausedEmptyTitle: String {
        localized("Nothing is on hold", "Nada está em espera")
    }
    var libraryOnTheGoEmptyTitle: String {
        localized("Nothing in progress", "Nada em andamento")
    }
    var libraryWantToReadEmptyTitle: String {
        localized("Make room for a maybe", "Abra espaço para um talvez")
    }
    var libraryFinishedEmptyTitle: String {
        localized("The finished pages will land here", "As páginas concluídas vão ficar aqui")
    }
    var libraryFilterEmptyBody: String {
        localized(
            "Search by title or author to add a book. When it belongs here, it will appear in this view.",
            "Busque por título ou autor para adicionar um livro. Quando ele combinar com esta visão, aparecerá aqui."
        )
    }
    var libraryFilterSearchAction: String {
        localized("Search for a book", "Buscar um livro")
    }
    var libraryQueryEmptyTitle: String {
        localized("No books match these filters", "Nenhum livro combina com estes filtros")
    }
    var libraryQueryEmptyBody: String {
        localized(
            "Try clearing the genre or date filters to see more of your library.",
            "Limpe os filtros de gênero ou data para ver mais da sua biblioteca."
        )
    }
    var libraryQueryClearFilters: String {
        localized("Clear filters", "Limpar filtros")
    }
    var libraryFinishedBadge: String { localized("Finished", "Concluído") }
    var libraryLoadFailed: String {
        localized(
            "Your library didn't load. Pull to try again.",
            "Sua biblioteca não carregou. Puxe para tentar de novo."
        )
    }
    var libraryRetry: String { localized("Try again", "Tentar de novo") }
    var homeLoading: String { localized("Loading your reading", "Carregando suas leituras") }
    var libraryLoading: String { localized("Loading library", "Carregando biblioteca") }
    var clubsLoading: String { localized("Loading clubs", "Carregando clubes") }
    var clubLoading: String { localized("Loading club", "Carregando clube") }

    // MARK: Library categories
    //
    // Google Books returns `volumeInfo.categories` as English BISAC subject paths —
    // "Juvenile Fiction / Fantasy & Magic" — and no request parameter localizes them:
    // `langRestrict` only decides which volumes come back, never the language of the
    // subject they are tagged with. So the vocabulary is authored here, one term per
    // member, and a path is localized term by term rather than enumerating every
    // combination the API can assemble. A term that is not in this list is shown
    // exactly as it arrived, so an unmapped subject is never hidden or renamed.
    //
    // A member name is `libraryCategory` plus its English term in Pascal case with the
    // punctuation dropped, which is also how Android derives the catalog key straight
    // from the raw API string. Renaming one silently unlocalizes it there.

    var libraryCategoryFiction: String { localized("Fiction", "Ficção") }
    var libraryCategoryNonfiction: String { localized("Nonfiction", "Não ficção") }
    var libraryCategoryJuvenileFiction: String { localized("Juvenile Fiction", "Ficção infantojuvenil") }
    var libraryCategoryJuvenileNonfiction: String { localized("Juvenile Nonfiction", "Não ficção infantojuvenil") }
    var libraryCategoryYoungAdultFiction: String { localized("Young Adult Fiction", "Ficção jovem adulto") }
    var libraryCategoryYoungAdultNonfiction: String { localized("Young Adult Nonfiction", "Não ficção jovem adulto") }
    var libraryCategoryGeneral: String { localized("General", "Geral") }
    var libraryCategoryBiographyAutobiography: String { localized("Biography & Autobiography", "Biografia e autobiografia") }
    var libraryCategoryHistory: String { localized("History", "História") }
    var libraryCategoryBusinessEconomics: String { localized("Business & Economics", "Negócios e economia") }
    var libraryCategoryComputers: String { localized("Computers", "Computação") }
    var libraryCategoryScience: String { localized("Science", "Ciência") }
    var libraryCategorySocialScience: String { localized("Social Science", "Ciências sociais") }
    var libraryCategoryPhilosophy: String { localized("Philosophy", "Filosofia") }
    var libraryCategoryPsychology: String { localized("Psychology", "Psicologia") }
    var libraryCategoryReligion: String { localized("Religion", "Religião") }
    var libraryCategorySelfHelp: String { localized("Self-Help", "Autoajuda") }
    var libraryCategoryHealthFitness: String { localized("Health & Fitness", "Saúde e bem-estar") }
    var libraryCategoryBodyMindSpirit: String { localized("Body, Mind & Spirit", "Corpo, mente e espírito") }
    var libraryCategoryPoetry: String { localized("Poetry", "Poesia") }
    var libraryCategoryDrama: String { localized("Drama", "Teatro") }
    var libraryCategoryLiteraryCriticism: String { localized("Literary Criticism", "Crítica literária") }
    var libraryCategoryLiteraryCollections: String { localized("Literary Collections", "Coletâneas literárias") }
    var libraryCategoryComicsGraphicNovels: String { localized("Comics & Graphic Novels", "Quadrinhos e graphic novels") }
    var libraryCategoryCooking: String { localized("Cooking", "Culinária") }
    var libraryCategoryTravel: String { localized("Travel", "Viagem") }
    var libraryCategoryArt: String { localized("Art", "Arte") }
    var libraryCategoryPhotography: String { localized("Photography", "Fotografia") }
    var libraryCategoryMusic: String { localized("Music", "Música") }
    var libraryCategoryPerformingArts: String { localized("Performing Arts", "Artes cênicas") }
    var libraryCategorySportsRecreation: String { localized("Sports & Recreation", "Esportes e lazer") }
    var libraryCategoryEducation: String { localized("Education", "Educação") }
    var libraryCategoryFamilyRelationships: String { localized("Family & Relationships", "Família e relacionamentos") }
    var libraryCategoryPoliticalScience: String { localized("Political Science", "Ciência política") }
    var libraryCategoryLaw: String { localized("Law", "Direito") }
    var libraryCategoryMedical: String { localized("Medical", "Medicina") }
    var libraryCategoryMathematics: String { localized("Mathematics", "Matemática") }
    var libraryCategoryTechnologyEngineering: String { localized("Technology & Engineering", "Tecnologia e engenharia") }
    var libraryCategoryNature: String { localized("Nature", "Natureza") }
    var libraryCategoryPets: String { localized("Pets", "Animais de estimação") }
    var libraryCategoryGardening: String { localized("Gardening", "Jardinagem") }
    var libraryCategoryCraftsHobbies: String { localized("Crafts & Hobbies", "Artesanato e hobbies") }
    var libraryCategoryHouseHome: String { localized("House & Home", "Casa e decoração") }
    var libraryCategoryAntiquesCollectibles: String { localized("Antiques & Collectibles", "Antiguidades e colecionáveis") }
    var libraryCategoryArchitecture: String { localized("Architecture", "Arquitetura") }
    var libraryCategoryDesign: String { localized("Design", "Design") }
    var libraryCategoryGamesActivities: String { localized("Games & Activities", "Jogos e atividades") }
    var libraryCategoryHumor: String { localized("Humor", "Humor") }
    var libraryCategoryLanguageArtsDisciplines: String { localized("Language Arts & Disciplines", "Linguagem e linguística") }
    var libraryCategoryForeignLanguageStudy: String { localized("Foreign Language Study", "Estudo de idiomas") }
    var libraryCategoryReference: String { localized("Reference", "Referência") }
    var libraryCategoryStudyAids: String { localized("Study Aids", "Material de estudo") }
    var libraryCategoryTransportation: String { localized("Transportation", "Transportes") }
    var libraryCategoryTrueCrime: String { localized("True Crime", "Crime real") }
    var libraryCategoryBibles: String { localized("Bibles", "Bíblias") }
    var libraryCategoryFantasy: String { localized("Fantasy", "Fantasia") }
    var libraryCategoryFantasyMagic: String { localized("Fantasy & Magic", "Fantasia e magia") }
    var libraryCategoryMagic: String { localized("Magic", "Magia") }
    var libraryCategoryScienceFiction: String { localized("Science Fiction", "Ficção científica") }
    var libraryCategoryMysteryDetective: String { localized("Mystery & Detective", "Mistério e policial") }
    var libraryCategoryThrillers: String { localized("Thrillers", "Thrillers") }
    var libraryCategorySuspense: String { localized("Suspense", "Suspense") }
    var libraryCategoryHorror: String { localized("Horror", "Terror") }
    var libraryCategoryRomance: String { localized("Romance", "Romance") }
    var libraryCategoryHistorical: String { localized("Historical", "Histórico") }
    var libraryCategoryActionAdventure: String { localized("Action & Adventure", "Ação e aventura") }
    var libraryCategoryAdventure: String { localized("Adventure", "Aventura") }
    var libraryCategoryClassics: String { localized("Classics", "Clássicos") }
    var libraryCategoryShortStories: String { localized("Short Stories", "Contos") }
    var libraryCategoryComingOfAge: String { localized("Coming of Age", "Amadurecimento") }
    var libraryCategoryDystopian: String { localized("Dystopian", "Distopia") }
    var libraryCategoryEpic: String { localized("Epic", "Épico") }
    var libraryCategoryContemporary: String { localized("Contemporary", "Contemporâneo") }
    var libraryCategoryParanormal: String { localized("Paranormal", "Paranormal") }
    var libraryCategorySuperhero: String { localized("Superhero", "Super-heróis") }
    var libraryCategoryManga: String { localized("Manga", "Mangá") }
    var libraryCategoryGraphicNovels: String { localized("Graphic Novels", "Graphic novels") }
    var libraryCategoryFriendship: String { localized("Friendship", "Amizade") }
    var libraryCategoryFamily: String { localized("Family", "Família") }
    var libraryCategoryAnimals: String { localized("Animals", "Animais") }
    var libraryCategoryMythology: String { localized("Mythology", "Mitologia") }
    var libraryCategoryLegendsMythsFables: String { localized("Legends, Myths, Fables", "Lendas, mitos e fábulas") }
    var libraryCategoryFairyTalesFolklore: String { localized("Fairy Tales & Folklore", "Contos de fadas e folclore") }
    var libraryCategorySchoolEducation: String { localized("School & Education", "Escola e educação") }
    var libraryCategorySocialThemes: String { localized("Social Themes", "Temas sociais") }
    var libraryCategoryEspionage: String { localized("Espionage", "Espionagem") }
    var libraryCategoryWarMilitary: String { localized("War & Military", "Guerra e militar") }
    var libraryCategoryWesterns: String { localized("Westerns", "Faroeste") }
    var libraryCategorySports: String { localized("Sports", "Esportes") }
    var libraryCategoryReligious: String { localized("Religious", "Religioso") }
    var libraryCategoryHumorousStories: String { localized("Humorous Stories", "Histórias de humor") }
    var libraryCategoryEssays: String { localized("Essays", "Ensaios") }
    var libraryCategoryAnthologies: String { localized("Anthologies", "Antologias") }
    var libraryCategoryDiariesJournals: String { localized("Diaries & Journals", "Diários") }
    var libraryCategoryLetters: String { localized("Letters", "Cartas") }
    var libraryCategoryBooksReading: String { localized("Books & Reading", "Livros e leitura") }

    /// One localized subject path. Terms keep the API's `/` separator, so a reader still
    /// sees where a genre sits inside its subject.
    func libraryCategoryLabel(for category: String) -> String {
        let terms = category
            .split(separator: "/", omittingEmptySubsequences: true)
            .map { segment -> String in
                let term = segment.trimmingCharacters(in: .whitespacesAndNewlines)
                return libraryCategoryTerm(term) ?? term
            }
            .filter { !$0.isEmpty }

        guard !terms.isEmpty else { return category }
        return terms.joined(separator: " / ")
    }

    /// Reads the members above and authors no copy of its own, so the generated copy
    /// catalog gains the terms and nothing else.
    private func libraryCategoryTerm(_ term: String) -> String? {
        switch term.lowercased().split(whereSeparator: { $0.isWhitespace }).joined(separator: " ") {
        case "fiction": return libraryCategoryFiction
        case "nonfiction": return libraryCategoryNonfiction
        case "juvenile fiction": return libraryCategoryJuvenileFiction
        case "juvenile nonfiction": return libraryCategoryJuvenileNonfiction
        case "young adult fiction": return libraryCategoryYoungAdultFiction
        case "young adult nonfiction": return libraryCategoryYoungAdultNonfiction
        case "general": return libraryCategoryGeneral
        case "biography & autobiography": return libraryCategoryBiographyAutobiography
        case "history": return libraryCategoryHistory
        case "business & economics": return libraryCategoryBusinessEconomics
        case "computers": return libraryCategoryComputers
        case "science": return libraryCategoryScience
        case "social science": return libraryCategorySocialScience
        case "philosophy": return libraryCategoryPhilosophy
        case "psychology": return libraryCategoryPsychology
        case "religion": return libraryCategoryReligion
        case "self-help": return libraryCategorySelfHelp
        case "health & fitness": return libraryCategoryHealthFitness
        case "body, mind & spirit": return libraryCategoryBodyMindSpirit
        case "poetry": return libraryCategoryPoetry
        case "drama": return libraryCategoryDrama
        case "literary criticism": return libraryCategoryLiteraryCriticism
        case "literary collections": return libraryCategoryLiteraryCollections
        case "comics & graphic novels": return libraryCategoryComicsGraphicNovels
        case "cooking": return libraryCategoryCooking
        case "travel": return libraryCategoryTravel
        case "art": return libraryCategoryArt
        case "photography": return libraryCategoryPhotography
        case "music": return libraryCategoryMusic
        case "performing arts": return libraryCategoryPerformingArts
        case "sports & recreation": return libraryCategorySportsRecreation
        case "education": return libraryCategoryEducation
        case "family & relationships": return libraryCategoryFamilyRelationships
        case "political science": return libraryCategoryPoliticalScience
        case "law": return libraryCategoryLaw
        case "medical": return libraryCategoryMedical
        case "mathematics": return libraryCategoryMathematics
        case "technology & engineering": return libraryCategoryTechnologyEngineering
        case "nature": return libraryCategoryNature
        case "pets": return libraryCategoryPets
        case "gardening": return libraryCategoryGardening
        case "crafts & hobbies": return libraryCategoryCraftsHobbies
        case "house & home": return libraryCategoryHouseHome
        case "antiques & collectibles": return libraryCategoryAntiquesCollectibles
        case "architecture": return libraryCategoryArchitecture
        case "design": return libraryCategoryDesign
        case "games & activities": return libraryCategoryGamesActivities
        case "humor": return libraryCategoryHumor
        case "language arts & disciplines": return libraryCategoryLanguageArtsDisciplines
        case "foreign language study": return libraryCategoryForeignLanguageStudy
        case "reference": return libraryCategoryReference
        case "study aids": return libraryCategoryStudyAids
        case "transportation": return libraryCategoryTransportation
        case "true crime": return libraryCategoryTrueCrime
        case "bibles": return libraryCategoryBibles
        case "fantasy": return libraryCategoryFantasy
        case "fantasy & magic": return libraryCategoryFantasyMagic
        case "magic": return libraryCategoryMagic
        case "science fiction": return libraryCategoryScienceFiction
        case "mystery & detective": return libraryCategoryMysteryDetective
        case "thrillers": return libraryCategoryThrillers
        case "suspense": return libraryCategorySuspense
        case "horror": return libraryCategoryHorror
        case "romance": return libraryCategoryRomance
        case "historical": return libraryCategoryHistorical
        case "action & adventure": return libraryCategoryActionAdventure
        case "adventure": return libraryCategoryAdventure
        case "classics": return libraryCategoryClassics
        case "short stories": return libraryCategoryShortStories
        case "coming of age": return libraryCategoryComingOfAge
        case "dystopian": return libraryCategoryDystopian
        case "epic": return libraryCategoryEpic
        case "contemporary": return libraryCategoryContemporary
        case "paranormal": return libraryCategoryParanormal
        case "superhero": return libraryCategorySuperhero
        case "manga": return libraryCategoryManga
        case "graphic novels": return libraryCategoryGraphicNovels
        case "friendship": return libraryCategoryFriendship
        case "family": return libraryCategoryFamily
        case "animals": return libraryCategoryAnimals
        case "mythology": return libraryCategoryMythology
        case "legends, myths, fables": return libraryCategoryLegendsMythsFables
        case "fairy tales & folklore": return libraryCategoryFairyTalesFolklore
        case "school & education": return libraryCategorySchoolEducation
        case "social themes": return libraryCategorySocialThemes
        case "espionage": return libraryCategoryEspionage
        case "war & military": return libraryCategoryWarMilitary
        case "westerns": return libraryCategoryWesterns
        case "sports": return libraryCategorySports
        case "religious": return libraryCategoryReligious
        case "humorous stories": return libraryCategoryHumorousStories
        case "essays": return libraryCategoryEssays
        case "anthologies": return libraryCategoryAnthologies
        case "diaries & journals": return libraryCategoryDiariesJournals
        case "letters": return libraryCategoryLetters
        case "books & reading": return libraryCategoryBooksReading
        default: return nil
        }
    }

    // MARK: Book

    var bookUpdatePrompt: String { localized("Where did you stop?", "Onde você parou?") }
    var bookStartPrompt: String { localized("Start reading", "Começar a ler") }
    var bookSavePage: String { localized("Save", "Salvar") }
    var bookFinishAction: String { localized("I finished it", "Terminei") }
    var bookFinishedTitle: String { localized("Reading complete", "Leitura concluída") }
    var bookImportedReadingPendingTitle: String { localized("Imported reading needs confirmation", "Leitura importada precisa de confirmação") }
    var bookImportedReadingPendingBody: String { localized("This completion came from a Club past read. Confirm it to keep it in your personal history.", "Esta conclusão veio de uma leitura anterior do clube. Confirme para mantê-la no seu histórico pessoal.") }
    var bookConfirmImportedReading: String { localized("Confirm imported reading", "Confirmar leitura importada") }
    var bookRejectImportedReading: String { localized("Remove imported reading", "Remover leitura importada") }
    var bookImportedReadingConfirmed: String { localized("Imported reading confirmed", "Leitura importada confirmada") }
    var bookImportedReadingConfirmFailed: String { localized("This imported reading could not be confirmed. Try again.", "Não foi possível confirmar esta leitura importada. Tente de novo.") }
    func bookFinishedIn(_ duration: String) -> String {
        localized("Read in \(duration)", "Lido em \(duration)")
    }
    var bookFinishedNoDuration: String { localized("Finished", "Concluído") }
    var bookCelebrationTitle: String {
        localized("Reading complete", "Leitura concluída")
    }
    var bookCelebrationBody: String {
        localized(
            "What did you think? Leave a rating or a note about the book.",
            "O que achou? Deixe sua nota ou uma anotação sobre o livro."
        )
    }
    var bookCelebrationDone: String { localized("Back to book", "Voltar ao livro") }
    var bookCompletionPages: String { localized("pages", "páginas") }
    var bookCompletionDays: String { localized("days", "dias") }
    var bookCompletionStreak: String { localized("day streak", "dias seguidos") }
    var bookFinishedEditable: String {
        localized(
            "You can edit your rating and notes at any time.",
            "Você pode editar sua nota e suas anotações a qualquer momento."
        )
    }
    var bookStartAgain: String { localized("Start again", "Começar de novo") }
    var bookReadAgain: String { localized("Reread book", "Reler livro") }
    var bookDidNotFinish: String { localized("Undo completion", "Desfazer conclusão") }
    var bookDidNotFinishBody: String {
        localized(
            "This removes the mistaken completion. Your reading will restart at page 0 so you can set the right page.",
            "Isso remove a conclusão incorreta. Sua leitura recomeçará na página 0 para você ajustar a página."
        )
    }
    var bookDidNotFinishConfirm: String {
        localized("Undo completion", "Desfazer conclusão")
    }
    var bookCompletionCorrected: String {
        localized("Completion corrected", "Conclusão corrigida")
    }
    var bookCompletionCorrectionFailed: String {
        localized(
            "We couldn't finish the correction. Check the book and try again.",
            "Não foi possível concluir a correção. Confira o livro e tente de novo."
        )
    }
    var bookReadingHistoryTitle: String { localized("Reading history", "Histórico de leitura") }
    var bookPageReadDateLabel: String { localized("Date read", "Data da leitura") }
    var bookProgressHistoryTitle: String { localized("Page history", "Histórico de páginas") }
    var bookProgressHistoryLoading: String { localized("Loading page history", "Carregando histórico de páginas") }
    var bookProgressHistoryEmpty: String { localized("No pages recorded yet", "Nenhuma página registrada ainda") }
    var bookProgressHistoryFailed: String {
        localized("Page history could not be loaded.", "Não foi possível carregar o histórico de páginas.")
    }
    var bookProgressHistoryMore: String { localized("Show more", "Mostrar mais") }
    var bookProgressSortLabel: String { localized("Sort by", "Ordenar por") }
    var bookProgressSortRead: String { localized("Read date", "Data da leitura") }
    var bookProgressSortRecorded: String { localized("Date added", "Data de registro") }
    func bookProgressEntryPage(_ page: Int) -> String { localized("Page \(page)", "Página \(page)") }
    func bookProgressReadOn(_ label: String) -> String { localized("Read: \(label)", "Leitura: \(label)") }
    func bookProgressRecordedOn(_ date: Date) -> String {
        let formatted = date.formatted(.dateTime.day().month(.abbreviated).year().locale(language.locale))
        return localized("Added \(formatted)", "Registrada em \(formatted)")
    }
    func bookPreviousReading(_ number: Int) -> String {
        localized("Previous reading \(number)", "Leitura anterior \(number)")
    }
    func bookReadingPeriod(_ date: Date) -> String {
        let formatter = DateFormatter()
        formatter.locale = language.locale
        formatter.setLocalizedDateFormatFromTemplate("MMMM yyyy")
        return formatter.string(from: date)
    }
    func bookReadingPages(_ page: Int, _ total: Int) -> String {
        localized("Page \(page) of \(total)", "Página \(page) de \(total)")
    }
    func bookReadingDetail(status: String, duration: String?, pages: String) -> String {
        ([status] + (duration.map { [bookFinishedIn($0)] } ?? []) + [pages])
            .joined(separator: " · ")
    }
    func bookDurationMinutes(_ count: Int) -> String {
        localized("\(count) min", "\(count) min")
    }
    func bookDurationHours(_ count: Int) -> String {
        localized("\(count) hr", "\(count) h")
    }
    func bookDurationDays(_ count: Int) -> String {
        localized("\(count) days", "\(count) dias")
    }
    func bookPageField(_ total: Int) -> String {
        localized("Page, out of \(total)", "Página, de \(total)")
    }

    var bookRatingTitle: String { localized("Your rating", "Sua nota") }
    var bookRatingEmpty: String { localized("Not rated", "Sem nota") }
    var bookNotesTitle: String { localized("Notes and Reviews", "Anotações e resenhas") }
    var bookTabNotes: String { localized("Notes", "Anotações") }
    var bookTabReviews: String { localized("Reviews", "Resenhas") }
    var bookCreateReview: String { localized("Write your review", "Escrever sua resenha") }
    var bookNotesLoading: String { localized("Loading your notes…", "Carregando suas anotações…") }
    var bookNotesEmpty: String {
        localized(
            "A line that stayed with you? Keep it here.",
            "Uma frase que ficou com você? Guarde aqui."
        )
    }
    var bookReviewsEmpty: String {
        localized(
            "How did this book land? Say it once, keep it forever.",
            "Como este livro te atingiu? Diga uma vez, guarde para sempre."
        )
    }
    var bookViewMore: String { localized("View more", "Ver mais") }
    var bookWriteNote: String { localized("Write note", "Escrever anotação") }
    var bookEditReviewShort: String { localized("Edit review", "Editar resenha") }
    var bookNotePlaceholder: String { localized("Write your note", "Escreva sua anotação") }
    var bookAddNote: String { localized("Add note", "Adicionar anotação") }
    var bookCreateNote: String { localized("Create your note", "Criar sua anotação") }
    var bookNewNoteTitle: String { localized("New note", "Nova anotação") }
    var clubBookDetailsAction: String { localized("Details", "Detalhes") }
    var bookViewMoreDetails: String { localized("View more details", "Ver mais detalhes") }
    var bookNoteSave: String { localized("Save", "Salvar") }
    var bookNoteDiscardTitle: String { localized("Discard this note?", "Descartar esta anotação?") }
    var bookNoteDiscardBody: String {
        localized(
            "Your draft will be lost.",
            "O rascunho será perdido."
        )
    }
    var bookNoteDiscard: String { localized("Discard", "Descartar") }
    func bookNoteSaved(for audience: String) -> String {
        localized("Note added for \(audience)", "Anotação adicionada para \(audience)")
    }
    var bookNoteAudienceTitle: String { localized("Who can see this?", "Quem pode ver?") }
    var bookNoteAudienceAllClubs: String { localized("All clubs", "Todos os clubes") }
    var bookNoteAudiencePrivate: String { localized("Everything private", "Tudo privado") }
    var bookNoteAudiencePerClub: String { localized("Per club", "Por clube") }
    var bookNoteAudienceOneClub: String { localized("1 club", "1 clube") }
    func bookNoteAudienceCount(_ count: Int) -> String {
        localized("\(count) clubs", "\(count) clubes")
    }
    var bookNoteAudienceNoClubs: String {
        localized(
            "No eligible clubs for this book yet.",
            "Ainda não há clubes elegíveis para este livro."
        )
    }
    var bookNoteAudienceSelectAll: String { localized("Select all", "Selecionar todos") }
    var bookNoteAudienceOnlyMe: String { localized("Only me", "Só eu") }
    var bookNoteAudienceMyClubs: String { localized("Pick clubs", "Escolher clubes") }
    var bookNoteAudienceAnonymousSuffix: String {
        localized(" · Public", " · Pública")
    }
    var bookNotesAllTitle: String { localized("All notes", "Todas as anotações") }
    func bookNotesSeeAll(_ count: Int) -> String {
        localized("All notes · \(count)", "Todas as anotações · \(count)")
    }
    var bookNoteAudienceDone: String { localized("Done", "Concluído") }
    var bookNoteAudienceLoading: String { localized("Loading clubs…", "Carregando clubes…") }
    var bookNoteAudienceChange: String {
        localized("Change note privacy", "Alterar privacidade da anotação")
    }
    func bookNoteAudienceAccessibility(_ audience: String) -> String {
        localized("Note privacy: \(audience)", "Privacidade da anotação: \(audience)")
    }
    var bookNotePrivacySaved: String {
        localized("Note privacy saved", "Privacidade da anotação salva")
    }
    var bookNotePrivacySaveFailed: String {
        localized(
            "Couldn't save note privacy",
            "Não foi possível salvar a privacidade da anotação"
        )
    }
    var bookDeleteNote: String { localized("Delete note", "Excluir anotação") }
    var bookDeleteNoteTitle: String { localized("Delete this note?", "Excluir esta anotação?") }
    var bookDeleteNoteBody: String {
        localized("This note will be permanently deleted.", "Esta anotação será excluída e não poderá ser recuperada.")
    }
    var bookNoteDeleted: String { localized("Note deleted", "Anotação excluída") }
    var bookNoteDeleteFailed: String {
        localized("We couldn't delete this note. Try again.", "Não foi possível excluir esta anotação. Tente de novo.")
    }
    var bookReviewTitle: String { localized("Your review", "Sua resenha") }
    var bookNewReviewTitle: String { localized("New review", "Nova resenha") }
    func bookTextCounter(count: Int, max: Int) -> String { "\(count) / \(max)" }
    var bookReviewLabel: String { localized("Review", "Resenha") }
    var bookReviewPlaceholder: String { localized("Write your review", "Escreva sua resenha") }
    var bookReviewEdit: String { localized("Edit your review", "Editar sua resenha") }
    var bookEditNoteTitle: String { localized("Edit note", "Editar anotação") }
    var bookNoteKindPicker: String { localized("Type", "Tipo") }
    var bookKindNote: String { localized("Note", "Anotação") }
    var bookKindReview: String { localized("Review", "Resenha") }
    var bookReviewExists: String {
        localized(
            "You already have a review for this book. Edit it instead.",
            "Você já tem uma resenha deste livro. Edite-a."
        )
    }
    var bookDeleteReview: String { localized("Delete review", "Excluir resenha") }
    var bookDeleteReviewTitle: String { localized("Delete this review?", "Excluir esta resenha?") }
    var bookDeleteReviewBody: String {
        localized("This review will be permanently deleted.", "Esta resenha será excluída e não poderá ser recuperada.")
    }
    var bookReviewDeleted: String { localized("Review deleted", "Resenha excluída") }
    var bookReviewDeleteFailed: String {
        localized("We couldn't delete this review. Try again.", "Não foi possível excluir esta resenha. Tente de novo.")
    }

    var bookStatusReading: String { localized("Reading", "Lendo") }
    /// Which reading this copy belongs to. A book read with a club and a book read alone
    /// are different commitments, and the screen said nothing about which one this was.
    func bookReadingWithClub(_ clubName: String) -> String {
        localized("With \(clubName)", "Com \(clubName)")
    }
    func bookReadingWithClubAccessibility(_ clubName: String) -> String {
        localized("Reading with \(clubName)", "Lendo com \(clubName)")
    }
    var bookReadingPersonal: String { localized("Personal", "Pessoal") }
    var bookReadingPersonalAccessibility: String {
        localized("Personal reading", "Leitura pessoal")
    }
    var bookStatusPaused: String { localized("Paused", "Pausado") }
    var bookStatusFinished: String { localized("Finished", "Concluído") }
    var bookStatusAbandoned: String { localized("Dropped", "Abandonado") }
    var bookStatusWantToRead: String { localized("Want to read", "Quero ler") }
    var bookStatusNotStarted: String { localized("Not started", "Não iniciado") }

    var bookPause: String { localized("Pause", "Pausar") }
    var bookResume: String { localized("Pick it back up", "Voltar a ler") }
    var bookAbandon: String { localized("Drop it", "Abandonar") }
    var bookRestart: String { localized("Start over", "Começar de novo") }
    var bookRemove: String { localized("Remove", "Remover") }
    var bookRemoveTitle: String { localized("Remove this book?", "Remover este livro?") }
    var bookRemoveBody: String {
        localized(
            "Your rating, notes and progress go with it.",
            "Sua nota, suas anotações e seu progresso vão junto."
        )
    }
    var bookRemoveConfirm: String { localized("Remove", "Remover") }
    func bookDeleteReadingTitle(_ period: String) -> String {
        localized("Delete the \(period) reading?", "Excluir a leitura de \(period)?")
    }
    var bookDeleteReadingBody: String {
        localized(
            "The pages and time from this reading will be removed.",
            "As páginas e o tempo dessa leitura serão removidos."
        )
    }
    var bookDeleteReadingConfirm: String { localized("Delete", "Excluir") }
    func bookDeleteReadingAction(_ period: String) -> String {
        localized("Delete \(period) reading", "Excluir leitura de \(period)")
    }
    var bookReadingDeleted: String { localized("Reading deleted", "Leitura excluída") }
    var bookReadingDeleteFailed: String {
        localized(
            "That reading could not be deleted. Try again.",
            "Não foi possível excluir essa leitura. Tente de novo."
        )
    }
    var bookCancel: String { localized("Cancel", "Cancelar") }
    var bookMoreActions: String { localized("More", "Mais") }
    var backAction: String { localized("Back", "Voltar") }


    var bookUpdateFailed: String {
        localized(
            "That didn't save. Try again.",
            "Isso não foi salvo. Tente de novo."
        )
    }
    var bookLoadFailed: String {
        localized(
            "We couldn't load this book. Try again.",
            "Não foi possível carregar este livro. Tente de novo."
        )
    }

    // MARK: Search

    var searchTitle: String { localized("Search", "Buscar") }
    var searchDetailsTitle: String { localized("Book details", "Detalhes do livro") }
    var searchDetailsAction: String { localized("More details", "Mais detalhes") }
    func searchAuthorAction(_ author: String) -> String {
        localized("Search books by \(author)", "Buscar livros de \(author)")
    }
    func searchAuthorBooksTitle(_ author: String) -> String {
        localized("Books by \(author)", "Livros de \(author)")
    }
    var searchPlaceholder: String {
        localized("Title or author", "Título ou autor")
    }
    var searchLoading: String { localized("Searching books", "Buscando livros") }
    var searchIdleTitle: String { localized("Find a book", "Encontre um livro") }
    var searchIdleBody: String {
        localized(
            "Search by title or author to add it to your library.",
            "Busque por título ou autor para adicionar à sua biblioteca."
        )
    }
    func searchNoResults(_ term: String) -> String {
        localized("Nothing for “\(term)”.", "Nada para “\(term)”.")
    }
    var searchClear: String { localized("Clear search", "Limpar busca") }
    var searchAddAction: String { localized("Add", "Adicionar") }
    var searchDetailAddAction: String { localized("Add book to your library", "Adicionar livro à sua biblioteca") }
    var searchAdding: String { localized("Adding", "Adicionando") }
    var searchAdded: String { localized("In your library", "Na sua biblioteca") }
    var searchLoadMore: String { localized("Show more", "Mostrar mais") }

    var searchPublisherLabel: String { localized("Publisher", "Editora") }
    var searchPublishedLabel: String { localized("Published", "Publicado") }
    var searchPagesLabel: String { localized("Pages", "Páginas") }
    var searchDescriptionTitle: String { localized("About this book", "Sobre este livro") }
    var searchIsbnLabel: String { localized("ISBN", "ISBN") }
    var searchLanguageLabel: String { localized("Language", "Idioma") }
    var searchCategoryLabel: String { localized("Category", "Categoria") }
    func searchRatingCount(_ count: Int) -> String {
        count == 1
            ? localized("1 rating", "1 avaliação")
            : localized("\(count) ratings", "\(count) avaliações")
    }

    // MARK: Community rating and notes

    /// The name of the rating, always spelled out: a bare star would read as the Google
    /// rating beside it.
    var communityRatingLabel: String { localized("Bookclub", "Bookclub") }
    var communityRatingMark: String { localized("BC", "BC") }

    func communityRatingAverage(_ average: Double) -> String {
        average.formatted(.number.precision(.fractionLength(0...1)).locale(language.locale))
    }
    func communityRatingVoters(_ count: Int) -> String {
        count == 1
            ? localized("1 voter", "1 voto")
            : localized("\(count) voters", "\(count) votos")
    }
    func communityRatingAccessibility(average: Double, count: Int) -> String {
        let value = communityRatingAverage(average)
        return localized(
            "Bookclub rating \(value) out of 5 from \(communityRatingVoters(count))",
            "Avaliação do Bookclub \(value) de 5 com \(communityRatingVoters(count))"
        )
    }
    var communityNotesTitle: String { localized("Notes from readers", "Anotações de leitores") }
    var communityNotesIntro: String {
        localized(
            "Shared anonymously by Bookclub readers.",
            "Compartilhadas de forma anônima por leitores do Bookclub."
        )
    }
    var communityNotesLoading: String { localized("Loading notes from readers", "Carregando anotações de leitores") }
    var communityNotesEmpty: String {
        localized("No readers have shared a note on this book yet.", "Nenhum leitor compartilhou uma anotação neste livro ainda.")
    }
    var communityNotesError: String {
        localized("We couldn't load notes from readers.", "Não foi possível carregar as anotações de leitores.")
    }
    var communityNotesNotFound: String {
        localized("This book isn't available anymore.", "Este livro não está mais disponível.")
    }
    var communityNotesRetry: String { localized("Try again", "Tentar de novo") }
    var communityNotesSeeMore: String { localized("See more notes", "Ver mais anotações") }
    var communityNotesPreviousPage: String { localized("Previous", "Anterior") }
    var communityNotesNextPage: String { localized("Next", "Próxima") }
    var communityNotesRestricted: String {
        localized("This note isn't available.", "Esta anotação não está disponível.")
    }
    var communityNotesReportHint: String {
        localized("Report this note from a reader", "Denunciar esta anotação de um leitor")
    }
    var shareWithCommunityLabel: String { localized("Show on the book page", "Mostrar na página do livro") }
    var shareWithCommunityHelp: String {
        localized(
            "Readers see it anonymously, never your name.",
            "Leitores veem de forma anônima, nunca seu nome."
        )
    }
    var shareWithCommunityFailed: String {
        localized("We couldn't change sharing for this note.", "Não foi possível alterar o compartilhamento desta anotação.")
    }

    func searchPageCount(_ pages: Int) -> String {
        localized("\(pages) pages", "\(pages) páginas")
    }

    var searchNotAddable: String {
        localized("Can't be added yet", "Ainda não pode ser adicionado")
    }
    var searchFailed: String {
        localized(
            "The search didn't go through. Try again.",
            "A busca não funcionou. Tente de novo."
        )
    }
    var searchProviderDown: String {
        localized(
            "The book catalogue isn't answering right now. Try again in a minute.",
            "O catálogo de livros não está respondendo agora. Tente de novo em um minuto."
        )
    }
    var searchNoPageCount: String {
        localized(
            "This edition has no page count, so there's nothing to track. Try another one.",
            "Esta edição não tem número de páginas, então não há o que acompanhar. Tente outra."
        )
    }
    var searchEditionUnavailable: String {
        localized(
            "That edition is no longer available. Try another edition.",
            "Essa edição não está mais disponível. Tente outra edição."
        )
    }
    var searchMetadataInvalid: String {
        localized(
            "That book's catalogue details are incomplete. Try another edition.",
            "Os dados desse livro estão incompletos. Tente outra edição."
        )
    }
    var searchAddFailed: String {
        localized(
            "We couldn't add that book. Try again.",
            "Não foi possível adicionar esse livro. Tente de novo."
        )
    }

    // MARK: Tabs

    var tabHome: String { localized("Home", "Início") }
    var tabLibrary: String { localized("Library", "Biblioteca") }
    var tabClubs: String { localized("Clubs", "Clubes") }
    var tabSearch: String { localized("Search", "Buscar") }
    var tabAccount: String { localized("Account", "Conta") }

    // MARK: Account

    var accountTitle: String { localized("Account", "Conta") }
    var signOutAction: String { localized("Log out", "Sair da conta") }

    var accountSectionProfile: String { localized("Profile", "Perfil") }
    var accountSectionSecurity: String { localized("Security", "Segurança") }
    var accountSectionPreferences: String { localized("Preferences", "Preferências") }
    var accountSectionNotifications: String { localized("Notifications", "Notificações") }
    var accountSectionLegal: String { localized("Legal and support", "Legal e suporte") }
    var accountSectionDanger: String { localized("Account", "Conta") }

    var accountNameRow: String { localized("Name", "Nome") }
    var accountEmailRow: String { localized("Email", "E-mail") }
    var accountEmailVerified: String { localized("Verified", "Verificado") }
    var accountEmailUnverified: String { localized("Not verified", "Não verificado") }
    var notificationsRow: String { localized("Notifications", "Notificações") }
    var notificationsPermissionRequired: String {
        localized("Allow notifications in Settings to turn this on.", "Permita notificações nos Ajustes para ativar.")
    }
    var notificationsUnavailable: String {
        localized("Push notifications are unavailable in this build.", "Notificações push indisponíveis nesta versão.")
    }
    var notificationsRetry: String {
        localized("We couldn't update notifications. We'll try again when you return.", "Não foi possível atualizar as notificações. Tentaremos novamente quando você voltar.")
    }
    var notificationsLoadFailed: String {
        localized("Notification settings couldn't load. Try again later.", "As configurações de notificação não carregaram. Tente novamente mais tarde.")
    }
    var notificationsUpdateFailed: String {
        localized("Notification settings couldn't be saved. Try again.", "Não foi possível salvar as configurações de notificação. Tente novamente.")
    }
    var changelogTitle: String { localized("What’s new", "Novidades") }
    var changelogIntroTitle: String { localized("Your reading streak, grown up", "Sua sequência de leitura, mais completa") }
    var changelogIntroBody: String {
        localized(
            "A calendar, a flame that grows, new badges, and now short notes and full reviews. A short tour — stop any time.",
            "Um calendário, uma chama que cresce, novas conquistas e agora anotações curtas e resenhas completas. Um tour curto — pare quando quiser."
        )
    }
    var changelogCalendarTitle: String { localized("Every reading day, at a glance", "Cada dia de leitura, num relance") }
    var changelogCalendarBody: String {
        localized(
            "Page through your months and see each day you read marked on the calendar.",
            "Navegue pelos meses e veja cada dia em que você leu marcado no calendário."
        )
    }
    var changelogFlameTitle: String { localized("A flame that grows with you", "Uma chama que cresce com você") }
    var changelogFlameBody: String {
        localized(
            "From ember to flame, blaze, inferno, and legend — it glows brighter the longer your streak runs.",
            "De brasa a chama, labareda, inferno e lenda — ela brilha mais quanto maior for a sua sequência."
        )
    }
    var changelogBackdateTitle: String { localized("Read yesterday? Log it", "Leu ontem? Registre") }
    var changelogBackdateBody: String {
        localized(
            "Add a day from the past week when it connects to a day you already logged.",
            "Adicione um dia da última semana quando ele se conectar a um dia que você já registrou."
        )
    }
    var changelogBadgesTitle: String { localized("Badges for every milestone", "Conquistas para cada marco") }
    var changelogBadgesBody: String {
        localized(
            "Earn a badge from 3 days up to a full year, and choose whether to be notified.",
            "Ganhe uma conquista de 3 dias até um ano inteiro, e escolha se quer ser avisado."
        )
    }
    var changelogReviewsTitle: String { localized("Notes and reviews", "Notas e resenhas") }
    var changelogReviewsBody: String {
        localized(
            "Jot a short note or write a full review, then keep it private, share it with a club, or post it anonymously on the book page.",
            "Escreva uma nota curta ou uma resenha completa e deixe privada, compartilhe com um clube ou publique de forma anônima na página do livro."
        )
    }
    func changelogStepCounter(_ step: Int, total: Int) -> String {
        localized("{step} of {total}", "{step} de {total}")
            .replacingOccurrences(of: "{step}", with: String(step))
            .replacingOccurrences(of: "{total}", with: String(total))
    }
    var changelogDismiss: String { localized("Dismiss", "Dispensar") }
    var changelogDismissHint: String {
        localized("Closes What’s new and doesn’t show this update again.", "Fecha as novidades e não mostra esta atualização de novo.")
    }
    var changelogCheckUpdates: String { localized("Check updates", "Ver novidades") }
    var changelogBack: String { localized("Back", "Voltar") }
    var changelogNext: String { localized("Next", "Próximo") }
    var changelogComplete: String { localized("Done", "Concluir") }
    var changelogCompleteHint: String {
        localized("Saves this update for your account and closes What’s new.", "Salva esta atualização na sua conta e fecha as novidades.")
    }
    var changelogUpdateFailed: String {
        localized(
            "We couldn't save this update. Try again.",
            "Não foi possível salvar esta atualização. Tente novamente."
        )
    }
    var notificationsOnValue: String { localized("On", "Ativada") }
    var notificationsOffValue: String { localized("Off", "Desativada") }
    var newClubBookNotificationsRow: String {
        localized("New Club book alerts", "Alertas de novos livros do clube")
    }
    var streakReminderRow: String { localized("Streak reminders", "Lembretes de sequência") }
    var milestoneNotificationsRow: String { localized("Streak milestones", "Marcos de sequência") }
    var streakCalendarTitle: String { localized("Reading calendar", "Calendário de leitura") }
    var streakInfoLabel: String { localized("About reading volume", "Sobre o volume de leitura") }
    var streakInfoTitle: String { localized("Reading volume", "Volume de leitura") }
    var streakInfoIntro: String {
        localized(
            "Days you read show a book marker. The more pages you read that day, the fuller the marker.",
            "Os dias em que você lê mostram um marcador de livro. Quanto mais páginas lidas no dia, mais cheio o marcador."
        )
    }
    var streakCalendarPreviousMonth: String { localized("Previous month", "Mês anterior") }
    var streakCalendarNextMonth: String { localized("Next month", "Próximo mês") }
    var streakCalendarUnavailable: String {
        localized("The calendar couldn't load right now.", "Não foi possível carregar o calendário agora.")
    }
    var streakCalendarRetry: String { localized("Try again", "Tentar de novo") }
    var streakToday: String { localized("today", "hoje") }
    /// Exact pages read on a calendar day. The only pages phrase shared by both clients.
    func streakDayPagesAccessibility(pages: Int) -> String {
        pages == 1
            ? localized("1 page read", "1 página lida")
            : localized("\(pages) pages read", "\(pages) páginas lidas")
    }
    func streakDayAccessibility(date: String, pages: Int, isToday: Bool) -> String {
        var parts = [date]
        if isToday { parts.append(streakToday) }
        if pages > 0 { parts.append(streakDayPagesAccessibility(pages: pages)) }
        return parts.joined(separator: ", ")
    }
    var streakUnavailable: String { localized("Streak unavailable", "Sequência indisponível") }
    var streakHistoryUnavailableTitle: String {
        localized("Reading history unavailable", "Histórico de leitura indisponível")
    }
    var streakHistoryUnavailableBody: String {
        localized("Your progress has not changed.", "Seu progresso não mudou.")
    }
    // Day drawer: logging pages for a tapped calendar day.
    var streakDayLogHint: String { localized("Log reading for this day", "Registrar leitura deste dia") }
    func streakDayLogTitle(date: String) -> String { localized("Log reading for \(date)", "Registrar leitura de \(date)") }
    var streakDayLogBookLabel: String { localized("Book", "Livro") }
    var streakDayLogNoBooks: String {
        localized("Start reading a book to log pages here.", "Comece a ler um livro para registrar páginas aqui.")
    }
    var streakDayLogCatchUpNote: String {
        localized(
            "Past days are catch-up: enter how many pages you read that day.",
            "Dias passados são para atualizar: informe quantas páginas você leu naquele dia."
        )
    }
    var streakDayLogTooOldNote: String {
        localized(
            "This day is more than 7 days back. Your pages are saved, but it can't count toward your streak.",
            "Este dia foi há mais de 7 dias. Suas páginas são salvas, mas ele não conta para a sequência."
        )
    }
    var streakDayLogModePage: String { localized("New page", "Nova página") }
    var streakDayLogModePagesRead: String { localized("Pages read", "Páginas lidas") }
    var streakDayLogModeLabel: String { localized("How to enter progress", "Como informar o progresso") }
    func streakDayLogCurrent(page: Int, total: Int) -> String {
        total > 0
            ? localized("Now on page \(page) of \(total)", "Agora na página \(page) de \(total)")
            : localized("Now on page \(page)", "Agora na página \(page)")
    }
    func streakDayLogPreview(from: Int, to: Int) -> String {
        localized("Page \(from) → page \(to)", "Página \(from) → página \(to)")
    }
    var streakDayLogPreviewNow: String { localized("Now", "Agora") }
    var streakDayLogPagePlaceholder: String { localized("Page number", "Número da página") }
    var streakDayLogPagesReadPlaceholder: String { localized("Number of pages", "Número de páginas") }
    func streakDayLogErrorNotHigher(current: Int) -> String {
        localized("Enter a page higher than \(current).", "Informe uma página acima de \(current).")
    }
    func streakDayLogErrorTooHigh(total: Int) -> String {
        localized("This book has \(total) pages.", "Este livro tem \(total) páginas.")
    }
    var streakDayLogConfirm: String { localized("Log pages", "Registrar páginas") }
    func streakDayLogResult(_ reason: ActivityDayReason?) -> String {
        switch reason {
        case .counted:
            localized("Saved. This day was added to your streak.", "Salvo. Este dia entrou na sua sequência.")
        case .notAdjacent:
            localized(
                "Saved. This day doesn't connect to a reading run, so it isn't in your streak.",
                "Salvo. Este dia não se liga a uma sequência de leitura, então não entrou nela."
            )
        case .outsideWindow:
            localized(
                "Saved. That day is too far back to count toward your streak.",
                "Salvo. Esse dia é antigo demais para contar na sua sequência."
            )
        case .noAdvancement:
            localized(
                "Nothing changed. The page needs to be higher than your current page.",
                "Nada mudou. A página precisa ser maior que a página atual."
            )
        case .partialDate:
            localized(
                "Saved. A date without a full day can't count toward your streak.",
                "Salvo. Uma data sem o dia completo não conta para a sequência."
            )
        case .unknown, nil:
            localized(
                "Saved. We can't tell yet how this affects your streak.",
                "Salvo. Ainda não sabemos como isso afeta a sua sequência."
            )
        }
    }
    func flameTierName(_ tier: FlameTier) -> String {
        switch tier {
        case .none: localized("None", "Nenhuma")
        case .ember: localized("Ember", "Brasa")
        case .flame: localized("Flame", "Chama")
        case .blaze: localized("Blaze", "Labareda")
        case .inferno: localized("Inferno", "Inferno")
        case .legend: localized("Legend", "Lenda")
        }
    }
    /// Visible header line, for example "7 day streak · Blaze".
    func streakHeader(days: Int, tier: FlameTier) -> String {
        let count = days == 1
            ? localized("1 day streak", "Sequência de 1 dia")
            : localized("\(days) day streak", "Sequência de \(days) dias")
        return count
    }
    func streakHeaderAccessibility(days: Int, tier: FlameTier) -> String {
        streakAccessibility(days)
    }
    /// Month summary above the month selector, for example "7 reading days · 126 pages".
    func streakMonthSummary(readingDays: Int, pages: Int) -> String {
        let daysText = readingDays == 1
            ? localized("1 reading day", "1 dia de leitura")
            : localized("\(readingDays) reading days", "\(readingDays) dias de leitura")
        let pagesText = pages == 1
            ? localized("1 page", "1 página")
            : localized("\(pages) pages", "\(pages) páginas")
        return "\(daysText) · \(pagesText)"
    }
    func readingVolumeLabel(_ marker: BookclubReadingVolumeMarker) -> String {
        switch marker {
        case .some: localized("Some", "Pouco")
        case .few: localized("More", "Mais")
        case .lots: localized("Lots", "Muito")
        }
    }
    func readingVolumeRange(_ marker: BookclubReadingVolumeMarker) -> String {
        let lower = marker.minPages
        let upper = marker.maxPages ?? lower
        switch marker {
        case .some: return localized("\(lower)–\(upper)", "\(lower)–\(upper)")
        case .few: return localized("\(lower)–\(upper)", "\(lower)–\(upper)")
        case .lots: return localized("\(lower)+", "\(lower)+")
        }
    }
    /// Visible page range for the reading-volume sheet, for example "1–20 pages".
    func readingVolumeDetail(_ marker: BookclubReadingVolumeMarker) -> String {
        let lower = marker.minPages
        let upper = marker.maxPages ?? lower
        switch marker {
        case .some: return localized("\(lower)–\(upper) pages", "\(lower)–\(upper) páginas")
        case .few: return localized("\(lower)–\(upper) pages", "\(lower)–\(upper) páginas")
        case .lots: return localized("\(lower)+ pages", "\(lower)+ páginas")
        }
    }
    func readingVolumeAccessibility(_ marker: BookclubReadingVolumeMarker) -> String {
        let lower = marker.minPages
        let upper = marker.maxPages ?? lower
        let range: String
        switch marker {
        case .some: range = localized("\(lower) to \(upper) pages", "de \(lower) a \(upper) páginas")
        case .few: range = localized("\(lower) to \(upper) pages", "de \(lower) a \(upper) páginas")
        case .lots: range = localized("\(lower) or more pages", "\(lower) páginas ou mais")
        }
        return "\(readingVolumeLabel(marker)), \(range)"
    }
    func streakAccessibility(_ days: Int) -> String {
        days == 1
            ? localized("1 day streak", "Sequência de 1 dia")
            : localized("\(days) day streak", "Sequência de \(days) dias")
    }

    var verifyEmailRow: String { localized("Confirm your email", "Confirmar seu e-mail") }
    var verifyEmailSent: String {
        localized(
            "Confirmation sent. Open the link in your inbox.",
            "Confirmação enviada. Abra o link na sua caixa de entrada."
        )
    }
    var sendingValue: String { localized("Sending…", "Enviando…") }

    var changePasswordRow: String { localized("Password", "Senha") }
    var changePasswordNeedsEmail: String {
        localized("Confirm your email first.", "Confirme seu e-mail primeiro.")
    }
    var changePasswordTitle: String { localized("Change your password", "Trocar sua senha") }
    func changePasswordBody(_ email: String) -> String {
        localized(
            "We'll email a link to \(email). Open it to set a new password.",
            "Vamos enviar um link para \(email). Abra o link para definir uma nova senha."
        )
    }
    var changePasswordSend: String { localized("Send link", "Enviar link") }
    var changePasswordSent: String {
        localized(
            "Link sent. Check your inbox.",
            "Link enviado. Confira sua caixa de entrada."
        )
    }
    var deleteAccountTitle: String { localized("Delete account", "Excluir conta") }
    var deleteAccountBody: String {
        localized(
            "This erases your library, your notes and every page you've marked. It cannot be undone.",
            "Isso apaga sua biblioteca, suas anotações e todas as páginas que você marcou. Não dá para desfazer."
        )
    }
    var deleteAccountAction: String { localized("Delete account", "Excluir conta") }
    var deleteConfirmTitle: String { localized("Delete your account?", "Excluir sua conta?") }
    var deleteConfirmBody: String {
        localized(
            "Confirm with your password. Your library, your notes and your reading progress go with it.",
            "Confirme com sua senha. Sua biblioteca, suas anotações e seu progresso de leitura vão junto."
        )
    }
    var deleteConfirmAction: String { localized("Delete forever", "Excluir para sempre") }
    var cancelAction: String { localized("Cancel", "Cancelar") }
    var closeAction: String { localized("Close", "Fechar") }
    var doneAction: String { localized("Done", "Concluído") }
    var currentPasswordLabel: String { localized("Current password", "Senha atual") }

    var deleteWrongPassword: String {
        localized("That password isn't right.", "Essa senha não confere.")
    }
    var deleteOwnsClub: String {
        localized(
            "You still own a club. Hand it to another member or delete the club first.",
            "Você ainda é dono de um clube. Passe para outro membro ou exclua o clube antes."
        )
    }

    // MARK: Account settings

    var languageLabel: String { localized("Language", "Idioma") }
    var themeLabel: String { localized("Theme", "Tema") }
    var themeLight: String { localized("Light", "Claro") }
    var themeDark: String { localized("Dark", "Escuro") }
    var appIconLabel: String { localized("App icon", "Ícone do app") }
    var appIconOriginal: String { localized("Original", "Original") }
    var appIconSpark: String { localized("Spark", "Faísca") }
    var appIconTide: String { localized("Tide", "Maré") }
    var appIconGarden: String { localized("Garden", "Jardim") }
    var appIconCozy: String { localized("Cozy", "Aconchego") }
    var appIconNight: String { localized("Night", "Noite") }

    var photoLabel: String { localized("Photo", "Foto") }
    var photoAdd: String { localized("Choose photo", "Escolher foto") }
    var photoChange: String { localized("Change photo", "Trocar foto") }
    var photoRemove: String { localized("Remove photo", "Remover foto") }
    var photoRemoving: String { localized("Removing photo", "Removendo foto") }
    var photoFailed: String {
        localized(
            "We couldn't save that photo. Pick another one.",
            "Não foi possível salvar essa foto. Escolha outra."
        )
    }
    var photoTooLarge: String {
        localized(
            "That photo is too large. Choose a simpler image.",
            "Essa foto é grande demais. Escolha uma imagem mais simples."
        )
    }
    var editName: String { localized("Edit name", "Editar nome") }
    var saveChanges: String { localized("Save changes", "Salvar alterações") }
    var profileUpdateFailed: String {
        localized(
            "We couldn't update your profile. Try again.",
            "Não foi possível atualizar seu perfil. Tente de novo."
        )
    }
    var profileUpdated: String { localized("Profile updated", "Perfil atualizado") }

    // MARK: Launch

    var launchTitle: String {
        localized("A room for your next chapter.", "Um espaço para o próximo capítulo.")
    }
    var launchSubtitle: String {
        localized("Your library is getting ready.", "Sua biblioteca está preparando tudo.")
    }

    // MARK: Feedback

    var enterValidEmail: String {
        localized(
            "Enter a valid email, like you@example.com.",
            "Digite um e-mail válido, como voce@exemplo.com."
        )
    }
    var enterPassword: String { localized("Enter your password.", "Digite sua senha.") }
    var enterName: String { localized("Enter your name.", "Digite seu nome.") }
    var passwordTooShort: String {
        localized(
            "The password needs at least 8 characters.",
            "A senha precisa de pelo menos 8 caracteres."
        )
    }
    var passwordsDoNotMatch: String {
        localized("The passwords don't match.", "As senhas não são iguais.")
    }
    var invalidCredentials: String {
        localized(
            "That email and password don't match. Check both and try again.",
            "Esse e-mail e senha não conferem. Revise os dois e tente de novo."
        )
    }
    var emailAlreadyRegistered: String {
        localized(
            "There's already an account with this email. Log in instead.",
            "Já existe uma conta com esse e-mail. Faça login."
        )
    }
    var emailNotVerified: String {
        localized(
            "Confirm your email first. Check the link we sent you.",
            "Confirme seu e-mail primeiro. Abra o link que enviamos."
        )
    }
    var authRequestFailed: String {
        localized(
            "We couldn't finish that. Check your connection and try again.",
            "Não foi possível concluir. Confira sua conexão e tente de novo."
        )
    }
    var sessionExpired: String {
        localized(
            "Your session ended. Sign in again to continue.",
            "Sua sessão terminou. Entre novamente para continuar."
        )
    }
    var sessionTokenMissing: String {
        localized(
            "The server didn't return a session. Try again.",
            "O servidor não retornou uma sessão. Tente de novo."
        )
    }
    var sessionNotPersisted: String {
        localized(
            "This device wouldn't save your session, so you'll need to sign in again next time you open Bookclub.",
            "Este aparelho não guardou sua sessão, então você vai precisar entrar de novo na próxima vez que abrir o Bookclub."
        )
    }
    var authStorageUnavailable: String {
        localized(
            "Secure storage is unavailable. Run the signed app from Xcode and try again.",
            "O armazenamento seguro não está disponível. Rode o app assinado pelo Xcode e tente de novo."
        )
    }
    var resetRequested: String {
        localized(
            "If an account exists for this address, a reset link is on its way.",
            "Se existir conta para este endereço, o link de redefinição está a caminho."
        )
    }

    // MARK: Clubs

    var clubLimitReachedNotice: String {
        localized(
            "You have reached your club limit.",
            "Você atingiu o limite de clubes."
        )
    }

    // MARK: API errors

    /// Maps the stable API code to reader-facing copy. The server's message is kept
    /// for diagnostics, but it is not shown because it has no language guarantee.
    func apiErrorMessage(code: String?, fallback: String? = nil) -> String {
        switch code {
        case "BAD_GATEWAY": return apiErrorBadGateway
        case "BAD_REQUEST": return apiErrorBadRequest
        case "BOOK_EDITION_UNAVAILABLE": return searchEditionUnavailable
        case "BOOK_METADATA_INVALID": return searchMetadataInvalid
        case "BOOK_PROVIDER_UNAVAILABLE": return searchProviderDown
        case "CLUB_BOOK_IN_USE": return clubBookInUseBody
        case "CLUB_BOOK_LIMIT_REACHED": return clubBookFull
        case "CLUB_BOOK_NOT_AVAILABLE": return clubBookNotAddable
        case "CLUB_BOOK_NOT_FOUND": return apiErrorClubBookNotFound
        case "CLUB_BOOK_PAST_READ": return clubPastRead
        case "CLUB_BOOK_GRACE_ACTIVE": return clubBookGraceBody
        case "CLUB_BOOK_NOT_CURRENT", "CLUB_BOOK_NOT_FREE_CHOICE", "CLUB_BOOK_STATE_CONFLICT": return clubBookFinishBody
        case "CLUB_PAST_READ_MEMBER_INVALID": return apiErrorInvalidInput
        case "CLUB_CAPACITY_REACHED": return apiErrorClubCapacity
        case "CLUB_CLOSED": return clubClosedNotice
        case "CLUB_NOT_CLOSED": return apiErrorClubAlreadyOpen
        case "CLUB_OWNERSHIP_TRANSFER_REQUIRED": return deleteOwnsClub
        case "CLUB_READING_ALREADY_EXISTS": return apiErrorClubReadingAlreadyExists
        case "CLUB_READING_NOT_ACTIVE": return clubRemoveReadingNotActive
        case "CLUB_READING_NOT_FOUND": return clubRemoveReadingNotFound
        case "CLUB_READING_NOT_PENDING": return apiErrorReadingNotPending
        case "DATABASE_BAD_CONNECTION": return apiErrorDatabaseUnavailable
        case "EMAIL_ALREADY_VERIFIED": return apiErrorEmailAlreadyVerified
        case "FORBIDDEN": return apiErrorForbidden
        case "IDEMPOTENCY_KEY_REUSED": return apiErrorRequestAlreadyUsed
        case "INTERNAL_SERVER_ERROR": return apiErrorInternal
        case "INVALID_BODY", "INVALID_PARAMS", "INVALID_QUERY", "UNPROCESSABLE_ENTITY":
            return apiErrorInvalidInput
        case "INVALID_EMAIL_OR_PASSWORD": return invalidCredentials
        case "INVALID_PASSWORD": return invalidCredentials
        case "INVALID_READING_RECORD_TRANSITION": return apiErrorReadingTransition
        case "INVALID_TOKEN": return apiErrorInvalidToken
        case "INVITATION_ALREADY_ACCEPTED": return clubInvitationAlreadyAcceptedNotice
        case "INVITATION_EXPIRED": return clubInvitationExpiredNotice
        case "INVITATION_NOT_FOUND": return apiErrorInvalidInvite
        case "INVITATION_REVOKED": return apiErrorInviteRevoked
        case "MEMBERSHIP_ALREADY_EXISTS": return apiErrorAlreadyMember
        case "MEMBERSHIP_NOT_ACTIVE": return clubRemoveReadingMembershipInactive
        case "MEMBERSHIP_NOT_BLOCKED": return apiErrorMembershipNotBlocked
        case "MEMBERSHIP_NOT_FOUND": return apiErrorMembershipNotFound
        case "MEMBERSHIP_ROLE_CONFLICT": return apiErrorRoleChanged
        case "NOT_FOUND": return apiErrorNotFound
        case "OWNERSHIP_TRANSFER_REQUIRED": return deleteOwnsClub
        case "PAGE_COUNT_EXCEEDED": return apiErrorPageCountExceeded
        case "PAGE_REACTION_ALREADY_EXISTS": return apiErrorBadRequest
        case "PAGE_REACTION_LIMIT_REACHED": return apiErrorPageReactionLimit
        case "PAGE_REACTION_MEDIA_QUOTA_EXCEEDED": return apiErrorPageReactionMediaQuota
        case "PASSWORD_TOO_LONG": return apiErrorPasswordTooLong
        case "PASSWORD_TOO_SHORT": return passwordTooShort
        case "PAYLOAD_TOO_LARGE": return apiErrorPayloadTooLarge
        case "READING_RECORD_CONNECTED": return apiErrorReadingConnected
        case "REVIEW_ALREADY_EXISTS": return bookReviewExists
        case "SERVICE_UNAVAILABLE": return apiErrorBadGateway
        case "SHARED_READING_DEADLINE": return apiErrorRoundDeadline
        case "SHARED_READING_DEADLINE_PASSED": return sharedReadingDeadlinePassed
        case "SHARED_READING_POLL_ALREADY_OPEN": return apiErrorPollAlreadyOpen
        case "SHARED_READING_POLL_BOOK_CONFLICT": return apiErrorPollBookConflict
        case "SHARED_READING_POLL_CLOSED": return apiErrorPollClosed
        case "SHARED_READING_POLL_NOT_FOUND": return apiErrorPollNotFound
        case "SHARED_READING_POLL_OPTION_NOT_FOUND": return apiErrorPollOptionNotFound
        case "SHARED_READING_ROUND_ACTIVE": return apiErrorRoundActive
        case "SHARED_READING_ROUND_BOOK_CONFLICT": return apiErrorRoundBookConflict
        case "SHARED_READING_ROUND_FINALIZED": return apiErrorRoundFinalized
        case "SHARED_READING_ROUND_GATE_OPEN": return apiErrorRoundGateOpen
        case "SHARED_READING_ROUND_MODE_CONFLICT": return apiErrorRoundModeConflict
        case "SHARED_READING_ROUND_NOT_FOUND": return apiErrorRoundNotFound
        case "SHARED_READING_ROUND_REQUIRED": return apiErrorRoundRequired
        case "SHARED_READING_ROUND_SCHEDULED": return apiErrorRoundScheduled
        case "TOKEN_EXPIRED": return verificationLinkExpired
        case "TOO_MANY_REQUESTS": return apiErrorTooManyRequests
        case "UNAUTHORIZED": return apiErrorUnauthorized
        case "UNSUPPORTED_MEDIA_TYPE": return apiErrorUnsupportedMedia
        case "USER_BOOK_CONNECTED": return apiErrorUserBookConnected
        case "USER_BOOK_LIMIT_REACHED": return apiErrorUserBookLimit
        case "USER_ALREADY_EXISTS_USE_ANOTHER_EMAIL", "EMAIL_ALREADY_EXISTS", "EMAIL_TAKEN", "USER_ALREADY_EXISTS":
            return emailAlreadyRegistered
        case "EMAIL_NOT_VERIFIED": return emailNotVerified
        case "USER_CLUB_LIMIT_REACHED": return clubLimitReachedNotice
        default:
            return code == nil ? (fallback ?? apiErrorUnknown) : apiErrorUnknown
        }
    }

    var apiErrorBadGateway: String {
        localized("The service is unavailable right now. Try again later.", "O serviço está indisponível agora. Tente novamente mais tarde.")
    }
    var apiErrorBadRequest: String {
        localized("Check the information and try again.", "Confira as informações e tente novamente.")
    }
    var apiErrorClubBookNotFound: String {
        localized("This club book is no longer available. Refresh and try again.", "Este livro do clube não está mais disponível. Atualize e tente novamente.")
    }
    var apiErrorClubCapacity: String {
        localized("This club has no open seat right now.", "Este clube não tem vaga agora.")
    }
    var apiErrorClubAlreadyOpen: String {
        localized("This club is already open.", "Este clube já está aberto.")
    }
    var apiErrorReadingNotPending: String {
        localized("This reading is no longer waiting for a choice.", "Esta leitura não está mais aguardando uma escolha.")
    }
    var apiErrorDatabaseUnavailable: String {
        localized("The service couldn't load its data right now. Try again later.", "O serviço não conseguiu carregar os dados agora. Tente novamente mais tarde.")
    }
    var apiErrorClubReadingAlreadyExists: String {
        localized("You already have an open reading for this book in the club.", "Você já tem uma leitura aberta deste livro no clube.")
    }
    var apiErrorEmailAlreadyVerified: String {
        localized("Your email is already confirmed.", "Seu e-mail já está confirmado.")
    }
    var apiErrorForbidden: String {
        localized("You don't have permission to do that.", "Você não tem permissão para fazer isso.")
    }
    var apiErrorRequestAlreadyUsed: String {
        localized("This request was already used. Refresh and try again.", "Esta solicitação já foi usada. Atualize e tente novamente.")
    }
    var apiErrorInternal: String {
        localized("Something went wrong on our side. Try again later.", "Algo deu errado do nosso lado. Tente novamente mais tarde.")
    }
    var apiErrorInvalidInput: String {
        localized("Some information is invalid. Check it and try again.", "Algumas informações são inválidas. Confira e tente novamente.")
    }
    var apiErrorInvalidToken: String {
        localized("This link is invalid. Request a new one.", "Este link é inválido. Solicite um novo.")
    }
    var apiErrorReadingTransition: String {
        localized("That reading can't move to this state yet. Refresh and try again.", "Essa leitura ainda não pode mudar para esse estado. Atualize e tente novamente.")
    }
    var apiErrorInvalidInvite: String {
        localized("This invite is no longer available. Ask for a new one.", "Este convite não está mais disponível. Peça um novo.")
    }
    var apiErrorInviteRevoked: String {
        localized("The sender revoked this invite. Ask for a new one.", "Quem enviou revogou este convite. Peça um novo.")
    }
    var apiErrorAlreadyMember: String {
        localized("You are already in this club.", "Você já está neste clube.")
    }
    var apiErrorMembershipNotBlocked: String {
        localized("This member is not blocked anymore. Refresh the club.", "Este integrante não está mais bloqueado. Atualize o clube.")
    }
    var apiErrorMembershipNotFound: String {
        localized("This membership is no longer available. Refresh the club.", "Esta participação não está mais disponível. Atualize o clube.")
    }
    var apiErrorRoleChanged: String {
        localized("This member's role changed. Refresh and try again.", "A função deste integrante mudou. Atualize e tente novamente.")
    }
    var apiErrorNotFound: String {
        localized("That item is no longer available. Refresh and try again.", "Esse item não está mais disponível. Atualize e tente novamente.")
    }
    var apiErrorPasswordTooLong: String {
        localized("That password is too long. Choose a shorter one.", "Essa senha é longa demais. Escolha uma mais curta.")
    }
    var apiErrorPageCountExceeded: String {
        localized("That page is beyond this book's total. Choose an earlier page.", "Essa página ultrapassa o total do livro. Escolha uma página anterior.")
    }
    var apiErrorPageReactionLimit: String {
        localized(
            "You've reached the reaction limit for this book. Delete an existing reaction before adding another.",
            "Você atingiu o limite de reações deste livro. Exclua uma reação existente antes de adicionar outra."
        )
    }
    var apiErrorPageReactionMediaQuota: String {
        localized(
            "You've reached the media storage limit. Remove an existing image or GIF reaction, or publish text instead.",
            "Você atingiu o limite de armazenamento de mídia. Remova uma reação existente com imagem ou GIF, ou publique texto."
        )
    }
    var apiErrorPayloadTooLarge: String {
        localized("That file is too large. Choose a smaller one.", "Esse arquivo é grande demais. Escolha um menor.")
    }
    var apiErrorReadingConnected: String {
        localized("This reading is connected to a club and can't be changed here.", "Esta leitura está ligada a um clube e não pode ser alterada aqui.")
    }
    var apiErrorRoundDeadline: String {
        localized("This round's deadline does not allow that action yet.", "O prazo desta rodada ainda não permite essa ação.")
    }
    var apiErrorPollAlreadyOpen: String {
        localized("A poll is already open for this club. Finish it before starting another.", "Já existe uma votação aberta neste clube. Encerre-a antes de iniciar outra.")
    }
    var apiErrorPollBookConflict: String {
        localized("That book is already part of another poll choice. Refresh and try again.", "Esse livro já faz parte de outra opção de votação. Atualize e tente novamente.")
    }
    var apiErrorPollClosed: String {
        localized("This poll is already closed. Refresh to see the result.", "Esta votação já foi encerrada. Atualize para ver o resultado.")
    }
    var apiErrorPollNotFound: String {
        localized("This poll is no longer available. Refresh and try again.", "Esta votação não está mais disponível. Atualize e tente novamente.")
    }
    var apiErrorPollOptionNotFound: String {
        localized("That poll choice is no longer available. Refresh and try again.", "Essa opção de votação não está mais disponível. Atualize e tente novamente.")
    }
    var apiErrorRoundActive: String {
        localized("A round is already active for this club.", "Já existe uma rodada ativa neste clube.")
    }
    var apiErrorRoundBookConflict: String {
        localized("That book is already part of another round. Refresh and try again.", "Esse livro já faz parte de outra rodada. Atualize e tente novamente.")
    }
    var apiErrorRoundFinalized: String {
        localized("This round is already finished and can't be changed.", "Esta rodada já terminou e não pode ser alterada.")
    }
    var apiErrorRoundGateOpen: String {
        localized("Finish the current reading before completing this round.", "Conclua a leitura atual antes de finalizar esta rodada.")
    }
    var apiErrorRoundModeConflict: String {
        localized("That action doesn't match this club's reading mode.", "Essa ação não combina com o modo de leitura deste clube.")
    }
    var apiErrorRoundNotFound: String {
        localized("This round is no longer available. Refresh and try again.", "Esta rodada não está mais disponível. Atualize e tente novamente.")
    }
    var apiErrorRoundRequired: String {
        localized("This action requires a shared reading round.", "Esta ação exige uma rodada de leitura compartilhada.")
    }
    var apiErrorRoundScheduled: String {
        localized("This round is scheduled to start later.", "Esta rodada está agendada para começar mais tarde.")
    }
    var apiErrorTooManyRequests: String {
        localized("Too many requests. Wait a moment and try again.", "Muitas solicitações. Aguarde um momento e tente novamente.")
    }
    var apiErrorUnauthorized: String {
        localized("You don't have access to do that. Sign in again if needed.", "Você não tem acesso para fazer isso. Entre novamente, se necessário.")
    }
    var apiErrorUnsupportedMedia: String {
        localized("That format isn't supported. Choose a different file.", "Esse formato não é compatível. Escolha outro arquivo.")
    }
    var apiErrorUserBookConnected: String {
        localized("This book is connected to a club and can't be removed here.", "Este livro está ligado a um clube e não pode ser removido aqui.")
    }
    var apiErrorUserBookLimit: String {
        localized("Your library has reached its book limit.", "Sua biblioteca atingiu o limite de livros.")
    }
    var apiErrorUnknown: String {
        localized("We couldn't complete that. Try again later.", "Não foi possível concluir. Tente novamente mais tarde.")
    }

    // MARK: Reactions

    var reactionsTitle: String { localized("Reactions", "Reações") }
    var clubReactionsTitle: String { reactionsTitle }
    var bookClubReactionsAction: String { localized("Club reactions", "Reações do clube") }
    var reactionsSeeAll: String { localized("See all", "Ver todas") }
    func reactionsSeeAllCount(_ count: Int) -> String {
        localized("See all · \(count)", "Ver todas · \(count)")
    }
    var reactionsAdd: String { localized("Add reaction", "Adicionar reação") }
    var reactionsComposerTitle: String { localized("Capture the moment", "Guarde o momento") }
    var reactionsAudienceStep: String { localized("Who can see this?", "Quem pode ver isso?") }
    var reactionsAudienceOnlyYou: String { localized("Only you", "Somente você") }
    var reactionsAudienceEveryone: String { localized("Everyone", "Todos") }
    var reactionsAudiencePersonalized: String { localized("Personalized", "Personalizado") }
    var reactionsAudiencePersonalizedBody: String {
        localized("Choose the clubs that have this book.", "Escolha os clubes que têm este livro.")
    }
    var reactionsAudienceEveryoneBody: String {
        localized("Visible in all of your clubs that have this book.", "Visível em todos os seus clubes que têm este livro.")
    }
    var reactionsAudienceOnlyYouBody: String {
        localized("Only you can see this reaction.", "Somente você pode ver esta reação.")
    }
    var reactionsAudienceNoEligibleClubs: String {
        localized("This book isn't in any eligible club yet.", "Este livro ainda não está em nenhum clube elegível.")
    }
    var reactionsAudienceUnavailable: String {
        localized("Unavailable for this book", "Indisponível para este livro")
    }
    var reactionsAudienceRetry: String { localized("Retry loading clubs", "Tentar carregar clubes") }
    var reactionsAudienceLoadFailed: String { localized("Your clubs couldn't load. You can still keep this reaction private.", "Seus clubes não carregaram. Você ainda pode manter esta reação privada.") }
    var reactionsPagesStep: String { localized("Where did this happen?", "Onde isso aconteceu?") }
    var reactionsSinglePage: String { localized("Single page", "Uma página") }
    var reactionsPageRange: String { localized("Page range", "Intervalo de páginas") }
    func reactionsPageRange(_ start: Int, _ end: Int) -> String {
        localized("Pages \(start)–\(end)", "Páginas \(start)–\(end)")
    }
    func reactionsPageBounds(_ count: Int) -> String {
        localized("Choose from pages 1–\(count).", "Escolha entre as páginas 1–\(count).")
    }
    var reactionsStartPage: String { localized("Start page", "Página inicial") }
    var reactionsEndPage: String { localized("End page", "Página final") }
    var reactionsComposeStep: String { localized("What did this moment make you feel?", "O que esse momento fez você sentir?") }
    var reactionsComposePlaceholder: String { localized("Write a reaction…", "Escreva uma reação…") }
    var reactionsAddImage: String { localized("Add image", "Adicionar imagem") }
    var reactionsAddGIF: String { localized("Add GIF", "Adicionar GIF") }
    var reactionsAddEmoji: String { localized("Add emoji", "Adicionar emoji") }
    var reactionsEmojiPlaceholder: String { localized("Emoji", "Emoji") }
    var reactionsMediaAltText: String { localized("Describe this image", "Descreva esta imagem") }
    var reactionsMediaCaption: String { localized("Caption (optional)", "Legenda (opcional)") }
    var reactionsMediaTooLarge: String { localized("Choose a file smaller than 1 MB.", "Escolha um arquivo menor que 1 MB.") }
    var reactionsMediaLoadFailed: String { localized("That media couldn't be added. Try another file.", "Não foi possível adicionar essa mídia. Tente outro arquivo.") }
    var reactionsRemoveMedia: String { localized("Remove media", "Remover mídia") }
    var reactionsReviewStep: String { localized("Review reaction", "Revisar reação") }
    var reactionsReviewPublish: String { localized("Publish reaction", "Publicar reação") }
    var reactionsContinue: String { localized("Continue", "Continuar") }
    var reactionsBack: String { localized("Back", "Voltar") }
    var reactionsEdit: String { localized("Edit", "Editar") }
    var reactionsEmojiContent: String { localized("Emoji reaction", "Reação com emoji") }
    var reactionsMediaLoading: String { localized("Loading media", "Carregando mídia") }
    var reactionsContentRestricted: String { localized("Content unavailable", "Conteúdo indisponível") }
    func reactionsPageReactionAccessibility(author: String, page: Int) -> String {
        localized("\(author), page \(page)", "\(author), página \(page)")
    }
    var reactionsChooseReaction: String { localized("Choose a reaction", "Escolha uma reação") }
    var reactionsWholeBookOption: String { localized("Whole book", "Livro inteiro") }
    var reactionsSpecificPage: String { localized("Specific page", "Página específica") }
    var reactionsReadingPass: String { localized("Reading pass", "Leitura") }
    func reactionsPass(_ number: Int) -> String { localized("Reading pass \(number)", "Leitura \(number)") }
    var reactionsNoReadingPass: String { localized("Start a reading to attach a page", "Comece uma leitura para vincular uma página") }
    var reactionsCommentaryPlaceholder: String { localized("Commentary (optional)", "Comentário (opcional)") }
    var reactionsAudience: String { localized("Who can see it", "Quem pode ver") }
    var reactionsSaved: String { localized("Reaction saved", "Reação salva") }
    var reactionsFirstSaved: String { localized("First reaction posted 🎉", "Primeira reação publicada 🎉") }
    var reactionsSaveFailed: String { localized("We couldn't save this reaction. Try again.", "Não foi possível salvar esta reação. Tente de novo.") }
    var reactionsPageInvalid: String { localized("Enter pages between 1 and the end of the book.", "Digite páginas entre 1 e o fim do livro.") }
    var reactionsYours: String { localized("Yours", "Suas") }
    var reactionsYou: String { localized("You", "Você") }
    var reactionsClub: String { localized("Club", "Clube") }
    var reactionsOpen: String { localized("Open reactions", "Abrir reações") }
    var reactionsOpenBody: String {
        localized("See your reactions, grouped by page.", "Veja suas reações, agrupadas por página.")
    }
    var reactionsCommentaryPresent: String { localized("Commentary included", "Com comentário") }
    var reactionsCommentaryAbsent: String { localized("No commentary", "Sem comentário") }
    func reactionsRowAccessibilityLabel(author: String, reaction: String, page: String) -> String {
        localized("\(author), \(reaction), \(page)", "\(author), \(reaction), \(page)")
    }
    var reactionsBookLoading: String { localized("Book", "Livro") }
    var reactionExcited: String { localized("Excited", "Empolgado") }
    var reactionMoved: String { localized("Moved", "Comovido") }
    var reactionSurprised: String { localized("Surprised", "Surpreso") }
    var reactionConfused: String { localized("Confused", "Confuso") }
    var reactionSad: String { localized("Sad", "Triste") }
    var reactionUnknown: String { localized("Reaction", "Reação") }
    var reactionsFilter: String { localized("Filter reactions", "Filtrar reações") }
    var reactionsFilterAll: String { localized("All", "Todas") }
    var reactionsFilterShared: String { localized("Shared", "Compartilhadas") }
    var reactionsFilterPrivate: String { localized("Private", "Privadas") }
    var reactionsSort: String { localized("Sort reactions", "Ordenar reações") }
    var reactionsBookOrder: String { localized("Book order", "Ordem do livro") }
    var reactionsLatestFirst: String { localized("Latest first", "Mais recentes") }
    var reactionsJumpToPage: String { localized("Jump to page", "Ir para a página") }
    var reactionsJump: String { localized("Jump", "Ir") }
    var reactionsPagePlaceholder: String { localized("Page number", "Número da página") }
    func reactionsJumpBody(_ total: Int) -> String {
        localized("Choose a page from 0 to \(total).", "Escolha uma página de 0 a \(total).")
    }
    func reactionsPage(_ page: Int) -> String {
        localized("Page \(page)", "Página \(page)")
    }
    var reactionsWholeBook: String { localized("Whole book", "Livro inteiro") }
    func reactionsCount(_ count: Int) -> String {
        let noun = count == 1
            ? localized("reaction", "reação")
            : localized("reactions", "reações")
        return "\(count) \(noun)"
    }
    func reactionsGroupAccessibility(_ count: Int, isExpanded: Bool) -> String {
        let state = isExpanded ? localized("expanded", "expandido") : localized("collapsed", "recolhido")
        return localized("\(reactionsCount(count)), \(state)", "\(reactionsCount(count)), \(state)")
    }
    func reactionsViewMore(_ count: Int) -> String {
        localized("View \(count) more", "Ver mais \(count)")
    }
    var reactionsEmptyTitle: String { localized("No reactions yet", "Ainda não há reações") }
    var reactionsYoursEmptyBody: String {
        localized("Reactions you save for this book will appear here.", "As reações que você salvar para este livro aparecerão aqui.")
    }
    var reactionsClubEmptyBody: String {
        localized("Reactions from this book will show up here.", "As reações deste livro vão aparecer aqui.")
    }
    var reactionsLoadFailed: String {
        localized("We couldn't load reactions. Try again.", "Não foi possível carregar as reações. Tente de novo.")
    }
    var reactionsLoading: String { localized("Loading reactions", "Carregando reações") }
    var reactionsChooseClub: String { localized("Choose a club", "Escolha um clube") }
    var reactionsChangePrivacy: String { localized("Change reaction privacy", "Alterar privacidade da reação") }
    var reactionsMoreActions: String { localized("More reaction actions", "Mais ações da reação") }
    var reactionsHide: String { localized("Hide from this club", "Ocultar deste clube") }
    var reactionsReport: String { localized("Report reaction", "Denunciar reação") }
    var reactionsDeleteAction: String { localized("Delete reaction", "Excluir reação") }
    var reactionsDeleteTitle: String { localized("Delete this reaction?", "Excluir esta reação?") }
    var reactionsDeleteBody: String {
        localized("Your commentary stays unless it is empty.", "Seu comentário permanece, a menos que esteja vazio.")
    }
    var reactionsPageReactionDeleteBody: String {
        localized(
            "This page reaction and its text or media will be removed.",
            "Esta reação de página e seu texto ou mídia serão removidos."
        )
    }
    var reactionsDeleted: String { localized("Reaction deleted", "Reação excluída") }
    var reactionsDeleteFailed: String {
        localized("We couldn't delete this reaction. Try again.", "Não foi possível excluir esta reação. Tente de novo.")
    }
    var reactionsHidden: String { localized("Reaction hidden from this club", "Reação ocultada deste clube") }
    var reactionsHideFailed: String {
        localized("We couldn't hide this reaction. Try again.", "Não foi possível ocultar esta reação. Tente de novo.")
    }
    var reactionsPrivacySaved: String { localized("Reaction privacy saved", "Privacidade da reação salva") }
    var reactionsPrivacySaveFailed: String {
        localized("Couldn't save reaction privacy", "Não foi possível salvar a privacidade da reação")
    }
    func reactionsNoPage(_ page: Int) -> String {
        localized("No reactions on page \(page)", "Nenhuma reação na página \(page)")
    }
    var reactionsShowAll: String { localized("Show all reactions", "Mostrar todas as reações") }

    // MARK: Club reactions

    // MARK: Club join feedback

    func clubJoinedToast(_ clubName: String) -> String {
        localized(
            "You're in — welcome to \(clubName)",
            "Você entrou — boas-vindas a \(clubName)"
        )
    }

    private func localized(_ english: String, _ portuguese: String) -> String {
        language == .englishUS ? english : portuguese
    }
}
