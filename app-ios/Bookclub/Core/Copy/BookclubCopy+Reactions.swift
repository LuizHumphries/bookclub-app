import Foundation
import SwiftUI

extension BookclubCopy {
    // MARK: Reactions

    var reactionsTitle: String { localized("Reactions", "Reações") }
    var clubReactionsTitle: String { reactionsTitle }
    var bookClubReactionsAction: String { localized("Club reactions", "Reações do clube") }
    var reactionsSeeAll: String { localized("See all", "Ver todas") }
    func reactionsSeeAllCount(_ count: Int) -> String {
        localized("See all · \(count)", "Ver todas · \(count)")
    }
    var reactionsAdd: String { localized("Add reaction", "Adicionar reação") }
    var reactionsComposerTitle: String { localized("Capture the moment", "Guarde o momento") }
    var reactionsAudienceStep: String { localized("Who can see this?", "Quem pode ver isso?") }
    var reactionsAudienceOnlyYou: String { localized("Only you", "Somente você") }
    var reactionsAudienceEveryone: String { localized("Everyone", "Todos") }
    var reactionsAudiencePersonalized: String { localized("Personalized", "Personalizado") }
    var reactionsAudiencePersonalizedBody: String {
        localized("Choose the clubs that have this book.", "Escolha os clubes que têm este livro.")
    }
    var reactionsAudienceEveryoneBody: String {
        localized("Visible in all of your clubs that have this book.", "Visível em todos os seus clubes que têm este livro.")
    }
    var reactionsAudienceOnlyYouBody: String {
        localized("Only you can see this reaction.", "Somente você pode ver esta reação.")
    }
    var reactionsAudienceNoEligibleClubs: String {
        localized("This book isn't in any eligible club yet.", "Este livro ainda não está em nenhum clube elegível.")
    }
    var reactionsAudienceUnavailable: String {
        localized("Unavailable for this book", "Indisponível para este livro")
    }
    var reactionsAudienceRetry: String { localized("Retry loading clubs", "Tentar carregar clubes") }
    var reactionsAudienceLoadFailed: String { localized("Your clubs couldn't load. You can still keep this reaction private.", "Seus clubes não carregaram. Você ainda pode manter esta reação privada.") }
    var reactionsPagesStep: String { localized("Where did this happen?", "Onde isso aconteceu?") }
    var reactionsSinglePage: String { localized("Single page", "Uma página") }
    var reactionsPageRange: String { localized("Page range", "Intervalo de páginas") }
    func reactionsPageRange(_ start: Int, _ end: Int) -> String {
        localized("Pages \(start)–\(end)", "Páginas \(start)–\(end)")
    }
    func reactionsPageBounds(_ count: Int) -> String {
        localized("Choose from pages 1–\(count).", "Escolha entre as páginas 1–\(count).")
    }
    var reactionsStartPage: String { localized("Start page", "Página inicial") }
    var reactionsEndPage: String { localized("End page", "Página final") }
    var reactionsComposeStep: String { localized("What did this moment make you feel?", "O que esse momento fez você sentir?") }
    var reactionsComposePlaceholder: String { localized("Write a reaction…", "Escreva uma reação…") }
    var reactionComposerEmojiLabel: String { localized("Add emoji", "Adicionar emoji") }
    func reactionComposerEmojiSelectedLabel(_ emoji: String) -> String {
        localized("Emoji: \(emoji). Change", "Emoji: \(emoji). Alterar")
    }
    var reactionComposerEmojiClear: String { localized("Remove emoji", "Remover emoji") }
    var reactionComposerEmojiPickerTitle: String { localized("Choose an emoji", "Escolha um emoji") }
    func reactionComposerCounter(count: Int) -> String {
        localized("\(count) of 200 characters", "\(count) de 200 caracteres")
    }
    var reactionsAddEmoji: String { localized("Add emoji", "Adicionar emoji") }
    var reactionsEmojiPlaceholder: String { localized("Emoji", "Emoji") }
    var reactionsReviewStep: String { localized("Review reaction", "Revisar reação") }
    var reactionsReviewPublish: String { localized("Publish reaction", "Publicar reação") }
    var reactionsContinue: String { localized("Continue", "Continuar") }
    var reactionsBack: String { localized("Back", "Voltar") }
    var reactionsEdit: String { localized("Edit", "Editar") }
    var reactionsEmojiContent: String { localized("Emoji reaction", "Reação com emoji") }
    var reactionsContentRestricted: String { localized("Content unavailable", "Conteúdo indisponível") }
    func reactionsPageReactionAccessibility(author: String, page: Int) -> String {
        localized("\(author), page \(page)", "\(author), página \(page)")
    }
    var reactionsChooseReaction: String { localized("Choose a reaction", "Escolha uma reação") }
    var reactionsWholeBookOption: String { localized("Whole book", "Livro inteiro") }
    var reactionsSpecificPage: String { localized("Specific page", "Página específica") }
    var reactionsReadingPass: String { localized("Reading pass", "Leitura") }
    func reactionsPass(_ number: Int) -> String { localized("Reading pass \(number)", "Leitura \(number)") }
    var reactionsNoReadingPass: String { localized("Start a reading to attach a page", "Comece uma leitura para vincular uma página") }
    var reactionsCommentaryPlaceholder: String { localized("Commentary (optional)", "Comentário (opcional)") }
    var reactionsAudience: String { localized("Who can see it", "Quem pode ver") }
    var reactionsSaved: String { localized("Reaction saved", "Reação salva") }
    var reactionsFirstSaved: String { localized("First reaction posted 🎉", "Primeira reação publicada 🎉") }
    var reactionsSaveFailed: String { localized("We couldn't save this reaction. Try again.", "Não foi possível salvar esta reação. Tente de novo.") }
    var reactionsPageInvalid: String { localized("Enter pages between 1 and the end of the book.", "Digite páginas entre 1 e o fim do livro.") }
    var reactionsYours: String { localized("Yours", "Suas") }
    var reactionsYou: String { localized("You", "Você") }
    var reactionsClub: String { localized("Club", "Clube") }
    var reactionsOpen: String { localized("Open reactions", "Abrir reações") }
    var reactionsOpenBody: String {
        localized("See your reactions, grouped by page.", "Veja suas reações, agrupadas por página.")
    }
    var reactionsCommentaryPresent: String { localized("Commentary included", "Com comentário") }
    var reactionsCommentaryAbsent: String { localized("No commentary", "Sem comentário") }
    func reactionsRowAccessibilityLabel(author: String, reaction: String, page: String) -> String {
        localized("\(author), \(reaction), \(page)", "\(author), \(reaction), \(page)")
    }
    var reactionsBookLoading: String { localized("Book", "Livro") }
    var reactionExcited: String { localized("Excited", "Empolgado") }
    var reactionMoved: String { localized("Moved", "Comovido") }
    var reactionSurprised: String { localized("Surprised", "Surpreso") }
    var reactionConfused: String { localized("Confused", "Confuso") }
    var reactionSad: String { localized("Sad", "Triste") }
    var reactionUnknown: String { localized("Reaction", "Reação") }
    var reactionsFilter: String { localized("Filter reactions", "Filtrar reações") }
    var reactionsFilterAll: String { localized("All", "Todas") }
    var reactionsFilterShared: String { localized("Shared", "Compartilhadas") }
    var reactionsFilterPrivate: String { localized("Private", "Privadas") }
    var reactionsSort: String { localized("Sort reactions", "Ordenar reações") }
    var reactionsBookOrder: String { localized("Book order", "Ordem do livro") }
    var reactionsLatestFirst: String { localized("Latest first", "Mais recentes") }
    var reactionsJumpToPage: String { localized("Jump to page", "Ir para a página") }
    var reactionsJump: String { localized("Jump", "Ir") }
    var reactionsPagePlaceholder: String { localized("Page number", "Número da página") }
    func reactionsJumpBody(_ total: Int) -> String {
        localized("Choose a page from 0 to \(total).", "Escolha uma página de 0 a \(total).")
    }
    func reactionsPage(_ page: Int) -> String {
        localized("Page \(page)", "Página \(page)")
    }
    var reactionsWholeBook: String { localized("Whole book", "Livro inteiro") }
    func reactionsCount(_ count: Int) -> String {
        let noun = count == 1
            ? localized("reaction", "reação")
            : localized("reactions", "reações")
        return "\(count) \(noun)"
    }
    func reactionsGroupAccessibility(_ count: Int, isExpanded: Bool) -> String {
        let state = isExpanded ? localized("expanded", "expandido") : localized("collapsed", "recolhido")
        return localized("\(reactionsCount(count)), \(state)", "\(reactionsCount(count)), \(state)")
    }
    func reactionsViewMore(_ count: Int) -> String {
        localized("View \(count) more", "Ver mais \(count)")
    }
    var reactionsEmptyTitle: String { localized("No reactions yet", "Ainda não há reações") }
    var reactionsYoursEmptyBody: String {
        localized("Reactions you save for this book will appear here.", "As reações que você salvar para este livro aparecerão aqui.")
    }
    var reactionsClubEmptyBody: String {
        localized("Reactions from this book will show up here.", "As reações deste livro vão aparecer aqui.")
    }
    var reactionsLoadFailed: String {
        localized("We couldn't load reactions. Try again.", "Não foi possível carregar as reações. Tente de novo.")
    }
    var reactionsLoading: String { localized("Loading reactions", "Carregando reações") }
    var reactionsChooseClub: String { localized("Choose a club", "Escolha um clube") }
    var reactionsChangePrivacy: String { localized("Change reaction privacy", "Alterar privacidade da reação") }
    var reactionsMoreActions: String { localized("More reaction actions", "Mais ações da reação") }
    var reactionsHide: String { localized("Hide from this club", "Ocultar deste clube") }
    var reactionsReport: String { localized("Report reaction", "Denunciar reação") }
    var reactionsDeleteAction: String { localized("Delete reaction", "Excluir reação") }
    var reactionsDeleteTitle: String { localized("Delete this reaction?", "Excluir esta reação?") }
    var reactionsDeleteBody: String {
        localized("Your commentary stays unless it is empty.", "Seu comentário permanece, a menos que esteja vazio.")
    }
    var reactionsPageReactionDeleteBody: String {
        localized(
            "This page reaction and its text or media will be removed.",
            "Esta reação de página e seu texto ou mídia serão removidos."
        )
    }
    var reactionsDeleted: String { localized("Reaction deleted", "Reação excluída") }
    var reactionsDeleteFailed: String {
        localized("We couldn't delete this reaction. Try again.", "Não foi possível excluir esta reação. Tente de novo.")
    }
    var reactionsHidden: String { localized("Reaction hidden from this club", "Reação ocultada deste clube") }
    var reactionsHideFailed: String {
        localized("We couldn't hide this reaction. Try again.", "Não foi possível ocultar esta reação. Tente de novo.")
    }
    var reactionsPrivacySaved: String { localized("Reaction privacy saved", "Privacidade da reação salva") }
    var reactionsPrivacySaveFailed: String {
        localized("Couldn't save reaction privacy", "Não foi possível salvar a privacidade da reação")
    }
    func reactionsNoPage(_ page: Int) -> String {
        localized("No reactions on page \(page)", "Nenhuma reação na página \(page)")
    }
    var reactionsShowAll: String { localized("Show all reactions", "Mostrar todas as reações") }

    // MARK: Club reactions

    // MARK: Club join feedback

    func clubJoinedToast(_ clubName: String) -> String {
        localized(
            "You're in — welcome to \(clubName)",
            "Você entrou — boas-vindas a \(clubName)"
        )
    }

    var reactionsAudienceTitle: String { localized("Who can see this?", "Quem pode ver?") }
    var reactionsAudienceAllClubs: String { localized("All clubs", "Todos os clubes") }
    var reactionsAudiencePrivate: String { localized("Everything private", "Tudo privado") }
    var reactionsAudiencePerClub: String { localized("Per club", "Por clube") }
    var reactionsAudienceLoading: String { localized("Loading clubs…", "Carregando clubes…") }
    var reactionsAudienceNoClubs: String {
        localized(
            "No eligible clubs for this book yet.",
            "Ainda não há clubes elegíveis para este livro."
        )
    }
}
