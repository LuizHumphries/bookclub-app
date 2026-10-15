import SwiftUI

/// Primary "Add reaction" action with the first-reaction sparkle overlay.
struct ReactionsAddAction: View {
    let label: String
    let isDisabled: Bool
    let sparkleTrigger: Int
    let onAdd: () -> Void

    var body: some View {
        Button {
            onAdd()
        } label: {
            Label(label, systemImage: "plus")
                .frame(maxWidth: .infinity)
        }
        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
        .disabled(isDisabled)
        .accessibilityIdentifier("reactions.add")
        .overlay {
            ReactionSparkleBurst(trigger: sparkleTrigger)
        }
    }
}
