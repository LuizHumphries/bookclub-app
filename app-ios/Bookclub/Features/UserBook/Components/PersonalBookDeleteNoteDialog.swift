import SwiftUI

/// Confirmation before a note or the review is deleted. The destructive button only
/// exists while a deletion is pending.
struct PersonalBookDeleteNoteDialog: ViewModifier {
    @Binding var isPresented: Bool
    let title: String
    let confirmLabel: String
    let cancelLabel: String
    let message: String
    let canConfirm: Bool
    let onConfirm: () -> Void
    let onCancel: () -> Void

    func body(content: Content) -> some View {
        content.confirmationDialog(title, isPresented: $isPresented, titleVisibility: .visible) {
            if canConfirm {
                Button(confirmLabel, role: .destructive, action: onConfirm)
            }
            Button(cancelLabel, role: .cancel, action: onCancel)
        } message: {
            Text(message)
        }
    }
}
