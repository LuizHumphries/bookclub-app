import SwiftUI

/// Tells the reader why a closed (or unrecognised-state) club offers no actions.
struct ClubReadOnlyNotice: View {
    let state: ClubState
    let copy: BookclubCopy

    private var text: String {
        state == .closed ? copy.clubClosedNotice : copy.clubUnknownStateNotice
    }

    var body: some View {
        BookclubNotice(text: text, tone: .info)
            .accessibilityLabel(text)
    }
}
