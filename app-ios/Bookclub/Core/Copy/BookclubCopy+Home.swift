import Foundation
import SwiftUI

extension BookclubCopy {
    // MARK: Home

    /// The greeting sits on its own line above the name, so it carries no punctuation
    /// and no name — the name is the headline underneath it.
    func homeGreeting(at hour: Int) -> String {
        switch hour {
        case 5..<12:
            return localized("Good morning", "Bom dia")
        case 12..<18:
            return localized("Good afternoon", "Boa tarde")
        default:
            return localized("Good evening", "Boa noite")
        }
    }

    func homeGreetingResume(_ title: String) -> String {
        localized("Back to \(title)?", "Voltar para \(title)?")
    }

    var homeReadingSection: String { localized("Reading now", "Lendo agora") }
    var homeClubSection: String { localized("Your club", "Seu clube") }
    var homeStatsSection: String { localized("Your reading", "Sua leitura") }
    var homeStatsReading: String { localized("On the go", "Em andamento") }
    var homeStatsWantToRead: String { localized("Want to read", "Quero ler") }
    var homeStatsFinished: String { localized("Finished", "Concluídos") }
    var homeStatsPages: String { localized("Pages read", "Páginas lidas") }
    func homeStatsOpensLibrary(_ label: String) -> String {
        localized("Opens your library filtered to \(label)", "Abre sua biblioteca filtrada por \(label)")
    }

    /// One word, because a toast is read on the way past it.
    var savedToast: String { localized("Saved", "Salvo") }

    func homePageOf(_ page: Int, _ total: Int) -> String {
        localized("Page \(page) of \(total)", "Página \(page) de \(total)")
    }

    /// The compact page marker sits beside a Home section title. Its visual form is
    /// language-neutral, while the spoken value below carries the localized relation.
    func homeCarouselPage(_ page: Int, _ total: Int) -> String {
        localized("\(page)/\(total)", "\(page)/\(total)")
    }

    func homeCarouselPageAccessibility(_ page: Int, _ total: Int) -> String {
        localized("Item \(page) of \(total)", "Item \(page) de \(total)")
    }

    var homeNoReadingTitle: String {
        localized("Nothing on the go", "Nada em andamento")
    }
    var homeNoReadingBody: String {
        localized(
            "Add the book you're reading and Bookclub keeps the page you stopped on.",
            "Adicione o livro que você está lendo e o Bookclub guarda a página em que você parou."
        )
    }
    var addFirstBook: String { localized("Add a book", "Adicionar livro") }
}
