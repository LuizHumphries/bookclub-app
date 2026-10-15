import SwiftUI

/// Cancel action for the book picker sheet.
struct ClubBookPickerToolbar: ToolbarContent {
    let copy: BookclubCopy
    let onCancel: () -> Void

    var body: some ToolbarContent {
        ToolbarItem(placement: .topBarTrailing) {
            Button(copy.cancelAction, action: onCancel)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.primary)
        }
    }
}
