import Foundation
import SwiftUI

extension BookclubCopy {
    var clubImageLabel: String { localized("Club image", "Imagem do clube") }
    var clubImageAdd: String { localized("Add image", "Adicionar imagem") }
    var clubImageChange: String { localized("Change image", "Trocar imagem") }
    var clubImageRemove: String { localized("Remove image", "Remover imagem") }
    var clubImageFailed: String {
        localized("That image could not be used. Try another one.", "Não foi possível usar essa imagem. Tente outra.")
    }
    var clubImageTooLarge: String {
        localized("That image is too large. Choose an image up to 3 MB.", "Essa imagem é grande demais. Escolha uma imagem de até 3 MB.")
    }
    var clubCompetitionTitle: String { localized("Reading leaderboard", "Ranking de leitura") }
    var clubMoreActions: String { localized("Club actions", "Ações do clube") }
    var clubTransferOwnershipAction: String {
        localized("Transfer ownership", "Transferir propriedade")
    }
    var clubTransferOwnershipTitle: String {
        localized("Transfer club ownership", "Transferir propriedade do clube")
    }
    var clubTransferOwnershipSubtitle: String {
        localized(
            "Choose a member. The server will check whether the transfer is allowed.",
            "Escolha um integrante. O servidor verificará se a transferência é permitida."
        )
    }
    var clubTransferCandidatesTitle: String {
        localized("Choose a new owner", "Escolha a nova pessoa proprietária")
    }
    var clubTransferNoCandidates: String {
        localized(
            "No member is currently available for ownership transfer.",
            "Nenhum integrante está disponível para transferir a propriedade agora."
        )
    }
    var clubTransferSelectHint: String {
        localized(
            "Select a member to check the current transfer policy.",
            "Selecione um integrante para consultar a política atual de transferência."
        )
    }
    var clubTransferPreviewing: String {
        localized("Checking transfer eligibility", "Verificando se a transferência é permitida")
    }
    var clubTransferEligible: String {
        localized(
            "This member can become the club owner.",
            "Este integrante pode se tornar a pessoa proprietária do clube."
        )
    }
    var clubTransferIneligible: String {
        localized(
            "This transfer is not available right now.",
            "Esta transferência não está disponível agora."
        )
    }
    var clubTransferConfirm: String { localized("Confirm transfer", "Confirmar transferência") }
    var clubTransferCancel: String { localized("Cancel", "Cancelar") }
    var clubTransferRetry: String { localized("Try again", "Tentar de novo") }
    var clubTransferRefresh: String { localized("Refresh club", "Atualizar clube") }
    var clubTransferRefreshing: String { localized("Refreshing club", "Atualizando clube") }
    var clubTransferCommitProgress: String {
        localized("Transferring ownership", "Transferindo a propriedade")
    }
    var clubTransferSuccess: String {
        localized("Club ownership transferred", "Propriedade do clube transferida")
    }
    var clubTransferUnknownReason: String {
        localized(
            "The server did not provide a reason. Refresh before trying again.",
            "O servidor não informou o motivo. Atualize antes de tentar de novo."
        )
    }
    var clubTransferMembershipNotFound: String {
        localized(
            "That membership is no longer available. Refresh the club.",
            "Essa associação não está mais disponível. Atualize o clube."
        )
    }
    var clubTransferMembershipNotActive: String {
        localized(
            "That member is no longer active. Refresh the club.",
            "Esse integrante não está mais ativo. Atualize o clube."
        )
    }
    var clubTransferMembershipRoleConflict: String {
        localized(
            "The member's role changed. Refresh and preview again.",
            "A função do integrante mudou. Atualize e consulte novamente."
        )
    }
    func clubTransferPolicy(current: Int, after: Int, max: Int) -> String {
        localized(
            "Owned clubs: \(current) now, \(after) after transfer, \(max) maximum.",
            "Clubes próprios: \(current) agora, \(after) após a transferência, \(max) no máximo."
        )
    }
    func clubTransferRole(_ role: String) -> String {
        switch role {
        case "owner": return localized("Owner", "Proprietário")
        case "admin": return localized("Admin", "Admin")
        case "member": return localized("Member", "Integrante")
        default: return localized("Role unavailable", "Função indisponível")
        }
    }
    func clubTransferState(_ state: String) -> String {
        switch state {
        case "active": return localized("Active", "Ativo")
        case "blocked": return localized("Blocked", "Bloqueado")
        default: return localized("State unavailable", "Estado indisponível")
        }
    }
    func clubTransferEligibility(_ eligible: Bool?) -> String {
        switch eligible {
        case true:
            return localized("Eligible for preview", "Elegível para consulta")
        case false:
            return localized("Not eligible", "Não elegível")
        case nil:
            return localized("Eligibility not checked", "Elegibilidade não consultada")
        }
    }
    func clubTransferRejection(_ reason: OwnershipTransferRejectionReason?) -> String {
        guard let reason else { return clubTransferUnknownReason }
        switch reason {
        case .membershipNotFound: return clubTransferMembershipNotFound
        case .membershipNotActive: return clubTransferMembershipNotActive
        case .membershipRoleConflict: return clubTransferMembershipRoleConflict
        case .userClubLimitReached:
            return localized(
                "This transfer would exceed the owner's club limit.",
                "Esta transferência ultrapassaria o limite de clubes próprios."
            )
        case .unknown: return clubTransferUnknownReason
        }
    }
    func clubTransferConfirmationTitle(clubName: String, candidateName: String) -> String {
        localized(
            "Make \(candidateName) the owner of \(clubName)?",
            "Tornar \(candidateName) proprietário de \(clubName)?"
        )
    }
    func clubTransferConfirmationConsequences(
        clubName: String,
        candidateName: String
    ) -> [String] {
        [
            localized(
                "\(candidateName) becomes the owner of \(clubName) immediately.",
                "\(candidateName) se torna proprietário de \(clubName) imediatamente."
            ),
            localized(
                "You become an admin of the club.",
                "Você se torna admin do clube."
            ),
            localized(
                "Only the new owner can use owner-only actions.",
                "Somente a nova pessoa proprietária pode usar ações exclusivas de proprietário."
            ),
            localized(
                "You can leave this club only after the transfer succeeds.",
                "Você só poderá sair deste clube depois que a transferência for concluída."
            )
        ]
    }
    func clubTransferAccessibility(
        name: String,
        role: String,
        state: String,
        eligible: Bool?
    ) -> String {
        localized(
            "\(name), \(clubTransferRole(role)), \(clubTransferState(state)), \(clubTransferEligibility(eligible))",
            "\(name), \(clubTransferRole(role)), \(clubTransferState(state)), \(clubTransferEligibility(eligible))"
        )
    }
    func clubTransferFailure(_ failure: OwnershipTransferFailure) -> String {
        switch failure {
        case .connectivity:
            return localized(
                "We couldn't confirm the transfer. Retry with the same request.",
                "Não foi possível confirmar a transferência. Tente de novo com a mesma solicitação."
            )
        case .resultMismatch:
            return localized(
                "The server returned an unexpected transfer. Refresh the club.",
                "O servidor retornou uma transferência inesperada. Atualize o clube."
            )
        case .refresh:
            return localized(
                "The transfer was received, but the club could not refresh. Try again.",
                "A transferência foi recebida, mas o clube não pôde ser atualizado. Tente de novo."
            )
        case .implementation:
            return localized(
                "The transfer could not be completed. Refresh before trying again.",
                "Não foi possível concluir a transferência. Atualize antes de tentar de novo."
            )
        case let .semantic(code):
            switch code {
            case "USER_CLUB_LIMIT_REACHED":
                return localized(
                    "This transfer would exceed your club limit. Preview again after refreshing.",
                    "Esta transferência ultrapassaria seu limite de clubes. Atualize e consulte novamente."
                )
            case "MEMBERSHIP_NOT_FOUND":
                return clubTransferMembershipNotFound
            case "MEMBERSHIP_NOT_ACTIVE":
                return clubTransferMembershipNotActive
            case "MEMBERSHIP_ROLE_CONFLICT",
                 "OWNERSHIP_TRANSFER_REQUIRED",
                 "CLUB_OWNERSHIP_TRANSFER_REQUIRED",
                 "CLUB_CLOSED":
                return clubTransferMembershipRoleConflict
            case "FORBIDDEN":
                return localized(
                    "You no longer have permission to transfer this club. Refresh it.",
                    "Você não tem mais permissão para transferir este clube. Atualize-o."
                )
            case "IDEMPOTENCY_KEY_REUSED":
                return localized(
                    "This transfer request was already used. Do not submit it again.",
                    "Esta solicitação de transferência já foi usada. Não a envie novamente."
                )
            default:
                return localized(
                    "The server could not complete this transfer. Refresh before trying again.",
                    "O servidor não pôde concluir esta transferência. Atualize antes de tentar de novo."
                )
            }
        }
    }
    var clubLeaderboardAll: String { localized("All books", "Todos os livros") }
    var clubLeaderboardScope: String { localized("Leaderboard book", "Livro do ranking") }
    func clubLeaderboardRank(_ rank: Int) -> String {
        localized("Rank \(rank)", "Posição \(rank)")
    }
}
