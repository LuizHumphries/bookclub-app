import Foundation
import SwiftUI

extension BookclubCopy {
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
}
