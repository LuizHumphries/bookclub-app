import Foundation
import SwiftUI

extension BookclubCopy {
    // MARK: Search

    var searchTitle: String { localized("Search", "Buscar") }
    var searchDetailsTitle: String { localized("Book details", "Detalhes do livro") }
    var searchDetailsAction: String { localized("More details", "Mais detalhes") }
    func searchAuthorAction(_ author: String) -> String {
        localized("Search books by \(author)", "Buscar livros de \(author)")
    }
    func searchAuthorBooksTitle(_ author: String) -> String {
        localized("Books by \(author)", "Livros de \(author)")
    }
    var searchPlaceholder: String {
        localized("Title or author", "Título ou autor")
    }
    var searchLoading: String { localized("Searching books", "Buscando livros") }
    var searchIdleTitle: String { localized("Find a book", "Encontre um livro") }
    var searchIdleBody: String {
        localized(
            "Search by title or author to add it to your library.",
            "Busque por título ou autor para adicionar à sua biblioteca."
        )
    }
    func searchNoResults(_ term: String) -> String {
        localized("Nothing for “\(term)”.", "Nada para “\(term)”.")
    }
    var searchClear: String { localized("Clear search", "Limpar busca") }
    var searchAddAction: String { localized("Add", "Adicionar") }
    var searchDetailAddAction: String { localized("Add book to your library", "Adicionar livro à sua biblioteca") }
    var searchAdding: String { localized("Adding", "Adicionando") }
    var searchAdded: String { localized("In your library", "Na sua biblioteca") }
    var bookSourceAttributionGoogleBooks: String { localized("Data: Google Books", "Dados: Google Books") }
    var bookSourceAttributionOpenLibrary: String { localized("Data: Open Library", "Dados: Open Library") }
    var searchLoadMore: String { localized("Show more", "Mostrar mais") }

    var searchPublisherLabel: String { localized("Publisher", "Editora") }
    var searchPublishedLabel: String { localized("Published", "Publicado") }
    var searchPagesLabel: String { localized("Pages", "Páginas") }
    var searchDescriptionTitle: String { localized("About this book", "Sobre este livro") }
    var searchIsbnLabel: String { localized("ISBN", "ISBN") }
    var searchLanguageLabel: String { localized("Language", "Idioma") }
    var searchCategoryLabel: String { localized("Category", "Categoria") }
    func searchRatingCount(_ count: Int) -> String {
        count == 1
            ? localized("1 rating", "1 avaliação")
            : localized("\(count) ratings", "\(count) avaliações")
    }
}
