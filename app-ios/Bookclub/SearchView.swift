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

        return BookclubPage(showsPattern: false) {
            Text(copy.searchTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)

            BookclubSearchField(
                placeholder: copy.searchPlaceholder,
                text: $model.term,
                clearLabel: copy.searchClear,
                onSubmit: { model.submit(language: settings.language) }
            )

            if let message = model.addErrorMessage {
                BookclubNotice(text: message, isError: true)
            }

            Group {
                if let message = model.errorMessage {
                    BookclubNotice(text: message, isError: true)
                        .transition(.opacity)
                } else if model.isSearching && model.results.isEmpty {
                    // Only for the first page: a spinner replacing results the reader is
                    // already reading would be a worse answer than stale ones.
                    SearchLoadingState(label: copy.searchLoading)
                        .transition(.opacity)
                } else if !model.results.isEmpty {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                        VStack(spacing: BookclubSpace.gutter) {
                            ForEach(model.results) { item in
                                SearchResultRow(
                                    item: item,
                                    copy: copy,
                                    isAdded: model.isAdded(item),
                                    isAdding: model.isAdding(item),
                                    isAddDisabled: model.isAddingAny && !model.isAdding(item),
                                    detail: BookSearchDetailView(
                                        item: item,
                                        copy: copy,
                                        isAdded: model.isAdded(item),
                                        isAdding: model.isAdding(item),
                                        isAddDisabled: model.isAddingAny && !model.isAdding(item),
                                        onAdd: { model.add(item, language: settings.language) }
                                    )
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
        .onChange(of: model.term) { _, _ in
            model.termChanged(language: settings.language)
        }
    }
}

private struct SearchResultRow: View {
    let item: BookSearchItem
    let copy: BookclubCopy
    let isAdded: Bool
    let isAdding: Bool
    let isAddDisabled: Bool
    let detail: BookSearchDetailView
    let onAdd: () -> Void

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                NavigationLink(destination: detail) {
                    BookclubCover(title: item.title, url: item.coverURL, size: .sm)
                }
                .buttonStyle(.plain)

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                        NavigationLink(destination: detail) {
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
                                        RatingBadge(value: rating.value)
                                    }
                                }
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)

                        NavigationLink(destination: detail) {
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

                    HStack(spacing: BookclubSpace.stackSm) {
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
            HStack(spacing: 4) {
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
                .disabled(isAddDisabled)
        } else {
            // Nothing to offer: the endpoint only takes Google ids, and this row has none.
            Text(copy.searchNotAddable)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
        }
    }
}

private struct SearchLoadingState: View {
    let label: String

    var body: some View {
        VStack(spacing: BookclubSpace.gutter) {
            ForEach(0..<3, id: \.self) { _ in
                HStack(spacing: BookclubSpace.gutter) {
                    RoundedRectangle(cornerRadius: BookclubRadius.cover, style: .continuous)
                        .fill(BookclubColor.surfaceContainerHigh)
                        .frame(width: BookclubCover.Size.sm.width, height: BookclubCover.Size.sm.width * 1.5)

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                            .fill(BookclubColor.surfaceContainerHigh)
                            .frame(width: BookclubSpace.s6 * 2, height: BookclubSpace.stackSm)
                        RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                            .fill(BookclubColor.surfaceContainerHigh)
                            .frame(width: BookclubSpace.s6 * 3, height: BookclubSpace.s1)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .padding(BookclubSpace.cardPadding)
                .background(BookclubColor.surfaceContainerLowest)
                .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
            }
        }
        .bookclubSkeleton()
        .accessibilityLabel(label)
    }
}

private struct BookSearchDetailView: View {
    let item: BookSearchItem
    let copy: BookclubCopy
    let isAdded: Bool
    let isAdding: Bool
    let isAddDisabled: Bool
    let onAdd: () -> Void

    var body: some View {
        BookclubPage(topPadding: BookclubSpace.s2, showsPattern: false) {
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

                    Text(item.authorLine)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                        .fixedSize(horizontal: false, vertical: true)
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
                detailLine(title: copy.searchCategoryLabel, value: category)
            }

            if !item.categories.isEmpty {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: BookclubSpace.s1) {
                        ForEach(item.categories, id: \.self) { category in
                            BookclubChip(label: category, isSelected: false) {}
                        }
                    }
                }
                .scrollClipDisabled()
            }

            if let rating = item.averageRating {
                HStack(spacing: BookclubSpace.s1) {
                    RatingBadge(value: rating.value)
                    if let ratingsCount = item.ratingsCount, ratingsCount > 0 {
                        Text(copy.searchRatingCount(ratingsCount))
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                    }
                }
            }

            Button {
                onAdd()
            } label: {
                HStack {
                    if isAdded {
                        Image(systemName: "checkmark.circle.fill")
                        Text(copy.searchAdded)
                    } else if isAdding {
                        ProgressView().tint(BookclubColor.onPrimary)
                        Text(copy.searchAdding)
                    } else {
                        Text(copy.searchAddAction)
                    }
                }
            }
            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
            .disabled(isAdded || isAdding || isAddDisabled || !item.isAddable)
        }
        .navigationTitle(copy.searchDetailsTitle)
        .navigationBarTitleDisplayMode(.inline)
    }

    private func detailFact(title: String, value: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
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

private extension String {
    var nilIfEmpty: String? {
        isEmpty ? nil : self
    }
}

/// The one place amber appears in a list: a rating is the only warm fact a search row
/// carries, and a shelf of results needs something that is not grey.
private struct RatingBadge: View {
    let value: Double

    var body: some View {
        HStack(spacing: 3) {
            Image(systemName: "star.fill")
                .bookclubIcon(BookclubIcon.xs)

            Text(value.formatted(.number.precision(.fractionLength(0...1))))
                .bookclubText(.labelSm)
        }
        .foregroundStyle(BookclubAccent.amber.ink)
        .padding(.horizontal, 7)
        .frame(height: 20)
        .background(BookclubAccent.amber.fill)
        .clipShape(Capsule())
    }
}
