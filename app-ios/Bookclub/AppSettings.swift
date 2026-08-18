import Foundation
import Observation
import SwiftUI
import UIKit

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
    case system
    case light
    case dark

    var id: String { rawValue }

    var colorScheme: ColorScheme? {
        switch self {
        case .system: return nil
        case .light: return .light
        case .dark: return .dark
        }
    }
}

/// The home-screen icons the reader can pick between.
///
/// `reader` is the primary icon in the asset catalog, so it has no alternate name —
/// that is how UIKit spells "go back to the default".
enum AppIcon: String, CaseIterable, Identifiable, Sendable {
    case reader
    case room

    var id: String { rawValue }

    var alternateName: String? {
        switch self {
        case .reader: return nil
        case .room: return "AppIconRoom"
        }
    }

    /// The square artwork used to preview the choice inside the app.
    var previewAsset: String {
        switch self {
        case .reader: return "BrandMark"
        case .room: return "RoomMark"
        }
    }

    static func forAlternateName(_ name: String?) -> AppIcon {
        allCases.first { $0.alternateName == name } ?? .reader
    }
}

enum ProfileImageError: Error {
    case unreadable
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

/// The reader's profile picture, on this device only.
///
/// The API has no avatar or profile endpoint (see `CONTEXT.md`), so the picture
/// cannot follow the account to another device. When an upload endpoint lands, this
/// becomes its local cache instead of its only home.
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
        theme = defaults.string(forKey: Key.theme).flatMap(AppTheme.init(rawValue:)) ?? .system
        icon = .forAlternateName(UIApplication.shared.alternateIconName)
        profileImage = profileImages.load().flatMap(UIImage.init(data:))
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
            "By creating an account you accept our terms of use.",
            "Ao criar a conta você aceita nossos termos de uso."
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

    // MARK: Email verification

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

    // MARK: Home

    func homeGreeting(_ name: String) -> String {
        localized("Hi, \(name)", "Oi, \(name)")
    }
    var homeWelcomeTitle: String {
        localized("Your library is empty.", "Sua biblioteca está vazia.")
    }
    var homeWelcomeSubtitle: String {
        localized(
            "Add what you're reading now. Bookclub keeps the page you're on and the notes you take.",
            "Adicione o que você está lendo agora. O Bookclub guarda a página em que você parou e as suas anotações."
        )
    }
    var addFirstBook: String { localized("Add a book", "Adicionar livro") }
    var browseClubs: String { localized("Browse clubs", "Ver clubes") }

    var clubsSection: String { localized("Your clubs", "Seus clubes") }

    var noClubsTitle: String { localized("No clubs yet", "Nenhum clube ainda") }
    var noClubsBody: String {
        localized(
            "A club is a few people reading the same book at the same pace.",
            "Um clube é um grupo lendo o mesmo livro no mesmo ritmo."
        )
    }

    // MARK: Tabs

    var tabHome: String { localized("Home", "Início") }
    var tabAccount: String { localized("Account", "Conta") }

    // MARK: Account

    var accountTitle: String { localized("Account", "Conta") }
    var accountSubtitle: String {
        localized("You're signed in as:", "Você está conectado como:")
    }
    var signOutAction: String { localized("Log out", "Sair da conta") }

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

    var preferencesTitle: String { localized("Preferences", "Preferências") }

    var languageLabel: String { localized("Language", "Idioma") }
    var languageNote: String {
        localized(
            "Starts from where you are. Change it whenever you like.",
            "Começa pelo seu país. Você pode mudar quando quiser."
        )
    }

    var themeLabel: String { localized("Theme", "Tema") }
    var themeSystem: String { localized("System", "Sistema") }
    var themeLight: String { localized("Light", "Claro") }
    var themeDark: String { localized("Dark", "Escuro") }

    var appIconLabel: String { localized("App icon", "Ícone do app") }
    var appIconReader: String { localized("Reader", "Leitora") }
    var appIconRoom: String { localized("Reading room", "Sala de leitura") }
    var appIconUnavailable: String {
        localized(
            "This device can't change the app icon.",
            "Este aparelho não permite trocar o ícone do app."
        )
    }

    var photoTitle: String { localized("Your photo", "Sua foto") }
    var photoAdd: String { localized("Choose photo", "Escolher foto") }
    var photoChange: String { localized("Change photo", "Trocar foto") }
    var photoRemove: String { localized("Remove photo", "Remover foto") }
    var photoLocalNote: String {
        localized(
            "Your photo stays on this phone — we can't sync it to your account yet.",
            "Sua foto fica só neste celular — ainda não dá para sincronizar com sua conta."
        )
    }
    var photoFailed: String {
        localized(
            "We couldn't save that photo. Pick another one.",
            "Não foi possível salvar essa foto. Escolha outra."
        )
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
            "Confirm your email first — check the link we sent you.",
            "Confirme seu e-mail primeiro — abra o link que enviamos."
        )
    }
    var authRequestFailed: String {
        localized(
            "We couldn't finish that. Check your connection and try again.",
            "Não foi possível concluir. Confira sua conexão e tente de novo."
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

    private func localized(_ english: String, _ portuguese: String) -> String {
        language == .englishUS ? english : portuguese
    }
}
