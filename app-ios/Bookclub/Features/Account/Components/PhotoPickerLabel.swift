import SwiftUI

/// The picker's label closure is not main-actor isolated, so the styling lives in a
/// view of its own.
struct PhotoPickerLabel: View {
    let title: String

    var body: some View {
        Text(title)
            .bookclubText(.labelBold)
            .foregroundStyle(BookclubColor.primary)
            .frame(minHeight: BookclubSpace.tapTarget)
            .contentShape(Rectangle())
    }
}
