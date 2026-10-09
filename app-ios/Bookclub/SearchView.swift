import SwiftUI

private func formattedRating(_ rating: BookSearchItem.Rating) -> String {
    rating.value.formatted(.number.precision(.fractionLength(0...1)))
}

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

private struct SearchResultRow<Destination: Hashable>: View {
    let item: BookSearchItem
    let copy: BookclubCopy
    let isAdded: Bool
    let isAdding: Bool
    let isAddDisabled: Bool
    let destination: Destination
    let onAdd: () -> Void

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                NavigationLink(value: destination) {
                    BookclubCover(title: item.title, url: item.coverURL, size: .sm)
                }
                .buttonStyle(.plain)

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                        NavigationLink(value: destination) {
                            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                                Text(item.title)
                                    .bookclubText(.headlineSm)
                                    .foregroundStyle(BookclubColor.onSurface)
                                    .fixedSize(horizontal: false, vertical: true)

                                Text(item.authorLine)
                                    .bookclubText(.labelSm)
                                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                                    .lineLimit(2)

                                HStack(spacing: BookclubSpace.s1) {
                                    if let pageCount = item.pageCount, pageCount > 0 {
                                        Text(copy.searchPageCount(pageCount))
                                            .bookclubText(.labelSm)
                                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                                    }

                                    if let rating = item.averageRating {
                                        BookclubStatusBadge(
                                            label: formattedRating(rating),
                                            tone: .rating
                                        )
                                    }
                                }
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)

                        NavigationLink(value: destination) {
                            Image(systemName: "info.circle")
                                .bookclubIcon(BookclubIcon.md)
                                .foregroundStyle(BookclubColor.primary)
                                .frame(
                                    width: BookclubSpace.tapTarget,
                                    height: BookclubSpace.tapTarget,
                                    alignment: .top
                                )
                                .contentShape(Rectangle())
                        }
                        .buttonStyle(BookclubPressStyle())
                        .accessibilityLabel(copy.searchDetailsAction)
                    }

                    HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                        if let community = item.communityRating {
                            BookclubCommunityRating(rating: community, language: copy.language)
                        }
                        Spacer(minLength: 0)
                        addControl
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
    }

    @ViewBuilder
    private var addControl: some View {
        if isAdded {
            HStack(spacing: BookclubSpace.micro) {
                Image(systemName: "checkmark.circle.fill")
                    .bookclubIcon(BookclubIcon.xs)

                Text(copy.searchAdded)
                    .bookclubText(.labelBold)
            }
            .foregroundStyle(BookclubColor.primary)
        } else if isAdding {
            ProgressView().tint(BookclubColor.primary)
        } else if item.isAddable {
            Button(copy.searchAddAction, action: onAdd)
                .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .sm, fullWidth: false))
                .accessibilityIdentifier("search.add.\(item.id)")
                .disabled(isAddDisabled)
        } else {
            // Nothing to offer: the endpoint only takes Google ids, and this row has none.
            Text(copy.searchNotAddable)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
        }
    }
}

struct SearchLoadingState: View {
    let label: String
    var body: some View { BookclubSearchLoadingRows(label: label) }
}

struct BookSearchDetailRouteView: View {
    let itemID: String
    let model: SearchViewModel

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        if let item = model.item(withID: itemID) {
            BookSearchDetailView(item: item, model: model)
        } else {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                BookclubNotice(text: copy.searchFailed, isError: true)
            }
            .navigationTitle(copy.searchDetailsTitle)
            .navigationBarTitleDisplayMode(.inline)
        }
    }
}

struct BookSearchDetailView: View {
    let item: BookSearchItem
    let model: SearchViewModel
    /// The club book picker reads details only; adding there goes to the club, not the library.
    var showsAddAction = true

