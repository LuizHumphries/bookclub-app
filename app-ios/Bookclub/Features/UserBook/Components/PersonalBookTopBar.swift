import SwiftUI

/// Back glyph on the left, the actions menu on the right. The two glyphs are 44pt
/// targets around 17pt marks; pulling the row out by the difference lands the marks on
/// the page margin instead of inside it.
struct PersonalBookTopBar<MenuContent: View>: View {
    let backLabel: String
    let onBack: () -> Void
    @ViewBuilder let menu: () -> MenuContent

    var body: some View {
        HStack(spacing: 0) {
            Button(action: onBack) {
                Image(systemName: "chevron.left")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.onSurface)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .contentShape(Rectangle())
            }
            .buttonStyle(BookclubPressStyle(scale: 0.9))
            .accessibilityLabel(backLabel)

            Spacer(minLength: 0)

            menu()
        }
        .padding(.horizontal, -13)
    }
}
