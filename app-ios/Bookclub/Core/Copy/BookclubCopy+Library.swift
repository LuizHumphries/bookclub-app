import Foundation
import SwiftUI

extension BookclubCopy {
    // MARK: Library

    var libraryTitle: String { localized("Library", "Biblioteca") }
    var libraryGridView: String { localized("Grid view", "Visualização em grade") }
    var libraryListView: String { localized("List view", "Visualização em lista") }
    var libraryFilterReading: String { localized("Reading", "Lendo") }
    var libraryFilterPaused: String { localized("Paused", "Pausados") }
    var libraryFilterOnTheGo: String { localized("On the go", "Em andamento") }
    var libraryFilterWantToRead: String { localized("Want to read", "Quero ler") }
    var libraryFilterFinished: String { localized("Finished", "Concluídos") }
    var libraryFilterAll: String { localized("All", "Todos") }
    var librarySortLabel: String { localized("Sort", "Ordenar") }
    var libraryQueryFilterLabel: String { localized("Filter", "Filtrar") }
    func libraryQueryFilterActive(_ count: Int) -> String {
        localized("Filters (\(count))", "Filtros (\(count))")
    }
    var selectedOption: String { localized("Selected", "Selecionado") }
    var unselectedOption: String { localized("Not selected", "Não selecionado") }
    var librarySortLatestActivity: String { localized("Latest activity", "Atividade recente") }
    var librarySortDateAdded: String { localized("Date added", "Adicionado em") }
    var librarySortTitleAZ: String { localized("Title A–Z", "Título A–Z") }
    var librarySortTitleZA: String { localized("Title Z–A", "Título Z–A") }
    var libraryGenreLabel: String { localized("Genre", "Gênero") }
    var libraryGenreAll: String { localized("All genres", "Todos os gêneros") }
    var libraryGenreUnknown: String { localized("Unknown", "Sem categoria") }
    var libraryDateLabel: String { localized("Date", "Data") }
    var libraryDateAll: String { localized("All dates", "Todas as datas") }
    var libraryDateYear: String { localized("Year", "Ano") }
    var libraryDateCustom: String { localized("Custom range", "Período personalizado") }
    var libraryDateStart: String { localized("Start", "Início") }
    var libraryDateEnd: String { localized("End", "Fim") }
    var libraryDateApply: String { localized("Apply", "Aplicar") }
    var libraryDateInvalid: String { localized("Choose an end date on or after the start date.", "Escolha um fim igual ou posterior ao início.") }
    var libraryCancel: String { localized("Cancel", "Cancelar") }
    var libraryEmptyTitle: String {
        localized("Your library is empty", "Sua biblioteca está vazia")
    }
    var libraryLoadFailedTitle: String {
        localized("Library unavailable", "Biblioteca indisponível")
    }
    var libraryEmptyBody: String {
        localized(
            "Every book you add lands here, with the page you're on and the notes you took.",
            "Todo livro que você adiciona fica aqui, com a página atual e as suas anotações."
        )
    }
    var libraryReadingEmptyTitle: String {
        localized("Your next chapter is waiting", "Seu próximo capítulo está esperando")
    }
    var libraryPausedEmptyTitle: String {
        localized("Nothing is on hold", "Nada está em espera")
    }
    var libraryOnTheGoEmptyTitle: String {
        localized("Nothing in progress", "Nada em andamento")
    }
    var libraryWantToReadEmptyTitle: String {
        localized("Make room for a maybe", "Abra espaço para um talvez")
    }
    var libraryFinishedEmptyTitle: String {
        localized("The finished pages will land here", "As páginas concluídas vão ficar aqui")
    }
    var libraryFilterEmptyBody: String {
        localized(
            "Search by title or author to add a book. When it belongs here, it will appear in this view.",
            "Busque por título ou autor para adicionar um livro. Quando ele combinar com esta visão, aparecerá aqui."
        )
    }
    var libraryFilterSearchAction: String {
        localized("Search for a book", "Buscar um livro")
    }
    var libraryQueryEmptyTitle: String {
        localized("No books match these filters", "Nenhum livro combina com estes filtros")
    }
    var libraryQueryEmptyBody: String {
        localized(
            "Try clearing the genre or date filters to see more of your library.",
            "Limpe os filtros de gênero ou data para ver mais da sua biblioteca."
        )
    }
    var libraryQueryClearFilters: String {
        localized("Clear filters", "Limpar filtros")
    }
    var libraryFinishedBadge: String { localized("Finished", "Concluído") }
    var libraryLoadFailed: String {
        localized(
            "Your library didn't load. Pull to try again.",
            "Sua biblioteca não carregou. Puxe para tentar de novo."
        )
    }
    var libraryRetry: String { localized("Try again", "Tentar de novo") }
    var homeLoading: String { localized("Loading your reading", "Carregando suas leituras") }
    var libraryLoading: String { localized("Loading library", "Carregando biblioteca") }
    var clubsLoading: String { localized("Loading clubs", "Carregando clubes") }
    var clubLoading: String { localized("Loading club", "Carregando clube") }

