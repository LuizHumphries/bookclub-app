import Foundation
import SwiftUI

extension BookclubCopy {
    var safetyReportAction: String { localized("Report", "Denunciar") }
    var safetyReportClubAction: String { localized("Report Club", "Denunciar clube") }
    var safetyReportProfileAction: String { localized("Report profile", "Denunciar perfil") }
    var safetyReportNotesAction: String { localized("Report notes", "Denunciar anotações") }
    var safetyReportTitle: String { localized("Report a safety concern", "Denunciar um problema de segurança") }
    var safetyReportBody: String {
        localized(
            "Choose the reason that best describes what you saw. Reports are reviewed by the Bookclub team.",
            "Escolha o motivo que melhor descreve o que você viu. As denúncias são analisadas pela equipe do Bookclub."
        )
    }
    var safetyReportTargetClub: String { localized("About this club", "Sobre este clube") }
    var safetyReportTargetMember: String { localized("About this member", "Sobre este integrante") }
    var safetyReportTargetNote: String { localized("About these shared notes", "Sobre estas anotações compartilhadas") }
    var safetyReportTargetPageReaction: String { localized("About this page reaction", "Sobre esta reação de página") }
    var safetyReportTargetCommunityNote: String { localized("About this community note", "Sobre esta anotação da comunidade") }
    var safetyReportReasonLabel: String { localized("Reason", "Motivo") }
    var safetyReportExplanationLabel: String { localized("Details (optional)", "Detalhes (opcional)") }
    var safetyReportExplanationPlaceholder: String { localized("Tell us what happened", "Conte o que aconteceu") }
    var safetyReportSubmit: String { localized("Send report", "Enviar denúncia") }
    var safetyReportRetry: String { localized("Try again", "Tentar de novo") }
    var safetyReportSent: String { localized("Report sent. Thank you for helping keep Bookclub safe.", "Denúncia enviada. Obrigado por ajudar a manter o Bookclub seguro.") }
    var safetyReportFailed: String { localized("We couldn't send this report. Try again later.", "Não foi possível enviar a denúncia. Tente novamente.") }
    var safetyReportChooseReason: String { localized("Choose a reason before sending.", "Escolha um motivo antes de enviar.") }
    var safetyReportBadRequest: String { localized("Check the report details and try again.", "Confira os detalhes da denúncia e tente novamente.") }
    var safetyReportForbidden: String { localized("You can't report this item from your current membership.", "Você não pode denunciar este item com sua participação atual.") }
    var safetyReportNotFound: String { localized("This item is no longer available to report.", "Este item não está mais disponível para denúncia.") }
    var safetyReportConflict: String { localized("This report was already submitted.", "Esta denúncia já foi enviada.") }
    var safetyReportRateLimited: String { localized("Too many reports were sent. Try again later.", "Muitas denúncias foram enviadas. Tente novamente mais tarde.") }
    var safetyReportReference: String { localized("Report reference", "Referência da denúncia") }
    var safetyReportCopyReference: String { localized("Copy reference", "Copiar referência") }
    var safetyReportReferenceCopied: String { localized("Reference copied.", "Referência copiada.") }
    var safetyReportSupport: String { localized("Contact support", "Falar com o suporte") }
    var safetyReportHarassment: String { localized("Harassment", "Assédio") }
    var safetyReportHate: String { localized("Hate or discrimination", "Ódio ou discriminação") }
    var safetyReportSexualContent: String { localized("Sexual content", "Conteúdo sexual") }
    var safetyReportThreats: String { localized("Threats", "Ameaças") }
    var safetyReportPrivacy: String { localized("Privacy", "Privacidade") }
    var safetyReportSpam: String { localized("Spam or scam", "Spam ou golpe") }
    var safetyReportOther: String { localized("Something else", "Outro motivo") }
    var clubMemberBlocked: String { localized("Blocked", "Bloqueado") }
    var clubBooksTitle: String { localized("Books", "Livros") }
    var sharedReadingTitle: String { localized("Shared Reading", "Leitura compartilhada") }
    var sharedReadingSubtitle: String { localized("One book, one deadline, read together.", "Um livro, um prazo, lido em conjunto.") }
    var sharedReadingChoose: String { localized("Choose the next book", "Escolher o próximo livro") }
    var sharedReadingOpenCard: String { localized("Choose the next book together", "Escolham juntos o próximo livro") }
    var sharedReadingNoRound: String { localized("No round is scheduled", "Nenhuma rodada agendada") }
    var sharedReadingHistory: String { localized("Round history", "Histórico de rodadas") }
    var sharedReadingStart: String { localized("Start shared reading", "Iniciar leitura compartilhada") }
    var sharedReadingLoading: String { localized("Loading rounds…", "Carregando rodadas…") }
    var sharedReadingNow: String { localized("Reading now", "Lendo agora") }
}
