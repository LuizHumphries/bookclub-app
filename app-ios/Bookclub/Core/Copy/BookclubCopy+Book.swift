import Foundation
import SwiftUI

extension BookclubCopy {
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
}