    // MARK: Library categories
    //
    // Google Books returns `volumeInfo.categories` as English BISAC subject paths —
    // "Juvenile Fiction / Fantasy & Magic" — and no request parameter localizes them:
    // `langRestrict` only decides which volumes come back, never the language of the
    // subject they are tagged with. So the vocabulary is authored here, one term per
    // member, and a path is localized term by term rather than enumerating every
    // combination the API can assemble. A term that is not in this list is shown
    // exactly as it arrived, so an unmapped subject is never hidden or renamed.
    //
    // A member name is `libraryCategory` plus its English term in Pascal case with the
    // punctuation dropped, which is also how Android derives the catalog key straight
    // from the raw API string. Renaming one silently unlocalizes it there.

    var libraryCategoryFiction: String { localized("Fiction", "Ficção") }
    var libraryCategoryNonfiction: String { localized("Nonfiction", "Não ficção") }
    var libraryCategoryJuvenileFiction: String { localized("Juvenile Fiction", "Ficção infantojuvenil") }
    var libraryCategoryJuvenileNonfiction: String { localized("Juvenile Nonfiction", "Não ficção infantojuvenil") }
    var libraryCategoryYoungAdultFiction: String { localized("Young Adult Fiction", "Ficção jovem adulto") }
    var libraryCategoryYoungAdultNonfiction: String { localized("Young Adult Nonfiction", "Não ficção jovem adulto") }
    var libraryCategoryGeneral: String { localized("General", "Geral") }
    var libraryCategoryBiographyAutobiography: String { localized("Biography & Autobiography", "Biografia e autobiografia") }
    var libraryCategoryHistory: String { localized("History", "História") }
    var libraryCategoryBusinessEconomics: String { localized("Business & Economics", "Negócios e economia") }
    var libraryCategoryComputers: String { localized("Computers", "Computação") }
    var libraryCategoryScience: String { localized("Science", "Ciência") }
    var libraryCategorySocialScience: String { localized("Social Science", "Ciências sociais") }
    var libraryCategoryPhilosophy: String { localized("Philosophy", "Filosofia") }
    var libraryCategoryPsychology: String { localized("Psychology", "Psicologia") }
    var libraryCategoryReligion: String { localized("Religion", "Religião") }
    var libraryCategorySelfHelp: String { localized("Self-Help", "Autoajuda") }
    var libraryCategoryHealthFitness: String { localized("Health & Fitness", "Saúde e bem-estar") }
    var libraryCategoryBodyMindSpirit: String { localized("Body, Mind & Spirit", "Corpo, mente e espírito") }
    var libraryCategoryPoetry: String { localized("Poetry", "Poesia") }
    var libraryCategoryDrama: String { localized("Drama", "Teatro") }
    var libraryCategoryLiteraryCriticism: String { localized("Literary Criticism", "Crítica literária") }
    var libraryCategoryLiteraryCollections: String { localized("Literary Collections", "Coletâneas literárias") }
    var libraryCategoryComicsGraphicNovels: String { localized("Comics & Graphic Novels", "Quadrinhos e graphic novels") }
    var libraryCategoryCooking: String { localized("Cooking", "Culinária") }
    var libraryCategoryTravel: String { localized("Travel", "Viagem") }
    var libraryCategoryArt: String { localized("Art", "Arte") }
    var libraryCategoryPhotography: String { localized("Photography", "Fotografia") }
    var libraryCategoryMusic: String { localized("Music", "Música") }
    var libraryCategoryPerformingArts: String { localized("Performing Arts", "Artes cênicas") }
    var libraryCategorySportsRecreation: String { localized("Sports & Recreation", "Esportes e lazer") }
    var libraryCategoryEducation: String { localized("Education", "Educação") }
    var libraryCategoryFamilyRelationships: String { localized("Family & Relationships", "Família e relacionamentos") }
    var libraryCategoryPoliticalScience: String { localized("Political Science", "Ciência política") }
    var libraryCategoryLaw: String { localized("Law", "Direito") }
    var libraryCategoryMedical: String { localized("Medical", "Medicina") }
    var libraryCategoryMathematics: String { localized("Mathematics", "Matemática") }
    var libraryCategoryTechnologyEngineering: String { localized("Technology & Engineering", "Tecnologia e engenharia") }
    var libraryCategoryNature: String { localized("Nature", "Natureza") }
    var libraryCategoryPets: String { localized("Pets", "Animais de estimação") }
    var libraryCategoryGardening: String { localized("Gardening", "Jardinagem") }
    var libraryCategoryCraftsHobbies: String { localized("Crafts & Hobbies", "Artesanato e hobbies") }
    var libraryCategoryHouseHome: String { localized("House & Home", "Casa e decoração") }
    var libraryCategoryAntiquesCollectibles: String { localized("Antiques & Collectibles", "Antiguidades e colecionáveis") }
    var libraryCategoryArchitecture: String { localized("Architecture", "Arquitetura") }
    var libraryCategoryDesign: String { localized("Design", "Design") }
    var libraryCategoryGamesActivities: String { localized("Games & Activities", "Jogos e atividades") }
    var libraryCategoryHumor: String { localized("Humor", "Humor") }
    var libraryCategoryLanguageArtsDisciplines: String { localized("Language Arts & Disciplines", "Linguagem e linguística") }
    var libraryCategoryForeignLanguageStudy: String { localized("Foreign Language Study", "Estudo de idiomas") }
    var libraryCategoryReference: String { localized("Reference", "Referência") }
    var libraryCategoryStudyAids: String { localized("Study Aids", "Material de estudo") }
    var libraryCategoryTransportation: String { localized("Transportation", "Transportes") }
    var libraryCategoryTrueCrime: String { localized("True Crime", "Crime real") }
    var libraryCategoryBibles: String { localized("Bibles", "Bíblias") }
    var libraryCategoryFantasy: String { localized("Fantasy", "Fantasia") }
    var libraryCategoryFantasyMagic: String { localized("Fantasy & Magic", "Fantasia e magia") }
    var libraryCategoryMagic: String { localized("Magic", "Magia") }
    var libraryCategoryScienceFiction: String { localized("Science Fiction", "Ficção científica") }
    var libraryCategoryMysteryDetective: String { localized("Mystery & Detective", "Mistério e policial") }
    var libraryCategoryThrillers: String { localized("Thrillers", "Thrillers") }
    var libraryCategorySuspense: String { localized("Suspense", "Suspense") }
    var libraryCategoryHorror: String { localized("Horror", "Terror") }
    var libraryCategoryRomance: String { localized("Romance", "Romance") }
    var libraryCategoryHistorical: String { localized("Historical", "Histórico") }
    var libraryCategoryActionAdventure: String { localized("Action & Adventure", "Ação e aventura") }
    var libraryCategoryAdventure: String { localized("Adventure", "Aventura") }
    var libraryCategoryClassics: String { localized("Classics", "Clássicos") }
    var libraryCategoryShortStories: String { localized("Short Stories", "Contos") }
    var libraryCategoryComingOfAge: String { localized("Coming of Age", "Amadurecimento") }
    var libraryCategoryDystopian: String { localized("Dystopian", "Distopia") }
    var libraryCategoryEpic: String { localized("Epic", "Épico") }
    var libraryCategoryContemporary: String { localized("Contemporary", "Contemporâneo") }
    var libraryCategoryParanormal: String { localized("Paranormal", "Paranormal") }
    var libraryCategorySuperhero: String { localized("Superhero", "Super-heróis") }
    var libraryCategoryManga: String { localized("Manga", "Mangá") }
    var libraryCategoryGraphicNovels: String { localized("Graphic Novels", "Graphic novels") }
    var libraryCategoryFriendship: String { localized("Friendship", "Amizade") }
    var libraryCategoryFamily: String { localized("Family", "Família") }
    var libraryCategoryAnimals: String { localized("Animals", "Animais") }
    var libraryCategoryMythology: String { localized("Mythology", "Mitologia") }
    var libraryCategoryLegendsMythsFables: String { localized("Legends, Myths, Fables", "Lendas, mitos e fábulas") }
    var libraryCategoryFairyTalesFolklore: String { localized("Fairy Tales & Folklore", "Contos de fadas e folclore") }
    var libraryCategorySchoolEducation: String { localized("School & Education", "Escola e educação") }
    var libraryCategorySocialThemes: String { localized("Social Themes", "Temas sociais") }
    var libraryCategoryEspionage: String { localized("Espionage", "Espionagem") }
    var libraryCategoryWarMilitary: String { localized("War & Military", "Guerra e militar") }
    var libraryCategoryWesterns: String { localized("Westerns", "Faroeste") }
    var libraryCategorySports: String { localized("Sports", "Esportes") }
    var libraryCategoryReligious: String { localized("Religious", "Religioso") }
    var libraryCategoryHumorousStories: String { localized("Humorous Stories", "Histórias de humor") }
    var libraryCategoryEssays: String { localized("Essays", "Ensaios") }
    var libraryCategoryAnthologies: String { localized("Anthologies", "Antologias") }
    var libraryCategoryDiariesJournals: String { localized("Diaries & Journals", "Diários") }
    var libraryCategoryLetters: String { localized("Letters", "Cartas") }
    var libraryCategoryBooksReading: String { localized("Books & Reading", "Livros e leitura") }

