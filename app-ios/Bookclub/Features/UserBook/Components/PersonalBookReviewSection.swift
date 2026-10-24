import SwiftUI

/// "Review": heading plus the reader's one Review, or the invitation to write it.
struct PersonalBookReviewSection: View {
    let entry: LibraryBook
    let copy: BookclubCopy
    @Bindable var model: UserBookModel

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(copy.bookReviewSectionTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .accessibilityAddTraits(.isHeader)

            if let review = entry.reviewAnnotation {
                PersonalBookReviewPreview(review: review, copy: copy, model: model)
            } else {
                PersonalBookReviewEmpty(
                    emptyText: copy.bookReviewsEmpty,
                    createLabel: copy.bookCreateReview,
                    canWrite: entry.notesLoaded && !model.isWorking,
                    onCreate: { model.composerTarget = ReviewEditorTarget(annotation: nil) }
                )
            }
        }
        .modifier(PersonalBookDeleteReviewDialog(copy: copy, model: model))
    }
}
