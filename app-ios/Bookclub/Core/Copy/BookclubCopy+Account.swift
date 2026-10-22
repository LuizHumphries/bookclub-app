import Foundation
import SwiftUI

extension BookclubCopy {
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
    var accountSectionData: String { localized("Your data", "Seus dados") }
    var accountSectionDanger: String { localized("Account", "Conta") }

    var accountExportRow: String { localized("Request a copy of your data", "Solicitar uma cópia dos seus dados") }
    var accountExportChooseFormatTitle: String { localized("Choose a file format", "Escolha um formato de arquivo") }
    var accountExportCSV: String { localized("CSV spreadsheet", "Planilha CSV") }
    var accountExportJSON: String { localized("JSON file", "Arquivo JSON") }
    var accountExportFormatMessage: String {
        localized(
            "We'll email the file to your verified address. Profile photos and reaction images or GIFs aren't included.",
            "Enviaremos o arquivo para seu e-mail verificado. Fotos de perfil e mídias de reação não estão incluídas."
        )
    }
    func accountExportDeliveryNote(email: String) -> String {
        localized("We'll email the file to your verified address: \(email)", "Enviaremos o arquivo para seu e-mail verificado: \(email)")
    }
    var accountExportVerificationRequired: String {
        localized("Verify your email before requesting an export.", "Verifique seu e-mail antes de solicitar a exportação.")
    }
    var accountExportPending: String { localized("Preparing your export…", "Preparando sua exportação…") }
    var accountExportLoading: String { localized("Checking your latest request…", "Verificando sua solicitação mais recente…") }
    var accountExportSent: String { localized("Your data export is on its way by email.", "Sua exportação está a caminho por e-mail.") }
    var accountExportFailed: String { localized("We couldn't send your export. Your 24-hour request limit still applies.", "Não foi possível enviar sua exportação. O limite de 24 horas continua valendo.") }
    var accountExportDailyCapacityReached: String { localized("Export requests are at today's processing limit. Your 24-hour request cooldown still applies.", "As solicitações de exportação atingiram o limite de processamento de hoje. O intervalo de 24 horas continua valendo.") }
    var accountExportTooLarge: String { localized("This export is too large to email. Your 24-hour request limit still applies.", "Esta exportação é grande demais para enviar por e-mail. O limite de 24 horas continua valendo.") }
    var accountExportDeliveryUnknown: String { localized("We couldn't confirm delivery. Check your inbox; the 24-hour request limit still applies.", "Não foi possível confirmar o envio. Confira sua caixa de entrada; o limite de 24 horas continua valendo.") }
    var accountExportStatusUnavailable: String { localized("The latest export status is unavailable.", "O status da exportação mais recente está indisponível.") }
    var accountExportRequestFailed: String { localized("We couldn't request the export. Try again after checking your latest status.", "Não foi possível solicitar a exportação. Confira o status mais recente antes de tentar de novo.") }
    var accountExportRefreshStatus: String { localized("Check export status", "Verificar status da exportação") }
    var accountExportCooldownPrefix: String { localized("You can request another export after ", "Você poderá solicitar outra exportação depois de ") }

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
    /// Labels under the month's two big numbers; the numerals are rendered separately.
    func streakMonthStatLabels(readingDays: Int, pages: Int) -> (readingDays: String, pages: String) {
        let daysLabel = readingDays == 1
            ? localized("reading day", "dia de leitura")
            : localized("reading days", "dias de leitura")
        let pagesLabel = pages == 1
            ? localized("page", "página")
            : localized("pages", "páginas")
        return (daysLabel, pagesLabel)
    }
    /// Label under the flame and streak count in the month summary.
    func streakStatLabel(days: Int) -> String {
        days == 1
            ? localized("day streak", "dia de sequência")
            : localized("day streak", "dias de sequência")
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
}
