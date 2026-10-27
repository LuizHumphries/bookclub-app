import Foundation
import SwiftUI

extension BookclubCopy {
    // MARK: Badges

    var badgesTitle: String { localized("Badges", "Medalhas") }
    var badgesSubtitle: String {
        localized(
            "A record of the reading milestones you earn from here on.",
            "Um registro dos marcos de leitura que você conquistar daqui para frente."
        )
    }
    var badgesLoading: String { localized("Loading your badges", "Carregando suas medalhas") }
    var badgesFailedTitle: String { localized("Badges are unavailable", "As medalhas estão indisponíveis") }
    var badgesFailedBody: String {
        localized(
            "We couldn't load your badge collection. Check your connection and try again.",
            "Não foi possível carregar suas medalhas. Confira sua conexão e tente de novo."
        )
    }
    var badgesEmptyTitle: String { localized("No badges yet", "Nenhuma medalha ainda") }
    var badgesEmptyBody: String {
        localized(
            "Your first badge is one book away. Keep reading.",
            "Falta um livro para sua primeira medalha. Siga lendo."
        )
    }
    var badgeRow: String { localized("Badges", "Medalhas") }
    var badgeRowNote: String { localized("See your reading milestones", "Veja seus marcos de leitura") }
    var badgeViewAll: String { localized("View all", "Ver tudo") }
    var badgeFeaturedInvitation: String {
        localized("Tap to revisit this milestone.", "Toque para rever este marco.")
    }
    var badgeExploreInvitation: String {
        localized("Explore all badges and find your next milestone.", "Explore todas as medalhas e encontre seu próximo marco.")
    }
    var badgeEarned: String { localized("Earned", "Conquistada") }
    var badgeInProgress: String { localized("In progress", "Em andamento") }
    var badgeLocked: String { localized("Not earned yet", "A conquistar") }
    var badgeDetailHint: String { localized("Double tap Close to dismiss this detail.", "Toque duas vezes em Fechar para fechar os detalhes.") }
    var badgeClose: String { localized("Close", "Fechar") }
    var badgeSpin: String { localized("Spin medal", "Girar medalha") }
    var badgeUnknownCriterion: String { localized("No details about this badge yet.", "Ainda não há detalhes sobre esta medalha.") }
    var badgeAwardTitle: String { localized("Badge earned", "Medalha conquistada") }
    var badgeAwardBody: String { localized("You reached a new reading milestone.", "Você alcançou um novo marco de leitura.") }
    var badgeAwardViewAll: String { localized("View all badges", "Ver todas as medalhas") }
    var badgeAwardDone: String { localized("Done", "Concluído") }
    var badgeAwardPrevious: String { localized("Previous badge", "Medalha anterior") }
    var badgeAwardNext: String { localized("Next badge", "Próxima medalha") }

    func badgeAwardPage(_ page: Int, _ total: Int) -> String {
        localized("Badge \(page) of \(total)", "Medalha \(page) de \(total)")
    }

    func badgeCollectionHeader(_ earned: Int, _ total: Int) -> String {
        guard earned > 0 else {
            return localized(
                "\(total) badges to discover",
                "\(total) medalhas para descobrir"
            )
        }
        let remaining = max(total - earned, 0)
        if remaining == 0 {
            return localized("All \(total) badges earned", "Todas as \(total) medalhas conquistadas")
        }
        return localized(
            "\(earned) earned · \(remaining) to discover",
            "\(earned) conquistadas · \(remaining) para descobrir"
        )
    }

    func badgeEarnedSummary(_ earned: Int, _ total: Int) -> String {
        localized("\(earned) of \(total) earned", "\(earned) de \(total) conquistadas")
    }