    /// One localized subject path. Terms keep the API's `/` separator, so a reader still
    /// sees where a genre sits inside its subject.
    func libraryCategoryLabel(for category: String) -> String {
        let terms = category
            .split(separator: "/", omittingEmptySubsequences: true)
            .map { segment -> String in
                let term = segment.trimmingCharacters(in: .whitespacesAndNewlines)
                return libraryCategoryTerm(term) ?? term
            }
            .filter { !$0.isEmpty }

        guard !terms.isEmpty else { return category }
        return terms.joined(separator: " / ")
    }

    /// Reads the members above and authors no copy of its own, so the generated copy
    /// catalog gains the terms and nothing else.
    private func libraryCategoryTerm(_ term: String) -> String? {
        switch term.lowercased().split(whereSeparator: { $0.isWhitespace }).joined(separator: " ") {
        case "fiction": return libraryCategoryFiction
        case "nonfiction": return libraryCategoryNonfiction
        case "juvenile fiction": return libraryCategoryJuvenileFiction
        case "juvenile nonfiction": return libraryCategoryJuvenileNonfiction
        case "young adult fiction": return libraryCategoryYoungAdultFiction
        case "young adult nonfiction": return libraryCategoryYoungAdultNonfiction
        case "general": return libraryCategoryGeneral
        case "biography & autobiography": return libraryCategoryBiographyAutobiography
        case "history": return libraryCategoryHistory
        case "business & economics": return libraryCategoryBusinessEconomics
        case "computers": return libraryCategoryComputers
        case "science": return libraryCategoryScience
        case "social science": return libraryCategorySocialScience
        case "philosophy": return libraryCategoryPhilosophy
        case "psychology": return libraryCategoryPsychology
        case "religion": return libraryCategoryReligion
        case "self-help": return libraryCategorySelfHelp
        case "health & fitness": return libraryCategoryHealthFitness
        case "body, mind & spirit": return libraryCategoryBodyMindSpirit
        case "poetry": return libraryCategoryPoetry
        case "drama": return libraryCategoryDrama
        case "literary criticism": return libraryCategoryLiteraryCriticism
        case "literary collections": return libraryCategoryLiteraryCollections
        case "comics & graphic novels": return libraryCategoryComicsGraphicNovels
        case "cooking": return libraryCategoryCooking
        case "travel": return libraryCategoryTravel
        case "art": return libraryCategoryArt
        case "photography": return libraryCategoryPhotography
        case "music": return libraryCategoryMusic
        case "performing arts": return libraryCategoryPerformingArts
        case "sports & recreation": return libraryCategorySportsRecreation
        case "education": return libraryCategoryEducation
        case "family & relationships": return libraryCategoryFamilyRelationships
        case "political science": return libraryCategoryPoliticalScience
        case "law": return libraryCategoryLaw
        case "medical": return libraryCategoryMedical
        case "mathematics": return libraryCategoryMathematics
        case "technology & engineering": return libraryCategoryTechnologyEngineering
        case "nature": return libraryCategoryNature
        case "pets": return libraryCategoryPets
        case "gardening": return libraryCategoryGardening
        case "crafts & hobbies": return libraryCategoryCraftsHobbies
        case "house & home": return libraryCategoryHouseHome
        case "antiques & collectibles": return libraryCategoryAntiquesCollectibles
        case "architecture": return libraryCategoryArchitecture
        case "design": return libraryCategoryDesign
        case "games & activities": return libraryCategoryGamesActivities
        case "humor": return libraryCategoryHumor
        case "language arts & disciplines": return libraryCategoryLanguageArtsDisciplines
        case "foreign language study": return libraryCategoryForeignLanguageStudy
        case "reference": return libraryCategoryReference
        case "study aids": return libraryCategoryStudyAids
        case "transportation": return libraryCategoryTransportation
        case "true crime": return libraryCategoryTrueCrime
        case "bibles": return libraryCategoryBibles
        case "fantasy": return libraryCategoryFantasy
        case "fantasy & magic": return libraryCategoryFantasyMagic
        case "magic": return libraryCategoryMagic
        case "science fiction": return libraryCategoryScienceFiction
        case "mystery & detective": return libraryCategoryMysteryDetective
        case "thrillers": return libraryCategoryThrillers
        case "suspense": return libraryCategorySuspense
        case "horror": return libraryCategoryHorror
        case "romance": return libraryCategoryRomance
        case "historical": return libraryCategoryHistorical
        case "action & adventure": return libraryCategoryActionAdventure
        case "adventure": return libraryCategoryAdventure
        case "classics": return libraryCategoryClassics
        case "short stories": return libraryCategoryShortStories
        case "coming of age": return libraryCategoryComingOfAge
        case "dystopian": return libraryCategoryDystopian
        case "epic": return libraryCategoryEpic
        case "contemporary": return libraryCategoryContemporary
        case "paranormal": return libraryCategoryParanormal
        case "superhero": return libraryCategorySuperhero
        case "manga": return libraryCategoryManga
        case "graphic novels": return libraryCategoryGraphicNovels
        case "friendship": return libraryCategoryFriendship
        case "family": return libraryCategoryFamily
        case "animals": return libraryCategoryAnimals
        case "mythology": return libraryCategoryMythology
        case "legends, myths, fables": return libraryCategoryLegendsMythsFables
        case "fairy tales & folklore": return libraryCategoryFairyTalesFolklore
        case "school & education": return libraryCategorySchoolEducation
        case "social themes": return libraryCategorySocialThemes
        case "espionage": return libraryCategoryEspionage
        case "war & military": return libraryCategoryWarMilitary
        case "westerns": return libraryCategoryWesterns
        case "sports": return libraryCategorySports
        case "religious": return libraryCategoryReligious
        case "humorous stories": return libraryCategoryHumorousStories
        case "essays": return libraryCategoryEssays
        case "anthologies": return libraryCategoryAnthologies
        case "diaries & journals": return libraryCategoryDiariesJournals
        case "letters": return libraryCategoryLetters
        case "books & reading": return libraryCategoryBooksReading
        default: return nil
        }
    }
}
