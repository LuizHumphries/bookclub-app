import SwiftUI

/// "Jump to page" button; the sheet itself is presented by the host.
struct ReactionsJumpControl: View {
    let label: String
    let isDisabled: Bool
    let onTap: () -> Void

    var body: some View {
        Button {
            onTap()
        } label: {
            ReactionsUtilityControl(icon: "magnifyingglass", title: label)
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(label)
        .disabled(isDisabled)
    }
}
