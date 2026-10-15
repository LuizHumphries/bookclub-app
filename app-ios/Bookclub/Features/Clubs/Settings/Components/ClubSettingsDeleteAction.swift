import SwiftUI

/// The destructive action at the foot of the form.
struct ClubSettingsDeleteAction: View {
    let copy: BookclubCopy
    let isEnabled: Bool
    let onDelete: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Button(copy.clubDeleteAction) {
                onDelete()
            }
            .buttonStyle(
                BookclubButtonStyle(
                    variant: .danger,
                    size: .md
                )
            )
            .disabled(!isEnabled)
        }
    }
}
