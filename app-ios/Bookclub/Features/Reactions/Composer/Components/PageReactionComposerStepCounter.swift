import SwiftUI

/// "2 / 4" progress label shown in the composer header.
struct PageReactionComposerStepCounter: View {
    let label: String

    var body: some View {
        Text(label)
            .bookclubText(.labelSm)
            .foregroundStyle(BookclubColor.onSurfaceVariant)
    }
}
