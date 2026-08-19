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
        theme = defaults.string(forKey: Key.theme).flatMap(AppTheme.init(rawValue:)) ?? .light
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

    var homeReadingSection: String { localized("Reading now", "Lendo agora") }
    var homeClubSection: String { localized("Your club", "Seu clube") }
    var homeStatsSection: String { localized("Your reading", "Sua leitura") }
    var homeStatsReading: String { localized("On the go", "Em andamento") }
    var homeStatsWantToRead: String { localized("Want to read", "Quero ler") }
    var homeStatsFinished: String { localized("Finished", "Concluídos") }
    var homeStatsPages: String { localized("Pages read", "Páginas lidas") }

    /// One word, because a toast is read on the way past it.
    var savedToast: String { localized("Saved", "Salvo") }

    func homePageOf(_ page: Int, _ total: Int) -> String {
        localized("Page \(page) of \(total)", "Página \(page) de \(total)")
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

    func clubMemberCount(_ count: Int) -> String {
        if count == 1 {
            return localized("1 member", "1 integrante")
        }
        return localized("\(count) members", "\(count) integrantes")
    }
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
        localized("No book chosen yet", "Nenhum livro escolhido ainda")
    }

    // MARK: Clubs
    //
    // A club is created or joined with an invite. There is no directory to browse and
    // no public search — never offer one.

    var clubsTitle: String { localized("Clubs", "Clubes") }
    var clubsCreateAction: String { localized("Create a club", "Criar clube") }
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
    var libraryFilterReading: String { localized("Reading", "Lendo") }
    var libraryFilterWantToRead: String { localized("Want to read", "Quero ler") }
    var libraryFilterFinished: String { localized("Finished", "Concluídos") }
    var libraryFilterAll: String { localized("All", "Todos") }
    var libraryEmptyTitle: String {
        localized("Your library is empty", "Sua biblioteca está vazia")
    }
    var libraryEmptyBody: String {
        localized(
            "Every book you add lands here, with the page you're on and the notes you took.",
            "Todo livro que você adiciona fica aqui, com a página atual e as suas anotações."
        )
    }
    var libraryFilterEmpty: String {
        localized("Nothing here yet.", "Nada aqui ainda.")
    }
    var libraryFinishedBadge: String { localized("Finished", "Concluído") }
    var libraryLoadFailed: String {
        localized(
            "Your library didn't load. Pull to try again.",
            "Sua biblioteca não carregou. Puxe para tentar de novo."
        )
    }
    var libraryRetry: String { localized("Try again", "Tentar de novo") }

    // MARK: Book

    var bookUpdatePrompt: String { localized("Where did you stop?", "Onde você parou?") }
    var bookStartPrompt: String { localized("Start reading", "Começar a ler") }
    var bookSavePage: String { localized("Save", "Salvar") }
    var bookFinishAction: String { localized("I finished it", "Terminei") }
    var bookFinishedTitle: String { localized("You finished this book", "Você terminou este livro") }
    func bookFinishedIn(_ duration: String) -> String {
        localized("Read in \(duration)", "Lido em \(duration)")
    }
    var bookFinishedNoDuration: String { localized("Finished", "Concluído") }
    var bookCelebrationTitle: String {
        localized("That was a good one.", "Essa foi boa.")
    }
    var bookCelebrationBody: String {
        localized(
            "Your finished books are waiting in the library.",
            "Seus livros concluídos estão esperando na biblioteca."
        )
    }
    var bookCelebrationDone: String { localized("Done", "Pronto") }
    var bookFinishedEditable: String {
        localized(
            "Your rating and notes are still editable.",
            "Sua nota e suas anotações continuam editáveis."
        )
    }
    var bookStartAgain: String { localized("Start again", "Começar de novo") }
    var bookReadingHistoryTitle: String { localized("Reading history", "Histórico de leitura") }
    func bookPreviousReading(_ number: Int) -> String {
        localized("Previous reading \(number)", "Leitura anterior \(number)")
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
    var bookNotesTitle: String { localized("Your notes", "Suas anotações") }
    var bookNotesEmpty: String {
        localized(
            "What do you have to say about this book?",
            "O que você tem a dizer sobre este livro?"
        )
    }
    var bookNotePlaceholder: String { localized("Write a note", "Escreva uma anotação") }
    var bookAddNote: String { localized("Add note", "Adicionar anotação") }
    var bookDeleteNote: String { localized("Delete note", "Excluir anotação") }

    var bookStatusReading: String { localized("Reading", "Lendo") }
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
    var searchPlaceholder: String {
        localized("Title or author", "Título ou autor")
    }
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
    var searchAdded: String { localized("In your library", "Na sua biblioteca") }
    var searchLoadMore: String { localized("Show more", "Mostrar mais") }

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
    var accountSectionDanger: String { localized("Account", "Conta") }

    var accountNameRow: String { localized("Name", "Nome") }
    var accountEmailRow: String { localized("Email", "E-mail") }
    var accountEmailVerified: String { localized("Verified", "Verificado") }
    var accountEmailUnverified: String { localized("Not verified", "Não verificado") }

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
    var twoFactorRow: String {
        localized("Two-factor (2FA)", "Autenticação 2FA")
    }
    var comingSoonValue: String { localized("Soon", "Em breve") }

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

    var languageLabel: String { localized("Language", "Idioma") }
    var themeLabel: String { localized("Theme", "Tema") }
    var themeLight: String { localized("Light", "Claro") }
    var themeDark: String { localized("Dark", "Escuro") }

    var photoLabel: String { localized("Photo", "Foto") }
    var photoAdd: String { localized("Choose photo", "Escolher foto") }
    var photoChange: String { localized("Change photo", "Trocar foto") }
    var photoRemove: String { localized("Remove photo", "Remover foto") }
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
