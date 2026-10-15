import SwiftUI

/// The write action first, "view more" (only when there is more) under it.
struct PersonalBookAnnotationFooter: View {
    let writeLabel: String
    let writeID: String
    let viewMoreLabel: String
    let viewMoreID: String
    let isEnabled: Bool
    let onWrite: () -> Void
    let onViewMore: (() -> Void)?

    var body: some View {
        BookclubActionGroup {
            Button(writeLabel, action: onWrite)
                .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                .disabled(!isEnabled)
                .accessibilityIdentifier(writeID)
            if let onViewMore {
                Button(viewMoreLabel, action: onViewMore)
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                    .accessibilityIdentifier(viewMoreID)
            }
        }
    }
}
