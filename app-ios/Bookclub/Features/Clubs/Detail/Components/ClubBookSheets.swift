import SwiftUI

/// The sheets that start from the club's shelf: pick a book to add, review past
/// reads that are waiting, and set up a reading for a shelf book.
///
/// Presentation state stays with the screen, as bindings; every outcome comes back
/// through a closure.
struct ClubBookSheets: ViewModifier {
    let clubID: String
    let service: ClubService
    let bookSearchService: BookSearchService
    let store: LibraryStore
    let copy: BookclubCopy
    let books: [APIClubBook]
    let clubBookPolicy: ClubBookPolicy?
    let capabilities: ClubDetailSurfaceCapabilities
    let allowsReadingImport: Bool
    let pendingPastReadReviews: [APIPastReadReview]
    let isLoadingPastReadReviews: Bool
    let pastReadReviewError: String?
    let resolvingPastReadReviewID: String?
    @Binding var isShowingBookPicker: Bool
    @Binding var isShowingPastReadReview: Bool
    @Binding var readingSetupBook: APIClubBook?
    let onCapacityReached: () async -> Void
    let onBookAdded: (APIClubBook) -> Void
    let onRetryPastReadReviews: () -> Void
    let onResolvePastReadReview: (APIPastReadReview, String) async -> Void
    let onReadingStarted: (APIClubReading) -> Void

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: $isShowingBookPicker) {
                ClubBookPickerView(
                    clubID: clubID,
                    service: service,
                    searchService: bookSearchService,
                    existingBookIDs: Set(books.map { $0.book.id }),
                    clubBookPolicy: clubBookPolicy,
                    canAddClubBook: capabilities.allowsMutation(capabilities.canAddClubBook),
                    canAddPastRead: capabilities.allowsMutation(capabilities.canAddPastRead),
                    onCapacityReached: onCapacityReached,
                    onAdded: onBookAdded
                )
            }
            .sheet(isPresented: $isShowingPastReadReview) {
                PastReadReviewSheet(
                    reviews: pendingPastReadReviews,
                    copy: copy,
                    isLoading: isLoadingPastReadReviews,
                    errorMessage: pastReadReviewError,
                    resolvingReviewID: resolvingPastReadReviewID,
                    onRetry: onRetryPastReadReviews,
                    onResolve: onResolvePastReadReview
                )
            }
            .sheet(item: $readingSetupBook) { book in
                ClubReadingSetupSheet(
                    clubID: clubID,
                    book: book,
                    service: service,
                    bookSearchService: bookSearchService,
                    store: store,
                    copy: copy,
                    canStartReading: capabilities.allowsMutation(capabilities.canStartClubReading),
                    allowsReadingImport: allowsReadingImport,
                    onStarted: onReadingStarted
                )
            }
    }
}

extension View {
    func clubBookSheets(_ sheets: ClubBookSheets) -> some View {
        modifier(sheets)
    }
}
