import Foundation
import SwiftUI

extension BookclubCopy {
    // MARK: ClubReading withdrawal

    var clubRemoveReadingAction: String {
        localized("Remove reading from club", "Retirar leitura do clube")
    }
    func clubRemoveReadingAccessibility(_ bookTitle: String) -> String {
        localized(
            "Remove \(bookTitle) reading from the club",
            "Retirar a leitura de \(bookTitle) do clube"
        )
    }
    var clubRemoveReadingHint: String {
        localized(
            "Opens a confirmation. Your personal reading stays unchanged.",
            "Abre uma confirmação. Sua leitura pessoal permanece igual."
        )
    }
    func clubRemoveReadingTitle(_ bookTitle: String, _ clubName: String) -> String {
        localized(
            "Remove the reading of “\(bookTitle)” from “\(clubName)”?",
            "Retirar a leitura de “\(bookTitle)” do clube “\(clubName)”?"
        )
    }
    func clubRemoveReadingBody(_ bookTitle: String, _ clubName: String) -> String {
        localized(
            "This stops \(bookTitle) from participating in \(clubName). Its Club progress is frozen and marked withdrawn. Your personal book, ReadingRecord, page, notes, rating, and personal status stay unchanged. This does not mark the personal book as abandoned.",
            "Isso tira \(bookTitle) da participação em \(clubName). O progresso do clube fica congelado e marcado como retirado. Seu livro pessoal, ReadingRecord, página, notas, avaliação e status pessoal permanecem iguais. Isso não marca o livro pessoal como abandonado."
        )
    }
    func clubRemoveReadingFacts(_ bookTitle: String, _ clubName: String) -> [String] {
        [
            localized(
                "Only the Club participation for \(bookTitle) in \(clubName) changes.",
                "Somente a participação de \(bookTitle) em \(clubName) muda."
            ),
            localized(
                "Your personal library and ReadingRecord remain available.",
                "Sua biblioteca pessoal e o ReadingRecord continuam disponíveis."
            )
        ]
    }
    var clubRemoveReadingConfirm: String {
        localized("Remove reading", "Retirar leitura")
    }
    var clubRemoveReadingInProgress: String {
        localized("Removing reading", "Retirando leitura")
    }
    var clubRemoveReadingRefreshing: String {
        localized("Refreshing club", "Atualizando clube")
    }
    var clubRemoveReadingRetry: String {
        localized("Try again", "Tentar de novo")
    }
    var clubRemoveReadingRefresh: String {
        localized("Refresh club", "Atualizar clube")
    }
    var clubRemoveReadingConnectivityFailed: String {
        localized(
            "We couldn't reach the club. Try again with the same reading.",
            "Não foi possível acessar o clube. Tente de novo com a mesma leitura."
        )
    }
    var clubRemoveReadingRefreshFailed: String {
        localized(
            "The reading was updated, but the club could not refresh. Try again.",
            "A leitura foi atualizada, mas o clube não pôde ser atualizado. Tente de novo."
        )
    }
    var clubRemoveReadingNotActive: String {
        localized(
            "This ClubReading is already resolved. The club was refreshed.",
            "Esta ClubReading já foi encerrada. O clube foi atualizado."
        )
    }
    var clubRemoveReadingNotFound: String {
        localized(
            "This ClubReading no longer exists. The club was refreshed.",
            "Esta ClubReading não existe mais. O clube foi atualizado."
        )
    }
    var clubRemoveReadingClubClosed: String {
        localized(
            "This club is closed. Its readings were updated.",
            "Este clube está fechado. As leituras foram atualizadas."
        )
    }
    var clubRemoveReadingMembershipInactive: String {
        localized(
            "Your club access changed. The reading action was removed.",
            "Seu acesso ao clube mudou. A ação da leitura foi removida."
        )
    }
    var clubRemoveReadingForbidden: String {
        localized(
            "You can no longer change this ClubReading. The club was refreshed.",
            "Você não pode mais alterar esta ClubReading. O clube foi atualizado."
        )
    }
    var clubRemoveReadingIdempotencyFailed: String {
        localized(
            "This reading could not be safely removed. Cancel and start again.",
            "Não foi possível retirar esta leitura com segurança. Cancele e comece de novo."
        )
    }
    var clubRemoveReadingUnknown: String {
        localized(
            "The reading could not be removed. The club was refreshed; try again later.",
            "Não foi possível retirar a leitura. O clube foi atualizado; tente mais tarde."
        )
    }
    var clubRemoveReadingSuccess: String {
        localized("Reading removed from club", "Leitura retirada do clube")
    }
    var clubRemoveReadingConverged: String {
        localized("Club reading updated", "Leitura do clube atualizada")
    }
    func clubPages(_ pages: Int) -> String {
        localized("\(pages) pages", "\(pages) páginas")
    }
    func clubMemberRole(_ role: String) -> String {
        switch role {
        case "owner": return localized("Owner", "Dono")
        case "admin": return localized("Admin", "Admin")
        default: return localized("Member", "Integrante")
        }
    }
}
