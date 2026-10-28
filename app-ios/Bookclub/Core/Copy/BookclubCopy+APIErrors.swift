import Foundation
import SwiftUI

extension BookclubCopy {
    // MARK: API errors

    /// Maps the stable API code to reader-facing copy. The server's message is kept
    /// for diagnostics, but it is not shown because it has no language guarantee.
    func apiErrorMessage(code: String?, fallback: String? = nil) -> String {
        switch code {
        case "AGE_REQUIRED": return apiErrorAgeRequired
        case "AGE_ALREADY_SET": return apiErrorAgeAlreadySet
        case "AGE_UNDER_MINIMUM": return ageUnderBody
        case "PURCHASE_AGE_UNVERIFIED", "PURCHASE_NOT_ADULT", "PURCHASE_STORE_SIGNAL_MINOR": return apiErrorPurchaseBlocked
        case "BAD_GATEWAY": return apiErrorBadGateway
        case "BAD_REQUEST": return apiErrorBadRequest
        case "BOOK_EDITION_UNAVAILABLE": return searchEditionUnavailable
        case "BOOK_METADATA_INVALID": return searchMetadataInvalid
        case "BOOK_PROVIDER_UNAVAILABLE": return searchProviderDown
        case "CLUB_BOOK_IN_USE": return clubBookInUseBody
        case "CLUB_BOOK_LIMIT_REACHED": return clubBookFull
        case "CLUB_BOOK_NOT_AVAILABLE": return clubBookNotAddable
        case "CLUB_BOOK_NOT_FOUND": return apiErrorClubBookNotFound
        case "CLUB_BOOK_PAST_READ": return clubPastRead
        case "CLUB_BOOK_GRACE_ACTIVE": return clubBookGraceBody
        case "CLUB_BOOK_NOT_CURRENT", "CLUB_BOOK_NOT_FREE_CHOICE", "CLUB_BOOK_STATE_CONFLICT": return clubBookFinishBody
        case "CLUB_PAST_READ_MEMBER_INVALID": return apiErrorInvalidInput
        case "CLUB_CAPACITY_REACHED": return apiErrorClubCapacity
        case "CLUB_CLOSED": return clubClosedNotice
        case "CLUB_NOT_CLOSED": return apiErrorClubAlreadyOpen
        case "CLUB_OWNERSHIP_TRANSFER_REQUIRED": return deleteOwnsClub
        case "CLUB_READING_ALREADY_EXISTS": return apiErrorClubReadingAlreadyExists
        case "CLUB_READING_NOT_ACTIVE": return clubRemoveReadingNotActive
        case "CLUB_READING_NOT_FOUND": return clubRemoveReadingNotFound
        case "CLUB_READING_NOT_PENDING": return apiErrorReadingNotPending
        case "DATABASE_BAD_CONNECTION": return apiErrorDatabaseUnavailable
        case "EMAIL_ALREADY_VERIFIED": return apiErrorEmailAlreadyVerified
        case "ENTITLEMENT_OWNERSHIP_CONFLICT": return apiErrorBadRequest
        case "ENTITLEMENT_PROVIDER_EVENT_CONFLICT", "ENTITLEMENT_PROVIDER_UNAVAILABLE": return apiErrorBadGateway
        case "FORBIDDEN": return apiErrorForbidden
        case "IDEMPOTENCY_KEY_REUSED": return apiErrorRequestAlreadyUsed
        case "IMPORT_ROW_PROCESSING": return apiErrorImportRowProcessing
        case "INTERNAL_SERVER_ERROR": return apiErrorInternal
        case "INVALID_BODY", "INVALID_PARAMS", "INVALID_QUERY", "UNPROCESSABLE_ENTITY":
            return apiErrorInvalidInput
        case "INVALID_EMAIL_OR_PASSWORD": return invalidCredentials
        case "INVALID_PASSWORD": return invalidCredentials
        case "INVALID_READING_RECORD_TRANSITION": return apiErrorReadingTransition
        case "INVALID_TOKEN": return apiErrorInvalidToken
        case "INVITATION_ALREADY_ACCEPTED": return clubInvitationAlreadyAcceptedNotice
        case "INVITATION_EXPIRED": return clubInvitationExpiredNotice
        case "INVITATION_NOT_FOUND": return apiErrorInvalidInvite
        case "INVITATION_REVOKED": return apiErrorInviteRevoked
        case "MEMBERSHIP_ALREADY_EXISTS": return apiErrorAlreadyMember
        case "MEMBERSHIP_NOT_ACTIVE": return clubRemoveReadingMembershipInactive
        case "MEMBERSHIP_NOT_BLOCKED": return apiErrorMembershipNotBlocked
        case "MEMBERSHIP_NOT_FOUND": return apiErrorMembershipNotFound
        case "MEMBERSHIP_ROLE_CONFLICT": return apiErrorRoleChanged
        case "NOT_FOUND": return apiErrorNotFound
        case "OWNERSHIP_TRANSFER_REQUIRED": return deleteOwnsClub
        case "PAGE_COUNT_EXCEEDED": return apiErrorPageCountExceeded
        case "PAGE_REACTION_ALREADY_EXISTS": return apiErrorBadRequest
        case "PAGE_REACTION_LIMIT_REACHED": return apiErrorPageReactionLimit
        case "PAGE_REACTION_TOO_LONG": return apiErrorPageReactionTooLong
        case "NOTES_REMOVED": return apiErrorNotesRemoved
        case "GONE": return apiErrorGone
        case "PASSWORD_TOO_LONG": return apiErrorPasswordTooLong
        case "PASSWORD_TOO_SHORT": return passwordTooShort
        case "PAYLOAD_TOO_LARGE": return apiErrorPayloadTooLarge
        case "PERK_REQUIRED": return apiErrorPerkRequired
        case "READING_RECORD_CONNECTED": return apiErrorReadingConnected
        case "RETROSPECTIVA_LOCKED": return retrospectivaNotAvailable
        case "REVIEW_ALREADY_EXISTS": return bookReviewExists
        case "SERVICE_UNAVAILABLE": return apiErrorBadGateway
        case "SHARED_READING_DEADLINE": return apiErrorRoundDeadline
        case "SHARED_READING_DEADLINE_PASSED": return sharedReadingDeadlinePassed
        case "SHARED_READING_POLL_ALREADY_OPEN": return apiErrorPollAlreadyOpen
        case "SHARED_READING_POLL_BOOK_CONFLICT": return apiErrorPollBookConflict
        case "SHARED_READING_POLL_CLOSED": return apiErrorPollClosed
        case "SHARED_READING_POLL_NOT_FOUND": return apiErrorPollNotFound
        case "SHARED_READING_POLL_OPTION_NOT_FOUND": return apiErrorPollOptionNotFound
        case "SHARED_READING_ROUND_ACTIVE": return apiErrorRoundActive
        case "SHARED_READING_ROUND_BOOK_CONFLICT": return apiErrorRoundBookConflict
        case "SHARED_READING_ROUND_FINALIZED": return apiErrorRoundFinalized
        case "SHARED_READING_ROUND_GATE_OPEN": return apiErrorRoundGateOpen
        case "SHARED_READING_ROUND_MODE_CONFLICT": return apiErrorRoundModeConflict
        case "SHARED_READING_ROUND_NOT_FOUND": return apiErrorRoundNotFound
        case "SHARED_READING_ROUND_REQUIRED": return apiErrorRoundRequired
        case "SHARED_READING_ROUND_SCHEDULED": return apiErrorRoundScheduled
        case "TOKEN_EXPIRED": return verificationLinkExpired
        case "TOO_MANY_REQUESTS": return apiErrorTooManyRequests
        case "UNAUTHORIZED": return apiErrorUnauthorized
        case "UNSUPPORTED_MEDIA_TYPE": return apiErrorUnsupportedMedia
        case "USER_BOOK_CONNECTED": return apiErrorUserBookConnected
        case "READING_GOAL_YEAR_READ_ONLY": return apiErrorReadingGoalYearReadOnly
        case "PLANNED_YEAR_OUT_OF_RANGE": return apiErrorPlannedYearOutOfRange
        case "USER_BOOK_NOT_WANT_TO_READ": return apiErrorUserBookNotWantToRead
        case "USER_BOOK_LIMIT_REACHED": return apiErrorUserBookLimit
        case "USER_ALREADY_EXISTS_USE_ANOTHER_EMAIL", "EMAIL_ALREADY_EXISTS", "EMAIL_TAKEN", "USER_ALREADY_EXISTS":
            return emailAlreadyRegistered
        case "EMAIL_NOT_VERIFIED": return emailNotVerified
        case "USER_CLUB_LIMIT_REACHED": return clubLimitReachedNotice
        default:
            return termsErrorMessage(code: code) ?? (code == nil ? (fallback ?? apiErrorUnknown) : apiErrorUnknown)
        }
    }

