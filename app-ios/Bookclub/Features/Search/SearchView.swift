import SwiftUI

/// Book search. Books only — clubs are never searchable.
///
/// `GET /v1/books/search` answers with the API's own catalogue and Google Books in one
/// list; adding goes through `POST /v1/user-books`, which takes a Google id only.
struct SearchView: View {
    let model: SearchViewModel

    @Environment(AppSettings.self) private var settings
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        @Bindable var model = model

        return BookclubPage(flow: .page, backdrop: .none) {
            Text(copy.searchTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)

            BookclubSearchField(
                placeholder: copy.searchPlaceholder,
                text: $model.term,
                clearLabel: copy.searchClear,
                accessibilityIdentifier: "search.field",
                onSubmit: { model.submit(language: settings.language) }
            )

            if let message = model.addErrorMessage {
                BookclubNotice(text: message, isError: true)
            }

            Group {
                if let message = model.errorMessage, model.results.isEmpty {
                    BookclubNotice(text: message, isError: true)
                        .transition(.opacity)
                } else if model.isSearching && model.results.isEmpty {
                    // Only for the first page: a spinner replacing results the reader is
                    // already reading would be a worse answer than stale ones.
                    SearchLoadingState(label: copy.searchLoading)
                        .transition(.opacity)
                } else if !model.results.isEmpty {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                        if let message = model.errorMessage {
                            BookclubNotice(text: message, isError: true)
                        }
                        VStack(spacing: BookclubSpace.gutter) {
                            ForEach(model.results) { item in
                                SearchResultRow(
                                    item: item,
                                    copy: copy,
                                    isAdded: model.isAdded(item),
                                    isAdding: model.isAdding(item),
                                    isAddDisabled: model.isAddingAny && !model.isAdding(item),
                                    destination: AppRoute.searchBook(item.id)
                                ) {
                                    model.add(item, language: settings.language)
                                }
                            }
                        }

                        BookSourceAttributionList(items: model.results, copy: copy)

                        if model.canLoadMore {
                            Button(copy.searchLoadMore) { model.loadMore(language: settings.language) }
                                .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                        } else if model.isLoadingMore {
                            ProgressView()
                                .tint(BookclubColor.primary)
                                .frame(maxWidth: .infinity, alignment: .center)
                        }
                    }
                    .transition(.opacity)
                } else if model.submittedTerm.isEmpty {
                    // intentionally no CTA: typing in the search field above is the resolving action.
                    BookclubEmptyState(
                        title: copy.searchIdleTitle,
                        message: copy.searchIdleBody,
                        glyph: "magnifyingglass",
                        accent: .amber
                    ) { EmptyView() }
                    .transition(.opacity)
                } else {
                    Text(copy.searchNoResults(model.submittedTerm))
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .transition(.opacity)
                }
            }
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: model.isSearching)
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: model.results.map(\.id))
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: model.errorMessage)
        }
        .accessibilityIdentifier("tab.search.content")
        .onChange(of: model.term) { _, _ in
            model.termChanged(language: settings.language)
        }
    }
}
