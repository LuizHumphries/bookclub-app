import SwiftUI

/// Bottom action bar: "Continue" on the first steps, "Publish" on review. The surface,
/// padding and hairline are part of the component so the host only places it in the inset.
struct PageReactionComposerFooter: View {
    let label: String
    let identifier: String
    let isLoading: Bool
    let isEnabled: Bool
    let onTap: () -> Void

    var body: some View {
        Button(action: onTap) {
            Text(label)
        }
        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, isLoading: isLoading))
        .accessibilityIdentifier(identifier)
        .disabled(!isEnabled)
        .padding(.horizontal, BookclubSpace.pageHorizontalInset)
        .padding(.top, BookclubSpace.s1)
        .padding(.bottom, BookclubSpace.s2)
        .background(BookclubColor.surface)
        .overlay(alignment: .top) {
            Rectangle().fill(BookclubColor.outlineVariant).frame(height: BookclubRadius.hairline)
        }
    }
}
