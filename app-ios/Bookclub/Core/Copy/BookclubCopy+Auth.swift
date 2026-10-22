import Foundation
import SwiftUI

extension BookclubCopy {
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
            "Accept the current Terms and Community Standards to create an account. The Privacy Policy is separate.",
            "Aceite os Termos e padrões da comunidade atuais para criar sua conta. A Política de Privacidade é separada."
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
}
