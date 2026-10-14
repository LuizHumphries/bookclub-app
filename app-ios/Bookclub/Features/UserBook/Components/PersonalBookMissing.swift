import SwiftUI

/// The screen when the book is not on the shelf (yet): a back button and either the
/// loading skeleton or a failure notice. Stateless; the host decides which one.
struct PersonalBookMissing: View {
    let isInitialLoad: Bool
    let backLabel: String
    let loadingLabel: String
    let failedText: String
    let onBack: () -> Void

    var body: some View {
        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
            Button(action: onBack) {
                Image(systemName: "chevron.left")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.onSurface)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
            }
            .accessibilityLabel(backLabel)

            if isInitialLoad {
                PersonalBookLoadingState(label: loadingLabel)
            } else {
                BookclubNotice(text: failedText, isError: true)
            }
        }
    }
}
