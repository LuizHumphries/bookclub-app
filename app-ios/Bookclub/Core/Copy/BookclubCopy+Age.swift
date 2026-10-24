import Foundation

extension BookclubCopy {
    // MARK: Birth-date step (sign-up)

    var ageStepTitle: String { localized("When were you born?", "Quando você nasceu?") }
    var ageStepSubtitle: String {
        localized(
            "Bookclub is for readers 16 and older. We only keep your birth month and year.",
            "O Bookclub é para leitores a partir de 16 anos. Guardamos apenas o mês e o ano do seu nascimento."
        )
    }
    var ageMonthLabel: String { localized("Month", "Mês") }
    var ageYearLabel: String { localized("Year", "Ano") }
    var ageSelectPlaceholder: String { localized("Select", "Selecione") }
    var ageContinueAction: String { localized("Continue", "Continuar") }
    var ageStepPrivacyNote: String {
        localized(
            "We use this to set the right defaults for your account. We never show it to other readers.",
            "Usamos isso para definir os padrões certos da sua conta. Nunca mostramos para outros leitores."
        )
    }

    // MARK: Under-16 screen

    var ageUnderTitle: String { localized("Bookclub isn't available yet", "O Bookclub ainda não está disponível") }
    var ageUnderBody: String {
        localized(
            "Bookclub is for readers 16 and older, so we can't create an account right now. We haven't kept anything you entered. We'd love to see you here when you're older.",
            "O Bookclub é para leitores a partir de 16 anos, então não podemos criar uma conta agora. Não guardamos nada do que você informou. Vamos adorar te receber quando você tiver idade."
        )
    }
    var ageUnderAction: String { localized("Back to start", "Voltar ao início") }

    // MARK: Confirm sheet (existing accounts)

    var ageConfirmTitle: String { localized("Confirm your birth date", "Confirme sua data de nascimento") }
    var ageConfirmBody: String {
        localized(
            "To keep using Bookclub we need your birth month and year. You can only set it once.",
            "Para continuar usando o Bookclub precisamos do mês e do ano do seu nascimento. Você só pode informar uma vez."
        )
    }
    var ageConfirmAction: String { localized("Confirm", "Confirmar") }

    // MARK: Settings protections

    var accountSectionProtections: String { localized("Protections", "Proteções") }
    var protectionsQuietHoursTitle: String { localized("Quiet hours", "Horário de silêncio") }
    var protectionsQuietHoursNote: String {
        localized("Notifications pause overnight.", "As notificações pausam durante a noite.")
    }
    var protectionsLeaderboardTitle: String { localized("Club leaderboard", "Ranking do clube") }
    var protectionsLeaderboardNote: String {
        localized("Whether you appear in club rankings.", "Se você aparece nos rankings do clube.")
    }
    var protectionsOnValue: String { localized("On", "Ativado") }
    var protectionsOffValue: String { localized("Off", "Desativado") }
    var protectionsVisibleValue: String { localized("Visible", "Visível") }
    var protectionsHiddenValue: String { localized("Hidden", "Oculto") }

    // MARK: Errors

    var apiErrorAgeRequired: String {
        localized("Confirm your birth date to continue.", "Confirme sua data de nascimento para continuar.")
    }
    var apiErrorAgeAlreadySet: String {
        localized("Your birth date is already set.", "Sua data de nascimento já foi informada.")
    }
    var apiErrorPurchaseBlocked: String {
        localized("Purchases aren't available for this account.", "Compras não estão disponíveis para esta conta.")
    }
}