    func badgeFamilyTitle(_ family: BadgeFamily) -> String {
        switch family {
        case .firstEvents: localized("First milestones", "Primeiras conquistas")
        case .specials: badgeSpecialsTitle
        case .libraryMilestones: localized("Library milestones", "Marcos da biblioteca")
        case .readingMilestones: localized("Reading milestones", "Marcos de leitura")
        case .duration: localized("Reading duration", "Duração da leitura")
        case .streakMilestones: localized("Reading streaks", "Sequências de leitura")
        case let .unknown(value):
            switch value.trimmingCharacters(in: .whitespacesAndNewlines).lowercased() {
            case "special", "specials": badgeSpecialsTitle
            default: value
            }
        }
    }

    var badgeSpecialsTitle: String { localized("Specials", "Especiais") }

    func badgeFamilyProgress(_ family: BadgeFamily, _ current: Int?, _ next: Int?, total: Int) -> String {
        guard let current else { return localized("No progress data", "Sem dados de progresso") }
        // The first-events family reports how many of its independent events have
        // been earned. It is not a threshold progression, so "complete" would
        // incorrectly imply that the family has no remaining events.
        if family == .firstEvents {
            return badgeEarnedSummary(current, total)
        }
        if let next { return localized("\(current) · next milestone: \(next)", "\(current) · próximo marco: \(next)") }
        return localized("\(current) · all milestones reached", "\(current) · todos os marcos alcançados")
    }

    func badgeProgress(_ current: Int, _ threshold: Int) -> String {
        localized("Progress: \(current) of \(threshold)", "Progresso: \(current) de \(threshold)")
    }

