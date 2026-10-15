import SwiftUI

/// A quiet link on the page. `BookclubButtonStyle` pads a `text` button so it reads as a
/// control; a link inside a form has to line up with the leading edge instead.
struct AccountInlineLink: View {
    let title: String
    let accessibilityIdentifier: String
    let onTap: () -> Void

    var body: some View {
        Button(title, action: onTap)
            .accessibilityIdentifier(accessibilityIdentifier)
            .buttonStyle(.plain)
            .bookclubText(.labelBold)
            .foregroundStyle(BookclubColor.primary)
            .frame(minHeight: BookclubSpace.tapTarget, alignment: .leading)
    }
}
