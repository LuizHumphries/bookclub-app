import Foundation
import Observation

enum AppLanguage: String, CaseIterable, Identifiable, Sendable {
    case englishUS = "en-US"
    case portugueseBR = "pt-BR"

    var id: String { rawValue }

    var locale: Locale {
        Locale(identifier: rawValue)
    }

    var displayName: String {
        switch self {
        case .englishUS:
            return "English (US)"
        case .portugueseBR:
            return "Português (Brasil)"
        }
    }
}

@MainActor
@Observable
final class AppSettings {
    private static let languageKey = "bookclub.language"

    @ObservationIgnored private let defaults: UserDefaults

    var language: AppLanguage {
        didSet {
            defaults.set(language.rawValue, forKey: Self.languageKey)
        }
    }

    init(defaults: UserDefaults = .standard) {
        self.defaults = defaults

        if let storedValue = defaults.string(forKey: Self.languageKey),
           let storedLanguage = AppLanguage(rawValue: storedValue) {
            language = storedLanguage
        } else if Locale.preferredLanguages.first?.lowercased().hasPrefix("pt") == true {
            language = .portugueseBR
        } else {
            language = .englishUS
        }
    }
}

struct BookclubCopy {
    let language: AppLanguage

    var landingSection: String { localized("YOUR READING SPACE", "SEU ESPAÇO DE LEITURA") }
    var landingContext: String { localized("READ TOGETHER", "LER JUNTO") }
    var landingTitle: String { localized("A library for your reading life.", "Uma biblioteca para a sua vida de leitura.") }
    var landingSubtitle: String {
        localized(
            "Organize the books you want to read, follow your progress, and read alongside the people who matter.",
            "Organize os livros que você quer ler, acompanhe seu progresso e leia junto com as pessoas que importam."
        )
    }
    var signInAction: String { localized("SIGN IN", "ENTRAR") }
    var createAccountAction: String { localized("CREATE ACCOUNT", "CRIAR CONTA") }
    var landingFooterTitle: String { localized("READ MORE, TOGETHER", "LER MAIS, JUNTOS") }
    var landingFooterSubtitle: String { localized("Your library, your progress, your people.", "Sua biblioteca, seu progresso, suas pessoas.") }

    var signInSection: String { localized("RETURN TO YOUR SHELVES", "VOLTE PARA SUAS ESTANTES") }
    var signInTitle: String { localized("Welcome back.", "Bem-vindo de volta.") }
    var signInSubtitle: String {
        localized(
            "Your shelves are waiting exactly where you left them.",
            "Suas estantes estão esperando por você, exatamente como você deixou."
        )
    }
    var emailLabel: String { localized("EMAIL ADDRESS", "ENDEREÇO DE E-MAIL") }
    var emailPlaceholder: String { localized("you@example.com", "voce@exemplo.com") }
    var passwordLabel: String { localized("PASSWORD", "SENHA") }
    var passwordPlaceholder: String { localized("Enter your password", "Digite sua senha") }
    var signInForgotPassword: String { localized("Forgot your password?", "Esqueceu sua senha?") }
    var newToBookclub: String { localized("NEW TO BOOKCLUB?", "NOVO NO BOOKCLUB?") }
    var createAccountLink: String { localized("Create an account", "Criar uma conta") }
    var signInNavigationTitle: String { localized("Sign in", "Entrar") }
    var backToWelcome: String { localized("Back to welcome", "Voltar para a apresentação") }

    var createSection: String { localized("START YOUR LIBRARY", "COMECE SUA BIBLIOTECA") }
    var createTitle: String { localized("Make room for the books that matter.", "Abra espaço para os livros que importam.") }
    var createSubtitle: String {
        localized(
            "Create a place for your library, your progress, and the people you read with.",
            "Crie um espaço para sua biblioteca, seu progresso e as pessoas com quem você lê."
        )
    }
    var nameLabel: String { localized("YOUR NAME", "SEU NOME") }
    var namePlaceholder: String { localized("What should we call you?", "Como devemos chamar você?") }
    var passwordMinimumPlaceholder: String { localized("At least 8 characters", "Pelo menos 8 caracteres") }
    var confirmPasswordLabel: String { localized("CONFIRM PASSWORD", "CONFIRME A SENHA") }
    var confirmPasswordPlaceholder: String { localized("Repeat your password", "Repita sua senha") }
    var createTerms: String {
        localized(
            "By continuing, you agree to our terms of use.",
            "Ao continuar, você concorda com nossos termos de uso."
        )
    }
    var alreadyHaveAccount: String { localized("ALREADY HAVE AN ACCOUNT?", "JÁ TEM UMA CONTA?") }
    var signInInstead: String { localized("Sign in instead", "Entrar") }
    var createNavigationTitle: String { localized("Create account", "Criar conta") }

