import SwiftUI

struct SharedReadingUnavailableState: View {
    let error: String?
    let copy: BookclubCopy
    let onRetry: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubNotice(
                text: error ?? copy.sharedReadingStateUnavailable,
                tone: .error
            )
            Button(copy.clubRetry, action: onRetry)
                .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
        }
    }
}
