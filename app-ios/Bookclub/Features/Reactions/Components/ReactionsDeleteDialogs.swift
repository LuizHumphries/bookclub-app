import SwiftUI

/// Confirmation dialogs for deleting a legacy reaction row and a page reaction.
struct ReactionsDeleteDialogs: ViewModifier {
    @Binding var isConfirmingDelete: Bool
    @Binding var isConfirmingPageReactionDelete: Bool
    let copy: BookclubCopy
    let onConfirmDelete: () -> Void
    let onCancelDelete: () -> Void
    let onConfirmPageReactionDelete: () -> Void
    let onCancelPageReactionDelete: () -> Void

    func body(content: Content) -> some View {
        content
            .confirmationDialog(
                copy.reactionsDeleteTitle,
                isPresented: $isConfirmingDelete,
                titleVisibility: .visible
            ) {
                Button(copy.reactionsDeleteAction, role: .destructive, action: onConfirmDelete)
                Button(copy.bookCancel, role: .cancel, action: onCancelDelete)
            } message: {
                Text(copy.reactionsDeleteBody)
            }
            .confirmationDialog(
                copy.reactionsDeleteTitle,
                isPresented: $isConfirmingPageReactionDelete,
                titleVisibility: .visible
            ) {
                Button(copy.reactionsDeleteAction, role: .destructive, action: onConfirmPageReactionDelete)
                Button(copy.bookCancel, role: .cancel, action: onCancelPageReactionDelete)
            } message: {
                Text(copy.reactionsPageReactionDeleteBody)
            }
    }
}
