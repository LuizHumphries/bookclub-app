import SwiftUI

/// Confirmation before the book leaves the shelf.
struct PersonalBookRemoveDialog: ViewModifier {
    @Binding var isPresented: Bool
    let title: String
    let confirmLabel: String
    let cancelLabel: String
    let message: String
    let onConfirm: () -> Void

    func body(content: Content) -> some View {
        content.confirmationDialog(title, isPresented: $isPresented, titleVisibility: .visible) {
            Button(confirmLabel, role: .destructive, action: onConfirm)
            Button(cancelLabel, role: .cancel) {}
        } message: {
            Text(message)
        }
    }
}
