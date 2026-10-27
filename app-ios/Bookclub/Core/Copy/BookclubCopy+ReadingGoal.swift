import Foundation
import SwiftUI

extension BookclubCopy {
    // MARK: Reading goal

    var readingGoalTitle: String { localized("Reading goal", "Meta de leitura") }
    var readingGoalLoading: String { localized("Loading your reading goal", "Carregando sua meta de leitura") }
    var readingGoalFailedBody: String {
        localized(
            "We couldn't load your reading goal. Check your connection and try again.",
            "Não foi possível carregar sua meta de leitura. Confira sua conexão e tente de novo."
        )
    }
    var readingGoalSaveFailed: String {
        localized(
            "We couldn't save your goal. Try again.",
            "Não foi possível salvar sua meta. Tente de novo."
        )
    }
    var readingGoalReached: String { localized("Goal reached", "Meta alcançada") }
    var readingGoalInProgress: String { localized("In progress", "Em andamento") }
    var readingGoalSetAction: String { localized("Choose books", "Escolher livros") }
    var readingGoalEditAction: String { localized("Manage books", "Gerenciar livros") }
    var readingGoalSaveAction: String { localized("Save goal", "Salvar meta") }
    var readingGoalRemoveAction: String { localized("Remove goal", "Remover meta") }
    var readingGoalBooksField: String { localized("Books", "Livros") }
    var readingGoalPreviousYear: String { localized("Previous year", "Ano anterior") }
    var readingGoalNextYear: String { localized("Next year", "Próximo ano") }
    var readingGoalChooseBooks: String { localized("Choose books", "Escolher livros") }
    var readingGoalAddBook: String { localized("Add book", "Adicionar livro") }
    var readingGoalAddAction: String { localized("Add", "Adicionar") }
    var readingGoalAddToGoal: String { localized("Add to reading goal", "Adicionar à meta de leitura") }
    var readingGoalAddedToGoal: String { localized("In your reading goal", "Na sua meta de leitura") }
    var readingGoalAddSearchTitle: String { localized("Add a book to your goal", "Adicionar livro à meta") }
    var readingGoalAddSearchFailed: String { localized("The book is in your library, but couldn't be added to your goal. Try again.", "O livro está na biblioteca, mas não foi possível adicioná-lo à meta. Tente de novo.") }
    var readingGoalAddSavesDraft: String { localized("Adding a book also saves your changes to this goal.", "Ao adicionar um livro, suas alterações nesta meta também serão salvas.") }
    var readingGoalSelectedBooks: String { localized("Goals", "Livros") }
    var readingGoalToReadTab: String { localized("To read", "Para ler") }
    var readingGoalReadTab: String { localized("Read", "Lidos") }
    var readingGoalNoBooksToRead: String { localized("No books left to read in this goal.", "Nenhum livro para ler nesta meta.") }
    var readingGoalNoBooksRead: String { localized("No goal books finished in the selected year.", "Nenhum livro da meta concluído no ano selecionado.") }
    var readingGoalNoSelectedBooks: String { localized("Choose books from your library for this goal.", "Escolha livros da sua biblioteca para esta meta.") }
    var readingGoalNoLibraryBooks: String { localized("Add books to your library to choose them here.", "Adicione livros à biblioteca para escolhê-los aqui.") }
    var readingGoalSelectionLimit: String { localized("Choose up to 500 books. Remove a book to choose another.", "Escolha até 500 livros. Remova um livro para escolher outro.") }
    var readingGoalShowMore: String { localized("Show more", "Ver mais") }

    func readingGoalHomeTitle(_ year: Int) -> String {
        localized("Your \(year) reading goal", "Sua meta de leitura de \(year)")
    }

    func readingGoalInvitation(_ year: Int) -> String {
        localized(
            "Choose the books you'd like to finish in \(year).",
            "Escolha os livros que você quer ler em \(year)."
        )
    }

    func readingGoalNoGoal(_ year: Int) -> String {
        localized("No goal set for \(year).", "Nenhuma meta definida para \(year).")
    }

    func readingGoalEditorTitle(_ year: Int) -> String {
        localized("Goal for \(year)", "Meta de \(year)")
    }

    func readingGoalEditorHint(_ year: Int) -> String {
        localized(
            "How many books would you like to finish in \(year)? Between 1 and 500.",
            "Quantos livros você quer ler em \(year)? Entre 1 e 500."
        )
    }

    func readingGoalReadOnly(_ year: Int) -> String {
        localized(
            "\(year) is over, so its goal can't be changed.",
            "\(year) já passou, então a meta não pode mais ser alterada."
        )
    }