    func badgeEarnedDate(_ date: Date) -> String {
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: language == .englishUS ? "en_US" : "pt_BR")
        formatter.dateStyle = .medium
        return localized("Earned \(formatter.string(from: date))", "Conquistada em \(formatter.string(from: date))")
    }

    func badgeTitle(id: String, fallback: String) -> String {
        switch id {
        case "first_book_added": localized("First book in your library", "Primeiro livro na biblioteca")
        case "first_club_created": localized("First club created", "Primeiro clube criado")
        case "first_club_joined": localized("First club invitation accepted", "Primeiro convite aceito")
        case "first_book_completed": localized("First book read", "Primeiro livro lido")
        case "first_club_book_completed": localized("First book read with a club", "Primeira leitura no clube")
        case "first_reaction": localized("First reaction", "Primeira reação")
        case "first_annotation": localized("First annotation", "Primeira anotação")
        case "library_books_2": localized("2 books in your library", "2 livros na biblioteca")
        case "library_books_5": localized("5 books in your library", "5 livros na biblioteca")
        case "library_books_10": localized("10 books in your library", "10 livros na biblioteca")
        case "library_books_15": localized("15 books in your library", "15 livros na biblioteca")
        case "library_books_25": localized("25 books in your library", "25 livros na biblioteca")
        case "library_books_50": localized("50 books in your library", "50 livros na biblioteca")
        case "library_books_100": localized("100 books in your library", "100 livros na biblioteca")
        case "library_books_150": localized("150 books in your library", "150 livros na biblioteca")
        case "library_books_200": localized("200 books in your library", "200 livros na biblioteca")
        case "library_books_250": localized("250 books in your library", "250 livros na biblioteca")
        case "library_books_500": localized("500 books in your library", "500 livros na biblioteca")
        case "library_books_1000": localized("1,000 books in your library", "1.000 livros na biblioteca")
        case "reading_books_2": localized("2 books read", "2 livros lidos")
        case "reading_books_5": localized("5 books read", "5 livros lidos")
        case "reading_books_10": localized("10 books read", "10 livros lidos")
        case "reading_books_15": localized("15 books read", "15 livros lidos")
        case "reading_books_25": localized("25 books read", "25 livros lidos")
        case "reading_books_50": localized("50 books read", "50 livros lidos")
        case "reading_books_100": localized("100 books read", "100 livros lidos")
        case "reading_books_150": localized("150 books read", "150 livros lidos")
        case "reading_books_200": localized("200 books read", "200 livros lidos")
        case "reading_books_250": localized("250 books read", "250 livros lidos")
        case "reading_books_500": localized("500 books read", "500 livros lidos")
        case "reading_books_1000": localized("1,000 books read", "1.000 livros lidos")
        case "duration_under_1_day": localized("Fast reader I", "Leitor rápido I")
        case "duration_under_2_days": localized("Fast reader II", "Leitor rápido II")
        case "duration_under_7_days": localized("Fast reader III", "Leitor rápido III")
        case "duration_under_30_days": localized("Fast reader IV", "Leitor rápido IV")
        case "duration_over_100_through_200_days": localized("Persistent reader I", "Leitor persistente I")
        case "duration_over_200_through_365_days": localized("Persistent reader II", "Leitor persistente II")
        case "duration_over_365_days": localized("Persistent reader III", "Leitor persistente III")
        case "streak_days_3": localized("3 days in a row", "3 dias em sequência")
        case "streak_days_5": localized("5 days in a row", "5 dias em sequência")
        case "streak_days_7": localized("7 days in a row", "7 dias em sequência")
        case "streak_days_14": localized("14 days in a row", "14 dias em sequência")
        case "streak_days_21": localized("21 days in a row", "21 dias em sequência")
        case "streak_days_30": localized("30 days in a row", "30 dias em sequência")
        case "streak_days_50": localized("50 days in a row", "50 dias em sequência")
        case "streak_days_100": localized("100 days in a row", "100 dias em sequência")
        case "streak_days_200": localized("200 days in a row", "200 dias em sequência")
        case "streak_days_365": localized("365 days in a row", "365 dias em sequência")
        case "alpha_tester": localized("Alpha tester", "Testador alfa")
        case "first_reading_goal": localized("First reading goal", "Primeira meta de leitura")
        default: fallback
        }
    }

    func badgeDescription(id: String, fallback: String) -> String {
        switch id {
        case "first_book_added": localized("Add your first book to your library.", "Adicione seu primeiro livro à biblioteca.")
        case "first_club_created": localized("Create your first club.", "Crie seu primeiro clube.")
        case "first_club_joined": localized("Accept your first club invitation.", "Aceite seu primeiro convite para um clube.")
        case "first_book_completed": localized("Finish reading your first book.", "Conclua a leitura do seu primeiro livro.")
        case "first_club_book_completed": localized("Finish a book with your club while tracking your progress.", "Conclua um livro com o clube, registrando seu progresso durante a leitura.")
        case "first_reaction": localized("Share your first reaction on a book page.", "Compartilhe sua primeira reação em uma página do livro.")
        case "first_annotation": localized("Write your first annotation on a book page.", "Escreva sua primeira anotação em uma página do livro.")
        case "library_books_2": localized("Add 2 books to your library. Each edition counts once.", "Adicione 2 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_5": localized("Add 5 books to your library. Each edition counts once.", "Adicione 5 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_10": localized("Add 10 books to your library. Each edition counts once.", "Adicione 10 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_15": localized("Add 15 books to your library. Each edition counts once.", "Adicione 15 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_25": localized("Add 25 books to your library. Each edition counts once.", "Adicione 25 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_50": localized("Add 50 books to your library. Each edition counts once.", "Adicione 50 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_100": localized("Add 100 books to your library. Each edition counts once.", "Adicione 100 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_150": localized("Add 150 books to your library. Each edition counts once.", "Adicione 150 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_200": localized("Add 200 books to your library. Each edition counts once.", "Adicione 200 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_250": localized("Add 250 books to your library. Each edition counts once.", "Adicione 250 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_500": localized("Add 500 books to your library. Each edition counts once.", "Adicione 500 livros à sua biblioteca. Cada edição conta uma vez.")
        case "library_books_1000": localized("Add 1,000 books to your library. Each edition counts once.", "Adicione 1.000 livros à sua biblioteca. Cada edição conta uma vez.")
        case "reading_books_2": localized("Finish reading 2 books. Each edition counts once.", "Conclua a leitura de 2 livros. Cada edição conta uma vez.")
        case "reading_books_5": localized("Finish reading 5 books. Each edition counts once.", "Conclua a leitura de 5 livros. Cada edição conta uma vez.")
        case "reading_books_10": localized("Finish reading 10 books. Each edition counts once.", "Conclua a leitura de 10 livros. Cada edição conta uma vez.")
        case "reading_books_15": localized("Finish reading 15 books. Each edition counts once.", "Conclua a leitura de 15 livros. Cada edição conta uma vez.")
        case "reading_books_25": localized("Finish reading 25 books. Each edition counts once.", "Conclua a leitura de 25 livros. Cada edição conta uma vez.")
        case "reading_books_50": localized("Finish reading 50 books. Each edition counts once.", "Conclua a leitura de 50 livros. Cada edição conta uma vez.")
        case "reading_books_100": localized("Finish reading 100 books. Each edition counts once.", "Conclua a leitura de 100 livros. Cada edição conta uma vez.")
        case "reading_books_150": localized("Finish reading 150 books. Each edition counts once.", "Conclua a leitura de 150 livros. Cada edição conta uma vez.")
        case "reading_books_200": localized("Finish reading 200 books. Each edition counts once.", "Conclua a leitura de 200 livros. Cada edição conta uma vez.")
        case "reading_books_250": localized("Finish reading 250 books. Each edition counts once.", "Conclua a leitura de 250 livros. Cada edição conta uma vez.")
        case "reading_books_500": localized("Finish reading 500 books. Each edition counts once.", "Conclua a leitura de 500 livros. Cada edição conta uma vez.")
        case "reading_books_1000": localized("Finish reading 1,000 books. Each edition counts once.", "Conclua a leitura de 1.000 livros. Cada edição conta uma vez.")
        case "duration_under_1_day": localized("Track a book from start to finish. Pauses count toward the total time.", "Acompanhe a leitura de um livro do início ao fim. As pausas também contam no tempo total.")
        case "duration_under_2_days": localized("Track a book from start to finish. Pauses count toward the total time.", "Acompanhe a leitura de um livro do início ao fim. As pausas também contam no tempo total.")
        case "duration_under_7_days": localized("Track a book from start to finish. Pauses count toward the total time.", "Acompanhe a leitura de um livro do início ao fim. As pausas também contam no tempo total.")
        case "duration_under_30_days": localized("Track a book from start to finish. Pauses count toward the total time.", "Acompanhe a leitura de um livro do início ao fim. As pausas também contam no tempo total.")
        case "duration_over_100_through_200_days": localized("Track a book from start to finish. Pauses count toward the total time.", "Acompanhe a leitura de um livro do início ao fim. As pausas também contam no tempo total.")
        case "duration_over_200_through_365_days": localized("Track a book from start to finish. Pauses count toward the total time.", "Acompanhe a leitura de um livro do início ao fim. As pausas também contam no tempo total.")
        case "duration_over_365_days": localized("Track a book from start to finish. Pauses count toward the total time.", "Acompanhe a leitura de um livro do início ao fim. As pausas também contam no tempo total.")
        case "streak_days_3": localized("Read on 3 days in a row.", "Leia em 3 dias seguidos.")
        case "streak_days_5": localized("Read on 5 days in a row.", "Leia em 5 dias seguidos.")
        case "streak_days_7": localized("Read on 7 days in a row.", "Leia em 7 dias seguidos.")
        case "streak_days_14": localized("Read on 14 days in a row.", "Leia em 14 dias seguidos.")
        case "streak_days_21": localized("Read on 21 days in a row.", "Leia em 21 dias seguidos.")
        case "streak_days_30": localized("Read on 30 days in a row.", "Leia em 30 dias seguidos.")
        case "streak_days_50": localized("Read on 50 days in a row.", "Leia em 50 dias seguidos.")
        case "streak_days_100": localized("Read on 100 days in a row.", "Leia em 100 dias seguidos.")
        case "streak_days_200": localized("Read on 200 days in a row.", "Leia em 200 dias seguidos.")
        case "streak_days_365": localized("Read on 365 days in a row.", "Leia em 365 dias seguidos.")
        case "alpha_tester": localized("Help test Bookclub before launch.", "Ajude a testar o Bookclub antes do lançamento.")
        case "first_reading_goal": localized("Create your first yearly reading goal.", "Crie sua primeira meta anual de leitura.")
        default: fallback
        }
    }

    func badgeCriterion(id: String, threshold: Int?) -> String? {
        switch id {
        case "duration_under_1_day": localized("Criterion: Read a book in under 1 day.", "Critério: Ler um livro em menos de 1 dia.")
        case "duration_under_2_days": localized("Criterion: Read a book in 1 to 2 days.", "Critério: Ler um livro entre 1 e 2 dias.")
        case "duration_under_7_days": localized("Criterion: Read a book in 2 to 7 days.", "Critério: Ler um livro entre 2 e 7 dias.")
        case "duration_under_30_days": localized("Criterion: Read a book in 7 to 30 days.", "Critério: Ler um livro entre 7 e 30 dias.")
        case "duration_over_100_through_200_days": localized("Criterion: Read a book in 100 to 200 days.", "Critério: Ler um livro entre 100 e 200 dias.")
        case "duration_over_200_through_365_days": localized("Criterion: Read a book in 200 to 365 days.", "Critério: Ler um livro entre 200 e 365 dias.")
        case "duration_over_365_days": localized("Criterion: Read a book in over 365 days.", "Critério: Ler um livro em mais de 365 dias.")
        default: nil
        }
    }

    func badgeState(_ state: BadgeDisplayState) -> String {
        switch state {
        case .earned: badgeEarned
        case .inProgress: badgeInProgress
        case .locked: badgeLocked
        }
    }

    func badgeAccessibilityLabel(
        id: String,
        fallbackTitle: String,
        description: String,
        earned: Bool,
        threshold: Int? = nil,
        earnedAt: String?,
        displayState: BadgeDisplayState? = nil
    ) -> String {
        let title = badgeTitle(id: id, fallback: fallbackTitle)
        let state = badgeState(displayState ?? (earned ? .earned : .locked))
        var details = [title, state, badgeDescription(id: id, fallback: description)]
        if let criterion = badgeCriterion(id: id, threshold: threshold) {
            details.append(criterion)
        }
        if let earnedAt, let date = APITimestamp.parse(earnedAt) {
            details.append(badgeEarnedDate(date))
        }
        return details.joined(separator: ". ")
    }

    func clubMemberCount(_ count: Int) -> String {
        if count == 1 {
            return localized("1 member", "1 integrante")
        }
        return localized("\(count) members", "\(count) integrantes")
    }
    func clubBookCount(_ count: Int) -> String {
        if count == 1 {
            return localized("1 book", "1 livro")
        }
        return localized("\(count) books", "\(count) livros")
    }
    func clubSummary(_ memberCount: Int, _ bookCount: Int) -> String {
        localized(
            "\(clubMemberCount(memberCount)) · \(clubBookCount(bookCount))",
            "\(clubMemberCount(memberCount)) · \(clubBookCount(bookCount))"
        )
    }
    func clubActiveReaderCount(_ count: Int) -> String {
        if count == 1 {
            return localized("1 reader now", "1 pessoa lendo")
        }
        return localized("\(count) readers now", "\(count) pessoas lendo")
    }
    var clubYouAreReading: String { localized("You are reading", "Você está lendo") }
    var clubOnPace: String { localized("You're on pace", "Você está no ritmo") }
    func clubBehind(_ pages: Int) -> String {
        if pages == 1 {
            return localized("1 page behind", "1 página atrás")
        }
        return localized("\(pages) pages behind", "\(pages) páginas atrás")
    }
    func clubTargetPage(_ page: Int) -> String {
        localized("This week: page \(page)", "Nesta semana: página \(page)")
    }
    var clubNoBookYet: String {
        localized("Open the club to see its books", "Abra o clube para ver os livros")
    }
    var clubNoBooksYet: String {
        localized("Open the club to plan your next read", "Abra o clube para combinar a próxima leitura")
    }
    var homeClubClosed: String {
        localized("This club is closed.", "Este clube está fechado.")
    }
}
