import SwiftUI

/// Book search. Books only — clubs are never searchable.
///
/// `GET /v1/books/search` answers with the API's own catalogue and Google Books in one
/// list; adding goes through `POST /v1/user-books`, which takes a Google id only.
struct SearchView: View {
    let model: SearchViewModel

    @Environment(AppSettings.self) private var settings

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

            if let message = model.errorMessage {
                BookclubNotice(text: message, isError: true)
            } else if model.isSearching && model.results.isEmpty {
                // Only for the first page: a spinner replacing results the reader is
                // already reading would be a worse answer than stale ones.
                ProgressView()
                    .tint(BookclubColor.primary)
                    .frame(maxWidth: .infinity, alignment: .center)
                    .padding(.vertical, BookclubSpace.stackLg)
            } else if !model.results.isEmpty {
                VStack(spacing: BookclubSpace.gutter) {
                    ForEach(model.results) { item in
                        SearchResultRow(
                            item: item,
                            copy: copy,
                            isAdded: model.addedIDs.contains(item.id),
                            isAdding: model.addingID == item.id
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
            } else if model.submittedTerm.isEmpty {
                BookclubEmptyState(
                    title: copy.searchIdleTitle,
                    message: copy.searchIdleBody,
                    glyph: "magnifyingglass",
                    accent: .lagoon
                ) { EmptyView() }
            } else {
                Text(copy.searchNoResults(model.submittedTerm))
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }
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
    let onAdd: () -> Void

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                BookclubCover(title: item.title, url: item.coverURL, size: .sm)

                VStack(alignment: .leading, spacing: 2) {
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
                    .padding(.top, 2)

                    addControl
                        .padding(.top, BookclubSpace.s1)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    @ViewBuilder
    private var addControl: some View {
        if isAdded {
            HStack(spacing: 4) {
                Image(systemName: "checkmark.circle.fill")
                    .font(.system(size: 12, weight: .semibold))

                Text(copy.searchAdded)
                    .bookclubText(.labelBold)
            }
            .foregroundStyle(BookclubColor.primary)
        } else if isAdding {
            ProgressView().tint(BookclubColor.primary)
        } else if item.isAddable {
            Button(copy.searchAddAction, action: onAdd)
                .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .sm, fullWidth: false))
        } else {
            // Nothing to offer: the endpoint only takes Google ids, and this row has none.
            Text(copy.searchNotAddable)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
        }
    }
}

/// The one place amber appears in a list: a rating is the only warm fact a search row
/// carries, and a shelf of results needs something that is not grey.
private struct RatingBadge: View {
    let value: Double

    var body: some View {
        HStack(spacing: 3) {
            Image(systemName: "star.fill")
                .font(.system(size: 10, weight: .semibold))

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
