import SwiftUI

/// Confirmation before the review is deleted. The destructive button only exists while a
/// deletion is pending.
struct PersonalBookDeleteReviewDialog: ViewModifier {
    let copy: BookclubCopy
    @Bindable var model: UserBookModel

    func body(content: Content) -> some View {
        content.confirmationDialog(
            copy.bookDeleteReviewTitle,
            isPresented: $model.isConfirmingReviewDelete,
            titleVisibility: .visible
        ) {
            if model.reviewToDelete != nil {
                Button(copy.bookDeleteReview, role: .destructive) { model.confirmReviewDelete() }
            }
            Button(copy.bookCancel, role: .cancel) { model.reviewToDelete = nil }
        } message: {
            Text(copy.bookDeleteReviewBody)
        }
    }
}
