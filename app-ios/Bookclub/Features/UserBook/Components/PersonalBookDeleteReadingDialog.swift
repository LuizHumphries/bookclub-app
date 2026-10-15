import SwiftUI

/// Confirmation before one previous (or pending imported) reading is deleted. The
/// destructive button only exists while a record is selected.
struct PersonalBookDeleteReadingDialog: ViewModifier {
    @Binding var isPresented: Bool
    let title: String
    let confirmLabel: String
    let cancelLabel: String
    let message: String
    let canConfirm: Bool
    let onConfirm: () -> Void

    func body(content: Content) -> some View {
        content.confirmationDialog(title, isPresented: $isPresented, titleVisibility: .visible) {
            if canConfirm {
                Button(confirmLabel, role: .destructive, action: onConfirm)
            }
            Button(cancelLabel, role: .cancel) {}
        } message: {
            Text(message)
        }
    }
}
