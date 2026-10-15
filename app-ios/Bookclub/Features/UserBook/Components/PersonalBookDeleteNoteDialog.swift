import SwiftUI

/// Confirmation before a note or the review is deleted. The destructive button only
/// exists while a deletion is pending. Inline it presents while the all-notes sheet is
/// down; the sheet carries its own copy for while it is up.
struct PersonalBookDeleteNoteDialog: ViewModifier {
    let copy: BookclubCopy
    @Bindable var model: UserBookModel
    let inAllNotes: Bool

    func body(content: Content) -> some View {
        let deletingReview = !inAllNotes && model.isDeletingReview
        content.confirmationDialog(
            deletingReview ? copy.bookDeleteReviewTitle : copy.bookDeleteNoteTitle,
            isPresented: Binding(
                get: { model.isConfirmingNoteDelete && (model.isShowingAllNotes == inAllNotes) },
                set: { model.isConfirmingNoteDelete = $0 }
            ),
            titleVisibility: .visible
        ) {
            if model.noteToDelete != nil {
                Button(
                    model.isDeletingReview ? copy.bookDeleteReview : copy.bookDeleteNote,
                    role: .destructive
                ) { model.confirmNoteDelete() }
            }
            Button(copy.bookCancel, role: .cancel) { model.noteToDelete = nil }
        } message: {
            Text(deletingReview ? copy.bookDeleteReviewBody : copy.bookDeleteNoteBody)
        }
    }
}
