import SwiftUI

/// What the club has written on the club: a skeleton while loading, an error,
/// an empty state, or the first member's entry with a "view more" for the rest.
struct ClubVaultEntryList: View {
    let copy: BookclubCopy
    let isInitialLoad: Bool
    let errorMessage: String?
    let hasEntries: Bool
    let reviewEntries: [APIClubBookShared]
    let viewerMembershipID: String?
    let viewerRating: Double?
    let viewerTrackedPages: Int?
    let onViewMore: () -> Void
    let onReport: (APIClubBookAnnotation) -> Void

    var body: some View {
        if isInitialLoad {
            ClubVaultLoadingRows(label: copy.clubVaultLoading)
        } else if let errorMessage, !hasEntries {
            BookclubNotice(text: errorMessage, isError: true)
        } else {
            VStack(spacing: BookclubSpace.gutter) {
                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }
                if reviewEntries.isEmpty {
                    BookclubEmptyState(
                        title: copy.clubVaultReviewsEmptyTitle,
                        message: copy.clubVaultReviewsEmptyBody,
                        glyph: "star.bubble",
                        accent: .lagoon
                    ) {}
                } else {
                    ForEach(reviewEntries.prefix(1)) { entry in
                        ClubVaultEntry(
                            entry: entry,
                            copy: copy,
                            isViewer: entry.membershipId == viewerMembershipID,
                            viewerRating: viewerRating,
                            viewerTrackedPages: viewerTrackedPages,
                            onReport: onReport
                        )
                    }
                    if reviewEntries.count > 1 {
                        Button(copy.bookViewMore) {
                            onViewMore()
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
                        .accessibilityIdentifier("club.annotations.view-more")
                    }
                }
            }
        }
    }
}
