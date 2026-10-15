import Foundation
import SwiftUI

extension BookclubCopy {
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
}
