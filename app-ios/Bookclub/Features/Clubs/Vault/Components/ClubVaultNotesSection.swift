import SwiftUI

/// The reviews block: header, then the club's reviews. Reviews are written from the book
/// detail screen. Android counterpart: `ClubVaultNotesSection`.
struct ClubVaultNotesSection: View {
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
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            ClubVaultNotesHeader(copy: copy)

            ClubVaultEntryList(
                copy: copy,
                isInitialLoad: isInitialLoad,
                errorMessage: errorMessage,
                hasEntries: hasEntries,
                reviewEntries: reviewEntries,
                viewerMembershipID: viewerMembershipID,
                viewerRating: viewerRating,
                viewerTrackedPages: viewerTrackedPages,
                onViewMore: onViewMore,
                onReport: onReport
            )
        }
    }
}
