import SwiftUI

/// One review opened in full from its faded list preview.
struct CommunityNotesReviewSheet: View {
    let note: CommunityNote
    let copy: BookclubCopy
    let onDone: () -> Void
    let onReport: (CommunityNote) -> Void

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
                CommunityNoteRow(note: note, isFull: true, copy: copy, onOpenReview: { _ in }, onReport: onReport)
            }
            .navigationTitle(copy.bookTabReviews)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteAudienceDone, action: onDone)
                }
            }
        }
        .bookclubSheet([.large])
        .accessibilityIdentifier("community-notes.review-sheet")
    }
}
