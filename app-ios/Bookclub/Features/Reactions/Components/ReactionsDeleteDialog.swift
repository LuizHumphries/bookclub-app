import SwiftUI

/// Confirmation dialog for deleting a legacy reaction row.
struct ReactionsDeleteDialog: ViewModifier {
    @Binding var isPresented: Bool
    let copy: BookclubCopy
    let onConfirm: () -> Void
    let onCancel: () -> Void

    func body(content: Content) -> some View {
        content
            .confirmationDialog(
                copy.reactionsDeleteTitle,
                isPresented: $isPresented,
                titleVisibility: .visible
            ) {
                Button(copy.reactionsDeleteAction, role: .destructive, action: onConfirm)
                Button(copy.bookCancel, role: .cancel, action: onCancel)
            } message: {
                Text(copy.reactionsDeleteBody)
            }
    }
}
