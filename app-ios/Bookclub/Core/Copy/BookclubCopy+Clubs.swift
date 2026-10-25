import Foundation
import SwiftUI

extension BookclubCopy {
    // MARK: Clubs
    //
    // A club is created or joined with an invite. There is no directory to browse and
    // no public search — never offer one.

    var clubsTitle: String { localized("Clubs", "Clubes") }
    var clubsCreateAction: String { localized("Create a club", "Criar clube") }
    var clubLimitSheetTitle: String { localized("Club capacity reached", "Limite de clubes atingido") }
    var clubLimitSheetBody: String { localized("You can't create or join another club right now.", "Você não pode criar ou entrar em outro clube agora.") }
    func clubLimitSheetBody(maxOpenOwnedClubs: Int, maxTotalMemberships: Int) -> String {
        localized("You can own up to \(maxOpenOwnedClubs) open clubs and belong to up to \(maxTotalMemberships) clubs in total.", "Você pode ter até \(maxOpenOwnedClubs) clubes abertos e participar de até \(maxTotalMemberships) clubes no total.")
    }
    var clubLimitSheetTiming: String { localized("Refresh to see your current access before trying again.", "Atualize para ver seu acesso atual antes de tentar de novo.") }
    var clubLimitSheetCTA: String { localized("Got it", "Entendi") }
    var clubLimitSheetTag: String { localized("Current capacity", "Capacidade atual") }
    var clubCreateTitle: String { localized("Create a club", "Criar clube") }
    var clubCreateSubtitle: String {
        localized(
            "Choose a name now. You can add the book and invite people next.",
            "Escolha um nome agora. Depois você adiciona o livro e convida as pessoas."
        )
    }
    var clubNameLabel: String { localized("Club name", "Nome do clube") }
    var clubNamePlaceholder: String { localized("Thursday readers", "Leitores de quinta") }
    var clubDescriptionLabel: String { localized("Description", "Descrição") }
    var clubDescriptionPlaceholder: String {
        localized("What are you reading together?", "O que vocês vão ler juntos?")
    }
    var clubCreateSubmit: String { localized("Create club", "Criar clube") }
    var clubRulesTitle: String { localized("Club rules", "Regras do clube") }
    var clubRulesInfoTitle: String { localized("How club rules work", "Como funcionam as regras") }
    var clubRulesInfoIntro: String {
        localized(
            "These choices shape shared progress. They never change your personal reading history.",
            "Estas escolhas definem o progresso compartilhado. Elas nunca mudam seu histórico pessoal."
        )
    }
    var clubRulesSubtitle: String {
        localized(
            "Set the reading mode, pace, late joining, and past-reading rules for this club.",
            "Defina o modo de leitura, o ritmo, a entrada tardia e as regras para leituras anteriores."
        )
    }
    var clubRuleModeInfoBody: String {
        localized(
            "Choose how members pick their next club book.",
            "Escolha como as pessoas escolhem o próximo livro do clube."
        )
    }
    var clubRuleModeFreeInfo: String {
        localized(
            "Free Choice: members can start a club book whenever they choose.",
            "Escolha livre: cada pessoa pode começar um livro do clube quando quiser."
        )
    }
    var clubRuleModeFreeInfoLabel: String { localized("Free Choice", "Escolha livre") }
    var clubRuleModeFreeInfoExplanation: String {
        localized(
            "Members can start a club book whenever they choose.",
            "Cada pessoa pode começar um livro do clube quando quiser."
        )
    }
    var clubRuleModeSharedInfo: String {
        localized(
            "Shared Reading: the club reads one selected book at a time, with a shared deadline.",
            "Leitura compartilhada: o clube lê um livro escolhido por vez, com um prazo compartilhado."
        )
    }
    var clubRuleModeSharedInfoLabel: String { localized("Shared Reading", "Leitura compartilhada") }
    var clubRuleModeSharedInfoExplanation: String {
        localized(
            "The club reads one selected book at a time, with a shared deadline.",
            "O clube lê um livro escolhido por vez, com um prazo compartilhado."
        )
    }
    var clubRuleDurationInfoBody: String {
        localized(
            "Set the default number of days for new shared rounds. The deadline is a target; a manager ends or extends the round.",
            "Defina a duração padrão das novas rodadas compartilhadas. O prazo é uma meta; uma pessoa gestora encerra ou estende a rodada."
        )
    }
    var clubRuleDurationInfoDetail: String {
        localized(
            "Choose from 1 to 365 days.",
            "Escolha de 1 a 365 dias."
        )
    }
    var clubRuleLateJoinInfoBody: String {
        localized(
            "Choose what happens when someone joins after a shared round has started.",
            "Escolha o que acontece quando alguém entra depois do início de uma rodada compartilhada."
        )
    }
    var clubRuleLateJoinCurrentInfo: String {
        localized(
            "Join current lets a member join the active round before its shared deadline and keep that same deadline.",
            "Entrar na atual permite participar da rodada ativa antes do prazo compartilhado e manter esse mesmo prazo."
        )
    }
    var clubRuleLateJoinCurrentInfoLabel: String { localized("Join current", "Entrar na atual") }
    var clubRuleLateJoinCurrentInfoExplanation: String {
        localized(
            "A member can join the active round before its shared deadline and keep that same deadline.",
            "A pessoa pode entrar na rodada ativa antes do prazo compartilhado e manter esse mesmo prazo."
        )
    }
    var clubRuleLateJoinNextInfo: String {
        localized(
            "Wait for next keeps a late member for the following round.",
            "Aguardar próxima deixa a entrada para a rodada seguinte."
        )
    }
    var clubRuleLateJoinNextInfoLabel: String { localized("Wait for next", "Aguardar próxima") }
    var clubRuleLateJoinNextInfoExplanation: String {
        localized(
            "A late member waits for the following round.",
            "A entrada tardia fica para a rodada seguinte."
        )
    }
    var clubRuleImportLabel: String { localized("Allow past reading imports?", "Permitir importar leituras anteriores?") }
    var clubRuleImportAllowed: String { localized("Yes, allow imports", "Sim, permitir importações") }
    var clubRuleImportNotAllowed: String { localized("No, start new only", "Não, apenas começar novas") }
    var clubRuleImportInfoTitle: String { localized("Past reading imports", "Importação de leituras anteriores") }
    var clubRuleImportInfoBody: String {
        localized(
            "Choose whether members can bring an existing reading into the club. New readings are always available.",
            "Escolha se as pessoas podem trazer uma leitura existente para o clube. Leituras novas continuam disponíveis."
        )
    }
    var clubRuleImportAllowedInfoLabel: String { localized("Imports allowed", "Importações permitidas") }
    var clubRuleImportAllowedInfoExplanation: String {
        localized(
            "Members can select an existing reading when they join a club book. The complete record counts, including progress already made.",
            "As pessoas podem selecionar uma leitura existente ao entrar em um livro do clube. O registro completo conta, incluindo o progresso já feito."
        )
    }
    var clubRuleImportNotAllowedInfoLabel: String { localized("Imports not allowed", "Importações não permitidas") }
    var clubRuleImportNotAllowedInfoExplanation: String {
        localized(
            "Members must start a new reading when they join a club book. Existing personal reading records stay unchanged.",
            "As pessoas precisam começar uma nova leitura ao entrar em um livro do clube. Os registros pessoais existentes não mudam."
        )
    }
    var clubRulesSaveFailed: String {
        localized(
            "The club was created, but its rules could not be saved. Try again from the club.",
            "O clube foi criado, mas não foi possível salvar as regras do clube. Tente de novo no clube."
        )
    }
    var clubCreateFailed: String {
        localized(
            "We couldn't create the club. Check your connection and try again.",
            "Não foi possível criar o clube. Confira sua conexão e tente de novo."
        )
    }
    var clubLoadFailed: String {
        localized(
            "We couldn't load this club. Try again.",
            "Não foi possível carregar este clube. Tente de novo."
        )
    }
    var clubLoadFailedTitle: String {
        localized("This club didn't load", "Este clube não carregou")
    }
    var clubsLoadFailed: String {
        localized("Your clubs didn't load. Try again.", "Seus clubes não carregaram. Tente de novo.")
    }
    var clubRetry: String { localized("Try again", "Tentar de novo") }
    var clubOpen: String { localized("Open", "Aberto") }
    var clubClosed: String { localized("Closed", "Fechado") }
    var clubStateUnavailable: String { localized("State unavailable", "Estado indisponível") }
    var clubCloseAction: String { localized("Close club", "Fechar clube") }
    var clubReopenAction: String { localized("Reopen club", "Reabrir clube") }
    func clubReopenTitle(_ name: String) -> String {
        localized("Reopen \(name)?", "Reabrir \(name)?")
    }
    func clubReopenBody(_ name: String) -> String {
        localized(
            "\(name) will become active again. New invitations, books, and club readings can be created. Existing ClubReadings, progress, and outcomes remain available.",
            "\(name) ficará ativo novamente. Novos convites, livros e leituras do clube poderão ser criados. As ClubReadings existentes, o progresso e os resultados continuam disponíveis."
        )
    }
    func clubCloseTitle(_ name: String) -> String {
        localized("Close \(name)?", "Fechar \(name)?")
    }
    func clubCloseBody(_ name: String) -> String {
        localized(
            "\(name) will become read-only. You won't be able to create new invitations, ClubBooks, or ClubReadings. Existing ClubReadings stay connected to their personal readings, so Club progress and outcomes remain available while the club is closed and after it reopens. Personal notes and ratings stay unchanged.",
            "\(name) ficará somente leitura. Você não poderá criar novos convites, ClubBooks ou ClubReadings. As ClubReadings existentes continuam vinculadas às leituras pessoais; o progresso e os resultados do clube permanecem disponíveis enquanto ele estiver fechado e depois de reaberto. Notas e avaliações pessoais não mudam."
        )
    }
    var clubClosedNotice: String {
        localized(
            "This club is read-only. You can still view its books, readings, members, notes, and ratings.",
            "Este clube é somente leitura. Você ainda pode ver seus livros, leituras, integrantes, notas e avaliações."
        )
    }
    var clubUnknownStateNotice: String {
        localized(
            "This club's state is unavailable, so changes are temporarily disabled. You can still read its content.",
            "O estado deste clube está indisponível, então as alterações estão temporariamente desativadas. Você ainda pode ler o conteúdo."
        )
    }
    var clubLifecycleClosing: String { localized("Closing club", "Fechando clube") }
    var clubLifecycleReopening: String { localized("Reopening club", "Reabrindo clube") }
    var clubLifecycleRefreshing: String { localized("Refreshing club", "Atualizando clube") }
    var clubCloseSuccess: String { localized("Club closed", "Clube fechado") }
    var clubReopenSuccess: String { localized("Club reopened", "Clube reaberto") }
    var clubLifecycleRetry: String { localized("Try again", "Tentar de novo") }
    var clubLifecycleRefresh: String { localized("Refresh club", "Atualizar clube") }
    var clubLifecycleRefreshFailed: String {
        localized(
            "The club was updated, but its content could not refresh. Try again.",
            "O clube foi atualizado, mas o conteúdo não pôde ser atualizado. Tente de novo."
        )
    }
    var clubLifecycleConnectivityFailed: String {
        localized(
            "We couldn't reach the club. Try again to continue.",
            "Não foi possível acessar o clube. Tente de novo para continuar."
        )
    }
    var clubLifecycleAccessChanged: String {
        localized(
            "Your access to this club changed. The available actions were updated.",
            "Seu acesso a este clube mudou. As ações disponíveis foram atualizadas."
        )
    }
    var clubLifecycleNotFound: String {
        localized(
            "This club is no longer available.",
            "Este clube não está mais disponível."
        )
    }
    var clubLifecycleFailed: String {
        localized(
            "This club could not be updated. Refresh and try again.",
            "Não foi possível atualizar este clube. Atualize e tente de novo."
        )
    }
    var clubLeaveAction: String {
        localized("Leave club", "Sair do clube")
    }
    func clubLeaveAccessibility(_ name: String) -> String {
        localized("Leave \(name)", "Sair de \(name)")
    }
    func clubLeaveTitle(_ name: String) -> String {
        localized("Leave \(name)?", "Sair de \(name)?")
    }
    func clubLeaveBody(_ name: String) -> String {
        localized(
            "Leaving \(name) permanently removes your membership and ends your access to this private Club.",
            "Sair de \(name) remove permanentemente sua participação e encerra seu acesso a este clube privado."
        )
    }
    func clubLeaveFacts(_ name: String) -> [String] {
        [
            localized(
                "Your membership in \(name) is removed permanently.",
                "Sua participação em \(name) será removida permanentemente."
            ),
            localized(
                "ClubReading participation and Club history for this membership are deleted.",
                "A participação em ClubReadings e o histórico do clube desta participação serão apagados."
            ),
            localized(
                "Your personal books, progress, notes, and ratings stay in your library.",
                "Seus livros, progresso, notas e avaliações pessoais continuam na sua biblioteca."
            ),
            localized(
                "Access to this private Club ends immediately.",
                "Seu acesso a este clube privado termina imediatamente."
            ),
            localized(
                "Rejoining requires another invitation and does not restore this Club history.",
                "Para voltar, você precisará de outro convite, e este histórico do clube não será restaurado."
            )
        ]
    }
    var clubLeaveProgress: String {
        localized("Leaving club", "Saindo do clube")
    }
    var clubLeaveConverging: String {
        localized("Checking club access", "Conferindo acesso ao clube")
    }
    var clubLeaveRefreshing: String {
        localized("Refreshing club", "Atualizando clube")
    }
    var clubLeaveRetry: String { localized("Try again", "Tentar de novo") }
    var clubLeaveSuccess: String {
        localized("You left the club.", "Você saiu do clube.")
    }
    var clubLeaveConverged: String {
        localized("You left the club. Your clubs were refreshed.", "Você saiu do clube. Seus clubes foram atualizados.")
    }
    var clubLeaveRefreshFailed: String {
        localized(
            "You left the club, but your clubs could not refresh. Try again.",
            "Você saiu do clube, mas seus clubes não puderam ser atualizados. Tente de novo."
        )
    }
    var clubLeaveConnectivityFailed: String {
        localized(
            "We couldn't confirm that you left. Try again with the same request or cancel.",
            "Não foi possível confirmar sua saída. Tente de novo com a mesma solicitação ou cancele."
        )
    }
    var clubLeaveConvergenceRetry: String {
        localized(
            "We couldn't confirm your club access. Refresh and try again.",
            "Não foi possível confirmar seu acesso ao clube. Atualize e tente de novo."
        )
    }
    var clubLeaveStillPresent: String {
        localized(
            "This club is still in your list. Your membership was not removed locally. Refresh and try again.",
            "Este clube ainda está na sua lista. Sua participação não foi removida localmente. Atualize e tente de novo."
        )
    }
    var clubLeaveOwnerRequired: String {
        localized(
            "Transfer ownership before leaving this club.",
            "Transfira a propriedade antes de sair deste clube."
        )
    }
    var clubLeaveAccessChanged: String {
        localized(
            "Your club access changed. The available actions were updated.",
            "Seu acesso ao clube mudou. As ações disponíveis foram atualizadas."
        )
    }
    var clubLeaveIdempotencyFailed: String {
        localized(
            "This leave request was already used. Refresh the club or cancel.",
            "Esta solicitação de saída já foi usada. Atualize o clube ou cancele."
        )
    }
    func clubLeaveUnknownFailure(_ code: String) -> String {
        localized(
            "We couldn't leave this club safely. Refresh and try again.",
            "Não foi possível sair deste clube com segurança. Atualize e tente de novo."
        )
    }
    var clubMembersTitle: String { localized("Members", "Integrantes") }
    var clubNoMembers: String { localized("No members yet.", "Nenhum integrante ainda.") }
    var clubMemberFallback: String { localized("Bookclub member", "Integrante do clube") }
    var clubRestrictedFallback: String { localized("Club unavailable", "Clube indisponível") }
    var clubRestrictedNotice: String {
        localized("Some club details are unavailable.", "Alguns detalhes do clube estão indisponíveis.")
    }
    var clubMemberRestrictedFallback: String { localized("Member unavailable", "Integrante indisponível") }
    var clubMemberRestrictedNotice: String {
        localized("This member's profile is unavailable.", "O perfil deste integrante está indisponível.")
    }
}