    var apiErrorBadGateway: String {
        localized("The service is unavailable right now. Try again later.", "O serviço está indisponível agora. Tente novamente mais tarde.")
    }
    var apiErrorImportRowProcessing: String {
        localized("This book is still being imported. Check progress and try again.", "Este livro ainda está sendo importado. Verifique o progresso e tente de novo.")
    }
    var apiErrorPerkRequired: String {
        localized("This feature isn't available for your account.", "Este recurso não está disponível para sua conta.")
    }
    var apiErrorBadRequest: String {
        localized("Check the information and try again.", "Confira as informações e tente novamente.")
    }
    var apiErrorClubBookNotFound: String {
        localized("This club book is no longer available. Refresh and try again.", "Este livro do clube não está mais disponível. Atualize e tente novamente.")
    }
    var apiErrorClubCapacity: String {
        localized("A club or account capacity limit was reached.", "Um limite de capacidade do clube ou da conta foi atingido.")
    }
    var apiErrorClubAlreadyOpen: String {
        localized("This club is already open.", "Este clube já está aberto.")
    }
    var apiErrorReadingNotPending: String {
        localized("This reading is no longer waiting for a choice.", "Esta leitura não está mais aguardando uma escolha.")
    }
    var apiErrorDatabaseUnavailable: String {
        localized("The service couldn't load its data right now. Try again later.", "O serviço não conseguiu carregar os dados agora. Tente novamente mais tarde.")
    }
    var apiErrorClubReadingAlreadyExists: String {
        localized("You already have an open reading for this book in the club.", "Você já tem uma leitura aberta deste livro no clube.")
    }
    var apiErrorEmailAlreadyVerified: String {
        localized("Your email is already confirmed.", "Seu e-mail já está confirmado.")
    }
    var apiErrorForbidden: String {
        localized("You don't have permission to do that.", "Você não tem permissão para fazer isso.")
    }
    var apiErrorRequestAlreadyUsed: String {
        localized("This request was already used. Refresh and try again.", "Esta solicitação já foi usada. Atualize e tente novamente.")
    }
    var apiErrorInternal: String {
        localized("Something went wrong on our side. Try again later.", "Algo deu errado do nosso lado. Tente novamente mais tarde.")
    }
    var apiErrorInvalidInput: String {
        localized("Some information is invalid. Check it and try again.", "Algumas informações são inválidas. Confira e tente novamente.")
    }
    var apiErrorInvalidToken: String {
        localized("This link is invalid. Request a new one.", "Este link é inválido. Solicite um novo.")
    }
    var apiErrorReadingTransition: String {
        localized("That reading can't move to this state yet. Refresh and try again.", "Essa leitura ainda não pode mudar para esse estado. Atualize e tente novamente.")
    }
    var apiErrorInvalidInvite: String {
        localized("This invite is no longer available. Ask for a new one.", "Este convite não está mais disponível. Peça um novo.")
    }
    var apiErrorInviteRevoked: String {
        localized("The sender revoked this invite. Ask for a new one.", "Quem enviou revogou este convite. Peça um novo.")
    }
    var apiErrorAlreadyMember: String {
        localized("You are already in this club.", "Você já está neste clube.")
    }
    var apiErrorMembershipNotBlocked: String {
        localized("This member is not blocked anymore. Refresh the club.", "Este integrante não está mais bloqueado. Atualize o clube.")
    }
    var apiErrorMembershipNotFound: String {
        localized("This membership is no longer available. Refresh the club.", "Esta participação não está mais disponível. Atualize o clube.")
    }
    var apiErrorRoleChanged: String {
        localized("This member's role changed. Refresh and try again.", "A função deste integrante mudou. Atualize e tente novamente.")
    }
    var apiErrorNotFound: String {
        localized("That item is no longer available. Refresh and try again.", "Esse item não está mais disponível. Atualize e tente novamente.")
    }
    var apiErrorPasswordTooLong: String {
        localized("That password is too long. Choose a shorter one.", "Essa senha é longa demais. Escolha uma mais curta.")
    }
    var apiErrorPageCountExceeded: String {
        localized("That page is beyond this book's total. Choose an earlier page.", "Essa página ultrapassa o total do livro. Escolha uma página anterior.")
    }
    var apiErrorPageReactionLimit: String {
        localized(
            "You've reached the reaction limit for this book. Delete an existing reaction before adding another.",
            "Você atingiu o limite de reações deste livro. Exclua uma reação existente antes de adicionar outra."
        )
    }
    var apiErrorPageReactionTooLong: String {
        localized("That reaction is too long. Keep it to 200 characters.", "Essa reação é longa demais. Use até 200 caracteres.")
    }
    var apiErrorNotesRemoved: String {
        localized("Notes were replaced by reviews. Write a review instead.", "As notas foram substituídas por resenhas. Escreva uma resenha.")
    }
    var apiErrorGone: String {
        localized("This feature is no longer available.", "Este recurso não está mais disponível.")
    }
    var apiErrorPayloadTooLarge: String {
        localized("That file is too large. Choose a smaller one.", "Esse arquivo é grande demais. Escolha um menor.")
    }
    var apiErrorReadingConnected: String {
        localized("This reading is connected to a club and can't be changed here.", "Esta leitura está ligada a um clube e não pode ser alterada aqui.")
    }
    var apiErrorRoundDeadline: String {
        localized("This round's deadline does not allow that action yet.", "O prazo desta rodada ainda não permite essa ação.")
    }
    var apiErrorPollAlreadyOpen: String {
        localized("A poll is already open for this club. Finish it before starting another.", "Já existe uma votação aberta neste clube. Encerre-a antes de iniciar outra.")
    }
    var apiErrorPollBookConflict: String {
        localized("That book is already part of another poll choice. Refresh and try again.", "Esse livro já faz parte de outra opção de votação. Atualize e tente novamente.")
    }
    var apiErrorPollClosed: String {
        localized("This poll is already closed. Refresh to see the result.", "Esta votação já foi encerrada. Atualize para ver o resultado.")
    }
    var apiErrorPollNotFound: String {
        localized("This poll is no longer available. Refresh and try again.", "Esta votação não está mais disponível. Atualize e tente novamente.")
    }
    var apiErrorPollOptionNotFound: String {
        localized("That poll choice is no longer available. Refresh and try again.", "Essa opção de votação não está mais disponível. Atualize e tente novamente.")
    }
    var apiErrorRoundActive: String {
        localized("A round is already active for this club.", "Já existe uma rodada ativa neste clube.")
    }
    var apiErrorRoundBookConflict: String {
        localized("That book is already part of another round. Refresh and try again.", "Esse livro já faz parte de outra rodada. Atualize e tente novamente.")
    }
    var apiErrorRoundFinalized: String {
        localized("This round is already finished and can't be changed.", "Esta rodada já terminou e não pode ser alterada.")
    }
    var apiErrorRoundGateOpen: String {
        localized("Finish the current reading before completing this round.", "Conclua a leitura atual antes de finalizar esta rodada.")
    }
    var apiErrorRoundModeConflict: String {
        localized("That action doesn't match this club's reading mode.", "Essa ação não combina com o modo de leitura deste clube.")
    }
    var apiErrorRoundNotFound: String {
        localized("This round is no longer available. Refresh and try again.", "Esta rodada não está mais disponível. Atualize e tente novamente.")
    }
    var apiErrorRoundRequired: String {
        localized("This action requires a shared reading round.", "Esta ação exige uma rodada de leitura compartilhada.")
    }
    var apiErrorRoundScheduled: String {
        localized("This round is scheduled to start later.", "Esta rodada está agendada para começar mais tarde.")
    }
    var apiErrorTooManyRequests: String {
        localized("Too many requests. Wait a moment and try again.", "Muitas solicitações. Aguarde um momento e tente novamente.")
    }
    var apiErrorUnauthorized: String {
        localized("You don't have access to do that. Sign in again if needed.", "Você não tem acesso para fazer isso. Entre novamente, se necessário.")
    }
    var apiErrorUnsupportedMedia: String {
        localized("That format isn't supported. Choose a different file.", "Esse formato não é compatível. Escolha outro arquivo.")
    }
    var apiErrorUserBookConnected: String {
        localized("This book is connected to a club and can't be removed here.", "Este livro está ligado a um clube e não pode ser removido aqui.")
    }
    var apiErrorUserBookLimit: String {
        localized("Your library has reached its book limit.", "Sua biblioteca atingiu o limite de livros.")
    }
    var apiErrorUnknown: String {
        localized("We couldn't complete that. Try again later.", "Não foi possível concluir. Tente novamente mais tarde.")
    }
}