    @Environment(AppSettings.self) private var settings
    @State private var selectedAuthor: SearchAuthorSelection?

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    private var isAdded: Bool { model.isAdded(item) }
    private var isAdding: Bool { model.isAdding(item) }
    private var isAddDisabled: Bool { model.isAddingAny && !isAdding }

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
            HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                BookclubCover(title: item.title, url: item.coverURL, size: .lg)

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(item.title)
                        .bookclubText(.headlineLg)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)

                    if let subtitle = item.subtitle, !subtitle.isEmpty {
                        Text(subtitle)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .fixedSize(horizontal: false, vertical: true)
                    }

                    if item.authors.isEmpty || !showsAddAction {
                        // Read-only details (club picker) must not reach add actions via author results.
                        Text(item.authorLine)
                            .bookclubText(.labelBold)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .fixedSize(horizontal: false, vertical: true)
                    } else {
                        VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                            ForEach(item.authors, id: \.self) { author in
                                Button {
                                    selectedAuthor = SearchAuthorSelection(name: author)
                                } label: {
                                    Text(author)
                                        .bookclubText(.labelBold)
                                        .foregroundStyle(BookclubColor.primary)
                                        .multilineTextAlignment(.leading)
                                        .fixedSize(horizontal: false, vertical: true)
                                        .frame(
                                            minHeight: BookclubSpace.tapTarget,
                                            alignment: .leading
                                        )
                                        .contentShape(Rectangle())
                                }
                                .buttonStyle(.plain)
                                .accessibilityLabel(copy.searchAuthorAction(author))
                            }
                        }
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }

            HStack(spacing: BookclubSpace.gutter) {
                if let publisher = item.publisher.nilIfEmpty {
                    detailFact(title: copy.searchPublisherLabel, value: publisher)
                }
                if let year = item.publishedYear {
                    detailFact(title: copy.searchPublishedLabel, value: year)
                }
                if let pageCount = item.pageCount, pageCount > 0 {
                    detailFact(title: copy.searchPagesLabel, value: copy.searchPageCount(pageCount))
                }
            }

            if let description = item.readableDescription {
                BookclubSectionHeader(title: copy.searchDescriptionTitle)
                Text(description)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
            }

            if let isbn = item.isbnLine {
                detailLine(title: copy.searchIsbnLabel, value: isbn)
            }
            if let language = item.language?.nilIfEmpty {
                detailLine(title: copy.searchLanguageLabel, value: language.uppercased())
            }
            if let category = item.mainCategory?.nilIfEmpty ?? item.categories.first?.nilIfEmpty {
                detailLine(title: copy.searchCategoryLabel, value: copy.libraryCategoryLabel(for: category))
            }

            if !item.categories.isEmpty {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: BookclubSpace.s1) {
                        ForEach(item.categories, id: \.self) { category in
                            BookclubStatusBadge(label: copy.libraryCategoryLabel(for: category))
                        }
                    }
                }
                .scrollClipDisabled()
            }

            if let community = item.communityRating {
                BookclubCommunityRating(rating: community, language: settings.language)
            }

            if let rating = item.averageRating {
                HStack(spacing: BookclubSpace.s1) {
                    BookclubStatusBadge(
                        label: formattedRating(rating),
                        tone: .rating
                    )
                    if let ratingsCount = item.ratingsCount, ratingsCount > 0 {
                        Text(copy.searchRatingCount(ratingsCount))
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                    }
                }
            }

            // Only a row the API already stores has a book id to ask about.
            if item.existsLocally == true, let bookID = item.bookID {
                BookCommunityNotesSection(bookID: bookID)
            }

            if showsAddAction {
            Button {
                model.add(item, language: settings.language)
            } label: {
                HStack {
                    if isAdded {
                        Image(systemName: "checkmark.circle.fill")
                        Text(copy.searchAdded)
                    } else if isAdding {
                        ProgressView().tint(BookclubColor.onPrimary)
                        Text(copy.searchAdding)
                    } else {
                        Text(copy.searchDetailAddAction)
                    }
                }
            }
            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
            .disabled(isAdded || isAdding || isAddDisabled || !item.isAddable)
            }
        }
        .navigationTitle(copy.searchDetailsTitle)
        .navigationBarTitleDisplayMode(.inline)
        .sheet(item: $selectedAuthor) { author in
            AuthorBooksSheet(author: author.name, sourceModel: model)
        }
    }

    private func detailFact(title: String, value: String) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.micro) {
            Text(title)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
            Text(value)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func detailLine(title: String, value: String) -> some View {
        HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.stackSm) {
            Text(title)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
            Text(value)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private struct SearchAuthorSelection: Identifiable {
    let name: String

    var id: String { name }
}

private enum AuthorBooksRoute: Hashable {
    case detail(String)
}

@MainActor
private struct AuthorBooksSheet: View {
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

private extension String {
    var nilIfEmpty: String? {
        isEmpty ? nil : self
    }
}
