import Foundation
import SwiftUI

extension BookclubCopy {
    var clubInviteTitle: String { localized("Invite someone", "Convidar alguém") }
    var clubInviteSubtitle: String {
        localized(
            "Create a one-time invite for this club. It expires in seven days.",
            "Crie um convite de uso único para este clube. Ele expira em sete dias."
        )
    }
    var clubInviteCreate: String { localized("Create invite", "Criar convite") }
    var clubInviteCreating: String { localized("Creating invite", "Criando convite") }
    var clubInviteShare: String { localized("Share invite", "Compartilhar convite") }
    func clubInviteShareSubject(_ clubName: String) -> String {
        localized("Bookclub invite for \(clubName)", "Convite do Bookclub para \(clubName)")
    }
    func clubInviteShareMessage(_ clubName: String) -> String {
        localized(
            "Join \(clubName) on Bookclub.",
            "Entre em \(clubName) no Bookclub."
        )
    }
    var clubInviteLinkLabel: String { localized("Invite link", "Link do convite") }
    var clubInviteLinkBody: String {
        localized(
            "Share this link with the person you want to invite. It can be used once.",
            "Compartilhe este link com a pessoa que você quer convidar. Ele pode ser usado uma vez."
        )
    }
    var clubInviteTokenLabel: String { localized("Invite token", "Token do convite") }
    var clubInviteTokenBody: String {
        localized(
            "Share this token with the person you want to invite. It can be used once.",
            "Compartilhe este token com a pessoa que você quer convidar. Ele pode ser usado uma vez."
        )
    }
    var clubInviteReady: String {
        localized("Your invite is ready.", "Seu convite está pronto.")
    }
    var clubInviteFailed: String {
        localized("We couldn't create an invite. Check your connection and try again.", "Não foi possível criar um convite. Confira sua conexão e tente de novo.")
    }
    var clubInvitationsAction: String { localized("Invitations", "Convites") }
    var clubInvitationsTitle: String { localized("Invitations", "Convites") }
    var clubInvitationsEmptyTitle: String { localized("No invitations yet.", "Nenhum convite ainda.") }
    var clubInvitationsEmptyBody: String {
        localized(
            "Create an invite to bring someone into this club.",
            "Crie um convite para trazer alguém para este clube."
        )
    }
    var clubInvitationsLoading: String { localized("Loading invitations", "Carregando convites") }
    var clubInvitationsCreatedLabel: String { localized("Created", "Criado") }
    var clubInvitationsExpiresLabel: String { localized("Expires", "Expira") }
    func clubInvitationCreated(_ date: String) -> String {
        localized("Created \(date)", "Criado em \(date)")
    }
    func clubInvitationExpires(_ date: String) -> String {
        localized("Expires \(date)", "Expira em \(date)")
    }
    var clubInvitationDateUnavailable: String { localized("Date unavailable", "Data indisponível") }
    var clubInvitationStatusOpen: String { localized("Open", "Aberto") }
    var clubInvitationStatusAccepted: String { localized("Accepted", "Aceito") }
    var clubInvitationStatusRevoked: String { localized("Revoked", "Revogado") }
    var clubInvitationStatusCapacityRejected: String {
        localized("Capacity rejected", "Recusado por lotação")
    }
    var clubInvitationStatusCreatorBlocked: String {
        localized("Creator blocked", "Criador bloqueado")
    }
    var clubInvitationStatusExpired: String { localized("Expired", "Expirado") }
    var clubInvitationStatusUnavailable: String {
        localized("Status unavailable", "Status indisponível")
    }
    var clubInvitationStatusAcceptedExplanation: String {
        localized("This invite was used.", "Este convite foi usado.")
    }
    var clubInvitationStatusRevokedExplanation: String {
        localized("This invite no longer works.", "Este convite não funciona mais.")
    }
    var clubInvitationStatusCapacityRejectedExplanation: String {
        localized("The club had no open seat when it was used.", "O clube não tinha vaga quando ele foi usado.")
    }
    var clubInvitationStatusCreatorBlockedExplanation: String {
        localized("The creator was blocked, so this invite stopped working.", "O criador foi bloqueado, então este convite parou de funcionar.")
    }
    var clubInvitationStatusExpiredExplanation: String {
        localized("This invite passed its expiry date.", "Este convite passou da data de validade.")
    }
    var clubInvitationRevokeAction: String { localized("Revoke invite", "Revogar convite") }
    func clubInvitationRevokeTitle(_ createdDate: String) -> String {
        localized("Revoke the invite from \(createdDate)?", "Revogar o convite de \(createdDate)?")
    }
    var clubInvitationRevokeBody: String {
        localized(
            "The existing link will stop working and cannot be restored.",
            "O link existente vai parar de funcionar e não poderá ser restaurado."
        )
    }
    var clubInvitationRevokeConfirm: String { localized("Revoke", "Revogar") }
    var clubInvitationRevokedToast: String { localized("Invite revoked", "Convite revogado") }
    var clubInvitationsInitialFailed: String {
        localized("Invitations could not be loaded. Try again.", "Não foi possível carregar os convites. Tente de novo.")
    }
    var clubInvitationsInitialFailureBody: String {
        localized("Check your connection and try again.", "Confira sua conexão e tente de novo.")
    }
    var clubInvitationsRefreshFailed: String {
        localized("The list could not be refreshed. Your invitations are still here.", "Não foi possível atualizar a lista. Seus convites continuam aqui.")
    }
    var clubInvitationsRefreshFailedTitle: String {
        localized("Invitations could not be refreshed.", "Não foi possível atualizar os convites.")
    }
    var clubInvitationsLostAccess: String {
        localized("You no longer have access to invitation management.", "Você não tem mais acesso ao gerenciamento de convites.")
    }
    var clubInvitationNoLongerAvailable: String {
        localized("That invite is no longer available. The list was refreshed.", "Esse convite não está mais disponível. A lista foi atualizada.")
    }
    var clubInvitationExpiredNotice: String {
        localized("That invite expired. The list was refreshed.", "Esse convite expirou. A lista foi atualizada.")
    }
    var clubInvitationAlreadyRevokedNotice: String {
        localized("That invite was already revoked. The list was refreshed.", "Esse convite já foi revogado. A lista foi atualizada.")
    }
    var clubInvitationAlreadyAcceptedNotice: String {
        localized("That invite was already used. The list was refreshed.", "Esse convite já foi usado. A lista foi atualizada.")
    }
    var clubInvitationConflictNotice: String {
        localized("The club changed while you were revoking this invite. The list was refreshed.", "O clube mudou enquanto você revogava este convite. A lista foi atualizada.")
    }
    var clubInvitationRevokeFailed: String {
        localized("The invite could not be revoked. Try again or cancel.", "Não foi possível revogar o convite. Tente de novo ou cancele.")
    }
    var clubInvitationRetry: String { localized("Try again", "Tentar de novo") }
    var clubInvitationIdempotencyFailed: String {
        localized("This revoke could not be safely retried. Cancel and start again.", "Não foi possível repetir esta revogação com segurança. Cancele e comece de novo.")
    }
    var clubsCreateAccessibility: String { localized("Create a club", "Criar um clube") }
    var clubsEnterAccessibility: String { localized("Enter a club", "Entrar em um clube") }
    var clubEnterTitle: String { localized("Enter a club", "Entrar em um clube") }
    var clubEnterSubtitle: String {
        localized(
            "Paste the invite token someone shared with you.",
            "Cole o token do convite que alguém compartilhou com você."
        )
    }
    var clubEnterTokenLabel: String { localized("Invite token", "Token do convite") }
    var clubEnterTokenPlaceholder: String { localized("Paste your token", "Cole seu token") }
    var clubEnterAction: String { localized("Enter club", "Entrar no clube") }
    var clubInviteJoinAction: String { localized("Join club", "Entrar no clube") }
    var clubInviteJoinBody: String {
        localized(
            "Joining creates a membership in this club. Confirm when you are ready.",
            "Ao entrar, você cria uma participação neste clube. Confirme quando estiver pronto."
        )
    }
    var clubEntering: String { localized("Entering club", "Entrando no clube") }
    var clubEnteredNotice: String { localized("You joined the club.", "Você entrou no clube.") }
    func clubEnterFailed(
        code: String?,
        category: InvitationFailureCategory = .deterministic
    ) -> String {
        switch code {
        case "INVITATION_EXPIRED", "TOKEN_EXPIRED":
            return localized("This invite has expired. Ask for a new one.", "Este convite expirou. Peça um novo.")
        case "INVITATION_REVOKED":
            return localized("The sender revoked this invite. Ask for a new one.", "Quem enviou revogou este convite. Peça um novo.")
        case "INVITATION_ALREADY_ACCEPTED":
            return localized("This invite has already been used. Ask for a new one.", "Este convite já foi usado. Peça um novo.")
        case "MEMBERSHIP_ALREADY_EXISTS":
            return localized("You are already in this club.", "Você já está neste clube.")
        case "INVITATION_NOT_FOUND", "INVALID_TOKEN":
            return localized("This invite link is invalid. Ask for a new one.", "Este link de convite é inválido. Peça um novo.")
        case "CLUB_CAPACITY_REACHED":
            return localized("This invitation has reached a club or account capacity limit.", "Este convite atingiu um limite de capacidade do clube ou da conta.")
        case "CLUB_CLOSED":
            return localized("This club is closed. Ask an owner to reopen it.", "Este clube está fechado. Peça ao proprietário para reabri-lo.")
        case "USER_CLUB_LIMIT_REACHED":
            return localized("You have reached your club limit. Leave a club and try again.", "Você atingiu o limite de clubes. Saia de um clube e tente de novo.")
        case "UNAUTHORIZED_AFTER_HANDOFF":
            return localized("We couldn't confirm your session. Close this invite and try again.", "Não foi possível confirmar sua sessão. Feche este convite e tente de novo.")
        case "UNAUTHORIZED":
            return localized("Your session ended. Sign in and try the invite again.", "Sua sessão terminou. Entre na conta e tente o convite novamente.")
        default:
            switch category {
            case .connectivity:
                return localized(
                    "Check your connection and try the invite again.",
                    "Confira sua conexão e tente o convite novamente."
                )
            case .unexpectedResponse:
                return localized(
                    "We couldn't understand the server response. Try again later.",
                    "Não foi possível entender a resposta do servidor. Tente novamente mais tarde."
                )
            case .deterministic, .unauthorized:
                return localized(
                    "That invite could not be used. Check the token and try again.",
                    "Não foi possível usar esse convite. Confira o token e tente de novo."
                )
            }
        }
    }
    var clubReading: String { localized("Reading", "Lendo") }
    var clubReadingRead: String { localized("Read", "Lido") }
    var clubReadingAbandoned: String { localized("Dropped", "Abandonado") }
    var clubReadingWithdrawn: String { localized("Withdrawn", "Retirado") }
    var clubReadingUnavailable: String {
        localized("Reading status unavailable", "Status da leitura indisponível")
    }
    func clubReadingOutcome(_ outcome: String?) -> String {
        switch outcome {
        case nil: return clubReading
        case "read": return clubReadingRead
        case "abandoned": return clubReadingAbandoned
        case "withdrawn": return clubReadingWithdrawn
        default: return clubReadingUnavailable
        }
    }
}
