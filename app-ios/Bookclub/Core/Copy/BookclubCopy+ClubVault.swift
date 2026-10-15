import Foundation
import SwiftUI

extension BookclubCopy {
    /// The club's side of one book: member ratings/progress from `shared` plus every
    /// Club-authorized annotation from its paginated annotations projection. The reader's
    /// rating is still local because the shared metadata omits it.
    var clubVaultTitle: String { localized("Notes", "Anotações") }
    var clubVaultOpenHint: String {
        localized(
            "Opens what the club said about this book",
            "Abre o que o clube disse sobre este livro"
        )
    }
    var clubVaultLoading: String { localized("Loading notes", "Carregando anotações") }
    var clubVaultVerdictTitle: String { localized("What the club said", "O que o clube disse") }
    var clubVaultOutOfFive: String { localized("out of 5", "de 5") }
    var clubVaultUnrated: String { localized("No stars yet", "Sem estrelas ainda") }
    func clubVaultVerdicts(_ count: Int) -> String {
        count == 1
            ? localized("1 verdict", "1 veredito")
            : localized("\(count) verdicts", "\(count) vereditos")
    }
    var clubVaultYourNotes: String { localized("Your notes", "Suas notas") }
    var clubVaultAddNote: String { localized("Add note", "Adicionar nota") }
    var clubVaultAddReview: String { localized("Add review", "Adicionar resenha") }
    var clubVaultReviewUpdated: String { localized("Review updated", "Resenha atualizada") }
    var clubVaultReviewsEmptyTitle: String { localized("No reviews yet", "Ainda não há resenhas") }
    var clubVaultReviewsEmptyBody: String {
        localized(
            "Be the first to say how this book landed.",
            "Seja o primeiro a dizer como este livro te atingiu."
        )
    }
    var clubVaultPersonalRatingTitle: String { localized("Your rating", "Sua avaliação") }
    var clubVaultPersonalEditBody: String {
        localized(
            "Add this book to your library to rate it or add notes.",
            "Adicione este livro à biblioteca para avaliá-lo ou adicionar anotações."
        )
    }
    var clubVaultOpenLibrary: String { localized("Open in library", "Abrir na biblioteca") }
    var clubVaultAddToLibrary: String { localized("Add to library", "Adicionar à biblioteca") }
    var clubVaultAddingToLibrary: String { localized("Adding to library", "Adicionando à biblioteca") }
    var clubVaultNotesOnly: String { localized("Notes, no stars", "Anotações, sem estrelas") }
    var clubVaultStillReading: String { localized("Still reading", "Ainda lendo") }
    var clubVaultNotesRestrictedNotice: String {
        localized("Shared notes are unavailable.", "As anotações compartilhadas estão indisponíveis.")
    }
    var clubVaultEmptyTitle: String { localized("No shared notes yet", "Ainda não há anotações compartilhadas") }
    var clubVaultEmptyBody: String {
        localized(
            "Notes from this club appear here.",
            "As anotações deste clube aparecem aqui."
        )
    }
    /// The spread rail says how many readers landed on each rung. The bars carry that
    /// visually; this is the same fact for VoiceOver, which cannot read a bar's height.
    func clubVaultStarCount(_ star: Int, _ count: Int) -> String {
        count == 1
            ? localized("1 reader gave it \(star)", "1 leitor deu \(star)")
            : localized("\(count) readers gave it \(star)", "\(count) leitores deram \(star)")
    }
    func clubVaultRatingValue(_ name: String, _ rating: Double) -> String {
        localized(
            "\(name) gave it \(rating.formatted()) out of 5",
            "\(name) deu \(rating.formatted()) de 5"
        )
    }
    /// One dry line about where the club landed. The spread is what makes it worth
    /// saying: a club that agrees and a club that has split are two different pieces of
    /// news, and neither is arithmetic the reader should have to do themselves.
    func clubVaultMood(count: Int, average: Double, spread: Double) -> String {
        if count == 0 {
            return localized(
                "The notes are in. Nobody has committed to a number.",
                "As anotações chegaram. Ninguém se comprometeu com uma nota."
            )
        }
        if count == 1 {
            return localized(
                "One verdict. It counts double until somebody disagrees.",
                "Um veredito. Vale em dobro até alguém discordar."
            )
        }
        if spread == 0 {
            return localized(
                "Everyone landed on the same number. Suspicious.",
                "Todo mundo chegou no mesmo número. Suspeito."
            )
        }
        if spread >= 2.5 {
            return localized(
                "This one split the club down the middle.",
                "Este livro dividiu o clube ao meio."
            )
        }
        if average >= 4.5 {
            return localized(
                "The club would defend this one in public.",
                "O clube defenderia este livro em público."
            )
        }
        if average >= 3.5 {
            return localized("The club approves, with notes.", "O clube aprova, com ressalvas.")
        }
        if average >= 2.5 {
            return localized(
                "The club is being polite about this one.",
                "O clube está sendo educado com este livro."
            )
        }
        return localized(
            "The club would like a word with whoever picked this.",
            "O clube quer uma conversa com quem escolheu este livro."
        )
    }
    var noClubsTitle: String { localized("No clubs yet", "Nenhum clube ainda") }
    var noClubsBody: String {
        localized(
            "A club is a few people reading the same book at the same pace. Start one and invite whoever you want in it.",
            "Um clube é um grupo lendo o mesmo livro no mesmo ritmo. Crie o seu e convide quem você quiser."
        )
    }
    var clubOwnerBadge: String { localized("You started it", "Você criou") }
}
