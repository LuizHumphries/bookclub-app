import Foundation

extension BookclubCopy {
    var advancedStatsTitle: String { localized("Reading stats", "Estatísticas de leitura") }
    var retrospectivaTitle: String { localized("Year in review", "Retrospectiva") }
    var libraryImportTitle: String { localized("Import Goodreads", "Importar do Goodreads") }
    var accountPerksSectionTitle: String { localized("Your reading", "Suas leituras") }
    var advancedStatsRangeAction: String { localized("Date range", "Período") }
    var advancedStatsRangeTitle: String { localized("Choose a period", "Escolha um período") }
    var advancedStatsRangeStart: String { localized("Start", "Início") }
    var advancedStatsRangeEnd: String { localized("End", "Fim") }
    var advancedStatsRangeApply: String { localized("Apply", "Aplicar") }
    var advancedStatsLoading: String { localized("Loading your reading stats", "Carregando suas estatísticas") }
    var advancedStatsLoadFailed: String { localized("Your stats could not be loaded. Try again.", "Não foi possível carregar suas estatísticas. Tente de novo.") }
    var advancedStatsEmpty: String { localized("No finished reads in this period.", "Nenhuma leitura concluída neste período.") }
    var advancedStatsBooks: String { localized("Books finished", "Livros concluídos") }
    var advancedStatsPages: String { localized("Pages finished", "Páginas concluídas") }
    var advancedStatsDNF: String { localized("Did not finish", "Não concluídos") }
    var advancedStatsAverageDays: String { localized("Average days to finish", "Média de dias para concluir") }
    var advancedStatsNoAverage: String { localized("No known start dates", "Sem datas de início conhecidas") }
    var advancedStatsLongestBook: String { localized("Longest book", "Livro mais longo") }
    var advancedStatsShortestBook: String { localized("Shortest book", "Livro mais curto") }
    var advancedStatsMonthly: String { localized("By month", "Por mês") }
    var advancedStatsGenres: String { localized("Genres", "Gêneros") }
    var advancedStatsAuthors: String { localized("Authors", "Autores") }
    var advancedStatsRatings: String { localized("Ratings", "Avaliações") }
    var advancedStatsGoals: String { localized("Goal history", "Histórico de metas") }
    var advancedStatsNoBreakdown: String { localized("No entries yet.", "Ainda sem dados.") }
    var retrospectivaLoading: String { localized("Loading your year", "Carregando seu ano") }
    var retrospectivaLoadFailed: String { localized("Your year could not be loaded. Try again.", "Não foi possível carregar seu ano. Tente de novo.") }
    var retrospectivaNotAvailable: String { localized("This year is not available yet.", "Este ano ainda não está disponível.") }
    var retrospectivaPreviousPage: String { localized("Previous page", "Página anterior") }
    var retrospectivaNextPage: String { localized("Next page", "Próxima página") }
    var retrospectivaTotals: String { localized("Your year in books", "Seu ano em livros") }
    var retrospectivaGoal: String { localized("Your reading goal", "Sua meta de leitura") }
    var retrospectivaBooks: String { localized("Books to remember", "Livros para lembrar") }
    var retrospectivaGenres: String { localized("Your top genres", "Seus principais gêneros") }
    var retrospectivaAuthors: String { localized("Your top authors", "Seus principais autores") }
    var retrospectivaActivity: String { localized("Your reading days", "Seus dias de leitura") }
    var retrospectivaClubs: String { localized("Reading together", "Leituras em conjunto") }
    var retrospectivaEmpty: String { localized("Every reading year has its own pace.", "Cada ano de leitura tem seu ritmo.") }
    var retrospectivaFirstBook: String { localized("First book", "Primeiro livro") }
    var retrospectivaLastBook: String { localized("Last book", "Último livro") }
    var retrospectivaBestBook: String { localized("Highest rated", "Mais bem avaliado") }
    var retrospectivaShareAction: String { localized("Share card", "Compartilhar cartão") }
    var retrospectivaShareIncludeIdentity: String { localized("Include my name", "Incluir meu nome") }
    var retrospectivaShareFailed: String { localized("The card could not be shared. Try again.", "Não foi possível compartilhar o cartão. Tente de novo.") }
    var retrospectivaShareBrand: String { localized("Bookclub", "Bookclub") }
    var libraryImportGuidance: String { localized("Choose your Goodreads library export: one CSV file, up to 4 MiB and 2,000 rows. Your original file is kept.", "Escolha a exportação da sua biblioteca do Goodreads: um arquivo CSV, até 4 MiB e 2.000 linhas. Seu arquivo original é preservado.") }
    var libraryImportSelectFile: String { localized("Choose CSV file", "Escolher arquivo CSV") }
    var libraryImportFileTooLarge: String { localized("Choose a CSV file of up to 4 MiB.", "Escolha um arquivo CSV de até 4 MiB.") }
    var libraryImportFileInvalid: String { localized("This file could not be imported. Choose a Goodreads CSV with up to 2,000 rows and 4 MiB.", "Não foi possível importar este arquivo. Escolha um CSV do Goodreads com até 2.000 linhas e 4 MiB.") }
    var libraryImportFileReadFailed: String { localized("The file could not be read. Choose it again.", "Não foi possível ler o arquivo. Escolha de novo.") }
    var libraryImportUploading: String { localized("Uploading your export", "Enviando sua exportação") }
    var libraryImportQueued: String { localized("Waiting to import", "Aguardando importação") }
    var libraryImportProcessing: String { localized("Importing your books", "Importando seus livros") }
    var libraryImportNeedsReview: String { localized("Review unmatched books", "Revise os livros não encontrados") }
    var libraryImportCompleted: String { localized("Import complete", "Importação concluída") }
    var libraryImportFailed: String { localized("Import interrupted. Choose the same file to try again.", "Importação interrompida. Escolha o mesmo arquivo para tentar de novo.") }
    var libraryImportExpired: String { localized("This import expired. Choose the same file to try again.", "Esta importação expirou. Escolha o mesmo arquivo para tentar de novo.") }
    var libraryImportRefresh: String { localized("Check progress", "Verificar progresso") }
    var libraryImportRetryUpload: String { localized("Retry the same upload", "Reenviar o mesmo arquivo") }
    var libraryImportStatusFailed: String { localized("Progress could not be checked. Try again.", "Não foi possível verificar o progresso. Tente de novo.") }
    var libraryImportUploadFailed: String { localized("The upload could not be confirmed. You can retry the same file.", "Não foi possível confirmar o envio. Você pode reenviar o mesmo arquivo.") }
    var libraryImportReviewTitle: String { localized("Books to review", "Livros para revisar") }
    var libraryImportNoMatch: String { localized("No edition was found.", "Nenhuma edição encontrada.") }
    var libraryImportProviderUnavailable: String { localized("The book provider was unavailable.", "O catálogo de livros estava indisponível.") }
    var libraryImportLibraryFull: String { localized("Make room in your library before resolving this book.", "Libere espaço na sua biblioteca antes de resolver este livro.") }
    var libraryImportResolve: String { localized("Find edition", "Encontrar edição") }
    var libraryImportSkip: String { localized("Skip", "Ignorar") }
    var libraryImportShowMore: String { localized("Show more", "Mostrar mais") }
    var libraryImportRowsFailed: String { localized("The remaining books could not be loaded. Try again.", "Não foi possível carregar os livros restantes. Tente de novo.") }
    var libraryImportReconcileFailed: String { localized("Your import was accepted, but your library could not refresh. Check progress to try again.", "Sua importação foi aceita, mas não foi possível atualizar a biblioteca. Verifique o progresso para tentar de novo.") }
    var libraryImportResolveFailed: String { localized("That choice could not be confirmed. Refresh before trying again.", "Não foi possível confirmar essa escolha. Atualize antes de tentar de novo.") }
    var libraryImportResolverTitle: String { localized("Choose an edition", "Escolha uma edição") }
    var libraryImportUnknownStatus: String { localized("Check progress before continuing.", "Verifique o progresso antes de continuar.") }

    func advancedStatsRangeLabel(from: String, to: String) -> String { localized("\(from) to \(to)", "\(from) a \(to)") }
    func advancedStatsMonthFacts(books: Int, pages: Int) -> String { localized("\(books) books · \(pages) pages", "\(books) livros · \(pages) páginas") }
    func retrospectivaYear(_ year: Int) -> String { String(year) }
    func retrospectivaPagePosition(current: Int, total: Int) -> String { localized("Page \(current) of \(total)", "Página \(current) de \(total)") }
    func retrospectivaStreakDays(_ count: Int) -> String { localized("Longest streak: \(count) days", "Maior sequência: \(count) dias") }
    func retrospectivaActiveDays(_ count: Int) -> String { localized("\(count) active days", "\(count) dias de leitura") }
    func libraryImportProgress(processed: Int, total: Int) -> String { localized("\(processed) of \(total) rows processed", "\(processed) de \(total) linhas processadas") }
    func libraryImportCounts(imported: Int, skipped: Int, unmatched: Int) -> String { localized("\(imported) imported · \(skipped) skipped · \(unmatched) to review", "\(imported) importados · \(skipped) ignorados · \(unmatched) para revisar") }
}
