import Foundation
import SwiftUI

extension BookclubCopy {
    var clubCompetitionEmpty: String {
        localized(
            "No club reading is active right now.",
            "Nenhuma leitura do clube está ativa agora."
        )
    }
    var clubStartReading: String { localized("Start reading", "Começar a ler") }
    var clubReadAgain: String { localized("Read again", "Ler de novo") }
    var clubReadingNow: String { localized("Reading now", "Lendo agora") }
    /// A club reading the server has left open while its *reading record* is paused —
    /// which is what happens to every other club book the moment the reader starts one.
    var clubReadingPaused: String { localized("Paused", "Pausado") }
    var clubOpenBookHint: String { localized("Opens your notes and progress", "Abre suas notas e seu progresso") }
    var clubMostReaders: String { localized("Most active", "Mais ativo") }
    var clubBookNotStarted: String { localized("Not started", "Ainda não começou") }
    func clubReadingNowCount(_ count: Int) -> String {
        if count == 1 {
            return localized("1 reader now", "1 pessoa lendo agora")
        }
        return localized("\(count) readers now", "\(count) pessoas lendo agora")
    }
    var clubReadingFinished: String { localized("Finished", "Concluído") }
    var clubBookFinished: String { localized("Book finished", "Livro concluído") }
    var clubPastRead: String { localized("Read", "Lidos") }
    var clubArchivedBook: String { localized("Archived", "Arquivado") }
    func clubPagesLeft(_ pages: Int) -> String {
        localized("\(pages) pages left", "Faltam \(pages) páginas")
    }
    var clubReadingsTitle: String { localized("Reading history", "Histórico de leitura") }
    var clubNoReadings: String { localized("No shared reading yet.", "Nenhuma leitura compartilhada ainda.") }
    var clubStatsMembers: String { localized("Members", "Membros") }
    var clubStatsBooks: String { localized("Books", "Livros") }
    var clubStatsPages: String { localized("Pages", "Páginas") }
    var clubStatsDays: String { localized("Days", "Dias") }
    var clubStatsOpensMembers: String { localized("Opens the member list", "Abre a lista de integrantes") }
    var clubStatsOpensBooks: String { localized("Opens the club's books", "Abre os livros do clube") }
    var clubSettingsAction: String { localized("Club settings", "Configurações do clube") }
    var clubSettingsTitle: String { localized("Club settings", "Configurações do clube") }
    var clubSettingsSave: String { localized("Save changes", "Salvar alterações") }
    var clubSettingsSaved: String { localized("Club settings saved", "Configurações salvas") }
    var clubSettingsFailed: String {
        localized("Those changes could not be saved. Try again.", "Não foi possível salvar essas alterações. Tente de novo.")
    }
    var clubSettingsNameLabel: String { localized("Club name", "Nome do clube") }
    var clubSettingsDescriptionLabel: String { localized("Description", "Descrição") }
    var clubSettingsDescriptionPlaceholder: String { localized("What are you reading together?", "O que vocês estão lendo juntos?") }
    var clubReadingSetupTitle: String { localized("Start this book", "Começar este livro") }
    var clubReadingSetupImportSubtitle: String {
        localized(
            "Choose an existing reading to bring into the club, or start a new one.",
            "Escolha uma leitura existente para levar ao clube ou comece uma nova."
        )
    }
    var clubReadingSetupFreshSubtitle: String {
        localized(
            "Start a new reading in the club.",
            "Comece uma leitura nova no clube."
        )
    }
    var clubStartFresh: String { localized("Start a new reading", "Começar uma leitura nova") }
    var clubUseCurrentReading: String { localized("Use current reading", "Usar leitura atual") }
    var clubReadingStartedToast: String { localized("Reading started", "Leitura iniciada") }
    var clubBookAddedToast: String { localized("Book added to the club", "Livro adicionado ao clube") }
    var clubReadingSetupFailed: String {
        localized("This book could not be added to your reading. Try again.", "Não foi possível adicionar este livro à sua leitura. Tente de novo.")
    }
    var clubDeleteAction: String { localized("Delete club", "Excluir clube") }
    var clubDeleteTitle: String { localized("Delete this club?", "Excluir este clube?") }
    var clubDeleteBody: String {
        localized(
            "This permanently removes the club and its shared reading activity.",
            "Isso remove permanentemente o clube e sua atividade de leitura compartilhada."
        )
    }
    var clubDeleteUnavailable: String {
        localized(
            "Deletion is not available for this club yet. Finish the required club changes first.",
            "A exclusão ainda não está disponível para este clube. Conclua as mudanças necessárias primeiro."
        )
    }
    var clubDeleteFailed: String {
        localized("This club could not be deleted. Review the club requirements and try again.", "Não foi possível excluir este clube. Revise os requisitos do clube e tente de novo.")
    }
    var clubMemberActions: String { localized("Member actions", "Ações do integrante") }
    var clubPromoteMember: String { localized("Promote to admin", "Promover a admin") }
    var clubDemoteMember: String { localized("Demote to member", "Rebaixar a integrante") }
    var clubMemberPromotedToast: String { localized("Now an admin", "Agora é admin") }
    var clubMemberDemotedToast: String { localized("Now a member", "Agora é integrante") }
    var clubMemberRemovedToast: String { localized("Member removed", "Integrante removido") }
    var clubRemoveMember: String { localized("Remove member", "Remover integrante") }
    var clubRemoveMemberTitle: String { localized("Remove this member?", "Remover este integrante?") }
    var clubRemoveMemberBody: String {
        localized("Their club reading activity will be removed from this club.", "A atividade de leitura deste integrante será removida deste clube.")
    }
    var clubBlockMember: String { localized("Block member", "Bloquear integrante") }
    var clubUnblockMember: String { localized("Unblock member", "Desbloquear integrante") }
    var clubBlockMemberTitle: String { localized("Block this member?", "Bloquear este integrante?") }
    var clubBlockMemberBody: String {
        localized(
            "They stay on the roster, but their club readings close and any invite they sent stops working. You can unblock them later.",
            "Continua na lista de integrantes, mas as leituras no clube são encerradas e os convites enviados param de funcionar. Você pode desbloquear depois."
        )
    }
    var clubMemberBlockedToast: String { localized("Member blocked", "Integrante bloqueado") }
    var clubMemberUnblockedToast: String { localized("Member unblocked", "Integrante desbloqueado") }
    var clubMemberActionFailed: String {
        localized("That member change could not be saved. Try again.", "Não foi possível salvar essa mudança de integrante. Tente de novo.")
    }
    var clubInviteAction: String { localized("Invite", "Convidar") }
}
