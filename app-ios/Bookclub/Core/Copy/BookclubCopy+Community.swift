import Foundation
import SwiftUI

extension BookclubCopy {
    // MARK: Community rating and notes

    /// The name of the rating, always spelled out: a bare star would read as the Google
    /// rating beside it.
    var communityRatingLabel: String { localized("Bookclub", "Bookclub") }
    var communityRatingMark: String { localized("BC", "BC") }

    func communityRatingAverage(_ average: Double) -> String {
        average.formatted(.number.precision(.fractionLength(0...1)).locale(language.locale))
    }
    func communityRatingVoters(_ count: Int) -> String {
        count == 1
            ? localized("1 voter", "1 voto")
            : localized("\(count) voters", "\(count) votos")
    }
    func communityRatingAccessibility(average: Double, count: Int) -> String {
        let value = communityRatingAverage(average)
        return localized(
            "Bookclub rating \(value) out of 5 from \(communityRatingVoters(count))",
            "Avaliação do Bookclub \(value) de 5 com \(communityRatingVoters(count))"
        )
    }
    var communityNotesTitle: String { localized("Notes from readers", "Anotações de leitores") }
    var communityNotesIntro: String {
        localized(
            "Shared anonymously by Bookclub readers.",
            "Compartilhadas de forma anônima por leitores do Bookclub."
        )
    }
    var communityNotesLoading: String { localized("Loading notes from readers", "Carregando anotações de leitores") }
    var communityNotesEmpty: String {
        localized("No readers have shared a note on this book yet.", "Nenhum leitor compartilhou uma anotação neste livro ainda.")
    }
    var communityNotesError: String {
        localized("We couldn't load notes from readers.", "Não foi possível carregar as anotações de leitores.")
    }
    var communityNotesNotFound: String {
        localized("This book isn't available anymore.", "Este livro não está mais disponível.")
    }
    var communityNotesRetry: String { localized("Try again", "Tentar de novo") }
    var communityNotesSeeMore: String { localized("See more notes", "Ver mais anotações") }
    var communityNotesPreviousPage: String { localized("Previous", "Anterior") }
    var communityNotesNextPage: String { localized("Next", "Próxima") }
    var communityNotesRestricted: String {
        localized("This note isn't available.", "Esta anotação não está disponível.")
    }
    var communityNotesReportHint: String {
        localized("Report this note from a reader", "Denunciar esta anotação de um leitor")
    }
    var shareWithCommunityLabel: String { localized("Show on the book page", "Mostrar na página do livro") }
    var shareWithCommunityHelp: String {
        localized(
            "Readers see it anonymously, never your name.",
            "Leitores veem de forma anônima, nunca seu nome."
        )
    }
    var shareWithCommunityFailed: String {
        localized("We couldn't change sharing for this note.", "Não foi possível alterar o compartilhamento desta anotação.")
    }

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
    var searchEditionUnavailable: String {
        localized(
            "That edition is no longer available. Try another edition.",
            "Essa edição não está mais disponível. Tente outra edição."
        )
    }
    var searchMetadataInvalid: String {
        localized(
            "That book's catalogue details are incomplete. Try another edition.",
            "Os dados desse livro estão incompletos. Tente outra edição."
        )
    }
    var searchAddFailed: String {
        localized(
            "We couldn't add that book. Try again.",
            "Não foi possível adicionar esse livro. Tente de novo."
        )
    }
}
