import SwiftUI

/// Load-error notices shown above the feed.
struct ReactionsErrorItems: View {
    let loadError: String?
    let showsOwnerActionsError: Bool
    let copy: BookclubCopy
    let onRetry: () -> Void

    var body: some View {
        Group {
            if let loadError {
                BookclubNotice(text: loadError, isError: true)
            }
            if showsOwnerActionsError {
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    BookclubNotice(text: copy.reactionsLoadFailed, tone: .error)
                    Button(copy.retryAction, action: onRetry)
                        .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                }
            }
        }
    }
}
