import SwiftUI

/// The books area of the club detail: the shared-reading deck for shared-reading clubs and the
/// plain club books list otherwise. Stateless; every value and action comes from the screen.
/// Android counterpart: `ClubDetailBooksSection`.
struct ClubDetailBooksSection: View {
    let club: APIClub
    let books: [APIClubBook]
    let readings: [APIClubReading]
    let rounds: [APISharedReadingRound]
    let currentRound: APISharedReadingRound?
    let openPoll: APISharedReadingPoll?
    let store: LibraryStore
    let copy: BookclubCopy
    let canAddBook: Bool
    let canStartReading: Bool
    let canManageSharedReading: Bool
    let canVoteInPoll: Bool
    let hasLoadedSharedReading: Bool
    let isLoadingSharedReading: Bool
    let isSubmittingSharedReading: Bool
    let sharedReadingErrorMessage: String?
    let onAddBook: () -> Void
    let onOpenBook: (String) -> Void
    let onStartReading: (APIClubBook) -> Void
    let onResumeReading: (APIClubReading) -> Void
    let onOpenPendingParticipantSelection: (APISharedReadingRound) -> Void
    let onChooseManual: () -> Void
    let onChooseRandom: () -> Void
    let onStartPoll: () -> Void
    let onVote: (APISharedReadingPoll, String) -> Void
    let onCancelPoll: (APISharedReadingPoll) -> Void
    let onRetrySharedReading: () -> Void
    @Binding var isShowingBookDrawer: Bool

    var body: some View {
        if club.readingMode == ClubReadingMode.sharedReading.rawValue {
            SharedReadingClubBooks(
                club: club,
                books: books,
                readings: readings,
                rounds: rounds,
                currentRound: currentRound,
                openPoll: openPoll,
                store: store,
                copy: copy,
                canManage: canManageSharedReading,
                canVote: canVoteInPoll,
                hasLoaded: hasLoadedSharedReading,
                isLoading: isLoadingSharedReading,
                isSubmitting: isSubmittingSharedReading,
                errorMessage: sharedReadingErrorMessage,
                canAddBook: canAddBook,
                onAddBook: onAddBook,
                onOpenBook: onOpenBook,
                onOpenPendingParticipantSelection: onOpenPendingParticipantSelection,
                onChooseManual: onChooseManual,
                onChooseRandom: onChooseRandom,
                onStartPoll: onStartPoll,
                onVote: onVote,
                onCancelPoll: onCancelPoll,
                onRetry: onRetrySharedReading,
                isShowingBookDrawer: $isShowingBookDrawer
            )
        } else {
            ClubBooks(
                club: club,
                books: books,
                readings: readings,
                store: store,
                copy: copy,
                canStartReading: canStartReading,
                canAddBook: canAddBook,
                onOpenBook: onOpenBook,
                onAddBook: onAddBook,
                onStartReading: onStartReading,
                onResumeReading: onResumeReading,
                isShowingBookDrawer: $isShowingBookDrawer
            )
        }
    }
}
