import Foundation
import SwiftUI

extension BookclubCopy {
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
}
