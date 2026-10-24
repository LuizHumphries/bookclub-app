import SwiftUI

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
            SearchDetailHeader(
                item: item,
                copy: copy,
                showsAddAction: showsAddAction,
                onSelectAuthor: { selectedAuthor = SearchAuthorSelection(name: $0) }
            )

            HStack(spacing: BookclubSpace.gutter) {
                if let publisher = item.publisher.nilIfEmpty {
                    SearchDetailFact(title: copy.searchPublisherLabel, value: publisher)
                }
                if let year = item.publishedYear {
                    SearchDetailFact(title: copy.searchPublishedLabel, value: year)
                }
                if let pageCount = item.pageCount, pageCount > 0 {
                    SearchDetailFact(title: copy.searchPagesLabel, value: copy.searchPageCount(pageCount))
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
                SearchDetailLine(title: copy.searchIsbnLabel, value: isbn)
            }
            if let language = item.language?.nilIfEmpty {
                SearchDetailLine(title: copy.searchLanguageLabel, value: language.uppercased())
            }
            if let category = item.mainCategory?.nilIfEmpty ?? item.categories.first?.nilIfEmpty {
                SearchDetailLine(title: copy.searchCategoryLabel, value: copy.libraryCategoryLabel(for: category))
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

            BookSourceAttribution(source: item.source, copy: copy)

            if showsAddAction {
                SearchDetailAddButton(
                    copy: copy,
                    isAdded: isAdded,
                    isAdding: isAdding,
                    isDisabled: isAdded || isAdding || isAddDisabled || !item.isAddable,
                    onAdd: { model.add(item, language: settings.language) }
                )
            }
        }
        .navigationTitle(copy.searchDetailsTitle)
        .navigationBarTitleDisplayMode(.inline)
        .sheet(item: $selectedAuthor) { author in
            AuthorBooksSheet(author: author.name, sourceModel: model)
        }
    }
}
