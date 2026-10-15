import SwiftUI

/// One imported reading waiting for the reader to keep it or drop it.
struct PersonalBookPendingImport: View {
    let title: String
    let message: String
    let confirmLabel: String
    let rejectLabel: String
    let isWorking: Bool
    let onConfirm: () -> Void
    let onReject: () -> Void

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding, fill: BookclubColor.tertiaryTint10) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                Label(title, systemImage: "arrow.down.doc")
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(message)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                BookclubActionGroup {
                    Button(confirmLabel, action: onConfirm)
                        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                        .disabled(isWorking)

                    Button(rejectLabel, role: .destructive, action: onReject)
                        .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                        .disabled(isWorking)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}