    var resetSection: String { localized("RESET YOUR PASSWORD", "REDEFINA SUA SENHA") }
    var resetTitle: String { localized("A way back to your shelves.", "Um caminho de volta para suas estantes.") }
    var resetSubtitle: String {
        localized(
            "Enter your email and we will send a secure link if an account is registered there.",
            "Digite seu e-mail e enviaremos um link seguro caso exista uma conta cadastrada."
        )
    }
    var sendResetLink: String { localized("SEND RESET LINK", "ENVIAR LINK DE REDEFINIÇÃO") }
    var resetSecurityNote: String {
        localized(
            "We never disclose whether an account exists for an email address.",
            "Nunca informamos se existe uma conta para um endereço de e-mail."
        )
    }
    var resetNavigationTitle: String { localized("Reset password", "Redefinir senha") }

    var verificationSection: String { localized("ONE LAST DETAIL", "SÓ FALTA UM DETALHE") }
    var verificationTitle: String { localized("Check your inbox.", "Confira sua caixa de entrada.") }
    var verificationSubtitle: String {
        localized(
            "We will send a verification link to your email address before you start using Bookclub.",
            "Enviaremos um link de verificação para seu e-mail antes de você começar a usar o Bookclub."
        )
    }
    var verificationNote: String {
        localized(
            "Open the link in the message to confirm your email address.",
            "Abra o link recebido para confirmar seu endereço de e-mail."
        )
    }
    var returnToSignIn: String { localized("RETURN TO SIGN IN", "VOLTAR PARA ENTRAR") }
    var verificationNavigationTitle: String { localized("Verify email", "Verificar e-mail") }

    var settingsSection: String { localized("PERSONALIZE BOOKCLUB", "PERSONALIZE O BOOKCLUB") }
    var settingsTitle: String { localized("Settings", "Configurações") }
    var settingsSubtitle: String {
        localized(
            "Choose how Bookclub speaks to you.",
            "Escolha como o Bookclub fala com você."
        )
    }
    var languageLabel: String { localized("LANGUAGE", "IDIOMA") }
    var languageDescription: String {
        localized(
            "Your language choice is saved on this device.",
            "Sua escolha de idioma fica salva neste dispositivo."
        )
    }

    var enterValidEmail: String { localized("Enter a valid email address.", "Digite um endereço de e-mail válido.") }
    var enterPassword: String { localized("Enter your password.", "Digite sua senha.") }
    var enterName: String { localized("Enter your name.", "Digite seu nome.") }
    var passwordTooShort: String { localized("Use a password with at least 8 characters.", "Use uma senha com pelo menos 8 caracteres.") }
    var passwordsDoNotMatch: String { localized("Passwords do not match.", "As senhas não coincidem.") }
    var signInReady: String {
        localized(
            "Your details look good.",
            "Seus dados parecem corretos."
        )
    }
    func signedIn(_ name: String) -> String {
        localized("Welcome back, \(name).", "Bem-vindo de volta, \(name).")
    }
    var authRequestFailed: String {
        localized(
            "We could not complete that request. Please try again.",
            "Não foi possível concluir a solicitação. Tente novamente."
        )
    }
    var sessionTokenMissing: String {
        localized(
            "The server did not return a session token. Please try again.",
            "O servidor não retornou um token de sessão. Tente novamente."
        )
    }
    var resetRequested: String {
        localized(
            "If an account exists for this address, a reset link will be sent.",
            "Se existir uma conta para este endereço, um link de redefinição será enviado."
        )
    }

    private func localized(_ english: String, _ portuguese: String) -> String {
        language == .englishUS ? english : portuguese
    }
}