    func readingGoalReachedBody(books: Int, year: Int) -> String {
        localized(
            "You finished \(books) \(books == 1 ? "book" : "books") in \(year).",
            "Você leu \(books) \(books == 1 ? "livro" : "livros") em \(year)."
        )
    }

    func readingGoalBooksCount(_ finished: Int, of target: Int) -> String {
        localized(
            "\(finished) of \(target) \(target == 1 ? "book" : "books")",
            "\(finished) de \(target) \(target == 1 ? "livro" : "livros")"
        )
    }

    /// A plain fact about the even pace. There is no behind state: below the pace the
    /// sentence states what the pace expects and nothing else.
    func readingGoalPace(difference: Int, expected: Double) -> String {
        if difference > 0 {
            return localized("\(difference) ahead of pace", "\(difference) à frente do ritmo")
        }
        if difference == 0 {
            return localized("On pace", "No ritmo")
        }
        let value = readingGoalNumber(expected)
        return localized("Pace so far: \(value) books", "Ritmo até agora: \(value) livros")
    }

    func readingGoalSummary(finished: Int, target: Int, pace: ReadingGoalPace?, reached: Bool) -> String {
        let count = readingGoalBooksCount(finished, of: target)
        guard !reached, let pace else { return count }
        return "\(count), \(readingGoalPace(difference: pace.difference, expected: pace.expectedBooks))"
    }

    func readingGoalNumber(_ value: Double) -> String {
        let formatter = NumberFormatter()
        formatter.locale = Locale(identifier: language == .englishUS ? "en_US" : "pt_BR")
        formatter.maximumFractionDigits = 1
        formatter.minimumFractionDigits = 0
        return formatter.string(from: NSNumber(value: value)) ?? String(value)
    }

    func readingGoalReadIn(_ year: Int) -> String {
        localized("Goal books read in \(year)", "Livros da meta lidos em \(year)")
    }

    func readingGoalPlannedFor(_ year: Int) -> String {
        localized("Planned for \(year)", "Planejados para \(year)")
    }

    func readingGoalNoFinished(_ year: Int) -> String {
        localized(
            "No goal books finished in \(year) yet.",
            "Nenhum livro da meta concluído em \(year) ainda."
        )
    }

    func readingGoalNoPlanned(_ year: Int) -> String {
        localized(
            "No books planned for \(year). Pick a year on a Want to read book to plan it here.",
            "Nenhum livro planejado para \(year). Escolha um ano em um livro de Quero ler para planejá-lo aqui."
        )
    }

    func readingGoalPlannedAndFinished(_ count: Int, year: Int) -> String {
        localized(
            "\(count) of the books you planned for \(year) \(count == 1 ? "is" : "are") finished.",
            "\(count) \(count == 1 ? "dos livros planejados" : "dos livros planejados") para \(year) \(count == 1 ? "foi concluído" : "foram concluídos")."
        )
    }

    func readingGoalYearAccessibility(_ year: Int, isCurrent: Bool) -> String {
        isCurrent
            ? localized("\(year), this year", "\(year), este ano")
            : "\(year)"
    }

    // MARK: Planned year

    var plannedYearAction: String { localized("Read in…", "Ler em…") }
    var plannedYearPickerTitle: String { localized("Planned year", "Ano planejado") }
    var plannedYearClearAction: String { localized("Clear planned year", "Remover ano planejado") }
    var plannedYearFailed: String {
        localized("We couldn't save the planned year. Try again.", "Não foi possível salvar o ano planejado. Tente de novo.")
    }
    var plannedYearFilterLabel: String { localized("Planned year", "Ano planejado") }
    var plannedYearFilterAll: String { localized("Any year", "Qualquer ano") }
    var plannedYearFilterNone: String { localized("No planned year", "Sem ano planejado") }

    func plannedYearBadge(_ year: Int) -> String {
        localized("Planned for \(year)", "Planejado para \(year)")
    }

    func plannedYearOption(_ year: Int) -> String { "\(year)" }

    // MARK: API errors

    var apiErrorReadingGoalYearReadOnly: String {
        localized("That year is over, so its goal can't be changed.", "Esse ano já passou, então a meta não pode ser alterada.")
    }
    var apiErrorPlannedYearOutOfRange: String {
        localized("Choose this year or one of the next ten.", "Escolha este ano ou um dos dez próximos.")
    }
    var apiErrorUserBookNotWantToRead: String {
        localized("Only books in Want to read can have a planned year.", "Só livros em Quero ler podem ter um ano planejado.")
    }
}
