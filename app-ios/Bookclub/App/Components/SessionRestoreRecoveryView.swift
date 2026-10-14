import Foundation
import Observation
import SwiftUI

struct SessionRestoreRecoveryView: View {
    @Environment(AppSettings.self) private var settings
    let onRetry: () -> Void

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
            BookclubAuthHeader(
                title: copy.restoreSessionFailedTitle,
                subtitle: copy.restoreSessionFailedMessage
            )
            Button(copy.retryAction, action: onRetry)
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
        }
    }
}
