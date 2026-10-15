import SwiftUI

/// What the club has written on the selected tab: a skeleton while loading, an error,
/// an empty state, or the first member's entry with a "view more" for the rest.
struct ClubVaultEntryList: View {
    let copy: BookclubCopy
    let tab: UserBookAnnotationKind
    let isInitialLoad: Bool
    let errorMessage: String?
    let hasEntries: Bool
    let tabEntries: [APIClubBookShared]
    let canAdd: Bool
    let addLabel: String
    let isPreparingFromEmptyState: Bool
    let viewerMembershipID: String?
    let viewerRating: Double?
    let viewerTrackedPages: Int?
    let onAdd: () -> Void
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
                if tabEntries.isEmpty {
                    BookclubEmptyState(
                        title: tab == .review ? copy.clubVaultReviewsEmptyTitle : copy.clubVaultEmptyTitle,
                        message: tab == .review ? copy.clubVaultReviewsEmptyBody : copy.clubVaultEmptyBody,
                        glyph: tab == .review ? "star.bubble" : "quote.bubble",
                        accent: tab == .review ? .lagoon : .amber
                    ) {
                        if canAdd {
                            Button(addLabel) {
                                onAdd()
                            }
                            .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md, isLoading: isPreparingFromEmptyState))
                        }
                    }
                } else {
                    ForEach(tabEntries.prefix(1)) { entry in
                        ClubVaultEntry(
                            entry: entry,
                            kind: tab,
                            copy: copy,
                            isViewer: entry.membershipId == viewerMembershipID,
                            viewerRating: viewerRating,
                            viewerTrackedPages: viewerTrackedPages,
                            onReport: onReport
                        )
                    }
                    if tabEntries.count > 1 {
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
