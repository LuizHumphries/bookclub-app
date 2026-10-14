import SwiftUI

enum AuthorBooksRoute: Hashable {
    case detail(String)
}

@MainActor
struct AuthorBooksSheet: View {
    let author: String
    let sourceModel: SearchViewModel

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @State private var model: SearchViewModel

    init(author: String, sourceModel: SearchViewModel) {
        self.author = author
        self.sourceModel = sourceModel
        _model = State(initialValue: sourceModel.makeSecondarySearchModel())
    }

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    private var authorResults: [BookSearchItem] {
        model.results.filter { $0.matchesAuthor(author) }
    }

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                Text(copy.searchAuthorBooksTitle(author))
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)

                if let message = sourceModel.addErrorMessage {
                    BookclubNotice(text: message, isError: true)
                }

                if let message = model.errorMessage, model.results.isEmpty {
                    BookclubNotice(text: message, isError: true)
                } else if model.results.isEmpty &&
                    (model.isSearching || model.submittedTerm.isEmpty) {
                    SearchLoadingState(label: copy.searchLoading)
                } else if !authorResults.isEmpty {
                    VStack(spacing: BookclubSpace.gutter) {
                        ForEach(authorResults) { item in
                            SearchResultRow(
                                item: item,
                                copy: copy,
                                isAdded: sourceModel.isAdded(item),
                                isAdding: sourceModel.isAdding(item),
                                isAddDisabled: sourceModel.isAddingAny &&
                                    !sourceModel.isAdding(item),
                                destination: AuthorBooksRoute.detail(item.id)
                            ) {
                                sourceModel.add(item, language: settings.language)
                            }
                        }
                    }

                    if model.canLoadMore {
                        Button(copy.searchLoadMore) {
                            model.loadMore(language: settings.language)
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                    } else if model.isLoadingMore {
                        ProgressView()
                            .tint(BookclubColor.primary)
                            .frame(maxWidth: .infinity, alignment: .center)
                    }
                } else {
                    Text(copy.searchNoResults(author))
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)

                    if model.canLoadMore {
                        Button(copy.searchLoadMore) {
                            model.loadMore(language: settings.language)
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                    } else if model.isLoadingMore {
                        ProgressView()
                            .tint(BookclubColor.primary)
                            .frame(maxWidth: .infinity, alignment: .center)
                    }
                }
            }
            .navigationTitle(copy.searchAuthorBooksTitle(author))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.closeAction) { dismiss() }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                }
            }
            .navigationDestination(for: AuthorBooksRoute.self) { route in
                switch route {
                case let .detail(id):
                    if let item = model.item(withID: id) {
                        BookSearchDetailView(item: item, model: sourceModel)
                    } else {
                        BookclubNotice(text: copy.searchFailed, isError: true)
                    }
                }
            }
        }
        .task(id: author) {
            model.searchImmediately(for: author, language: settings.language)
        }
        .bookclubSheet([.medium, .large])
    }
}
