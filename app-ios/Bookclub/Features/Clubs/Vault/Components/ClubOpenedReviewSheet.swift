import SwiftUI

/// One member's review, in full, over the entries sheet.
struct ClubOpenedReviewSheet: View {
    let opened: OpenedClubReview
    let copy: BookclubCopy
    let viewerMembershipID: String?
    let viewerRating: Double?
    let viewerTrackedPages: Int?
    let onReport: (APIClubBookAnnotation) -> Void
    let onDone: () -> Void

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
                ClubVaultEntry(
                    entry: opened.entry,
                    kind: .review,
                    copy: copy,
                    isViewer: opened.entry.membershipId == viewerMembershipID,
                    viewerRating: viewerRating,
                    viewerTrackedPages: viewerTrackedPages,
                    reviewDisplay: .full(annotationID: opened.annotationID),
                    onReport: onReport
                )
            }
            .navigationTitle(copy.bookTabReviews)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteAudienceDone) { onDone() }
                }
            }
        }
        .bookclubSheet([.large])
        .accessibilityIdentifier("club.review.sheet")
    }
}
