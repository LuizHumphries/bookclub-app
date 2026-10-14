import SwiftUI

struct ClubSettingsToolbar: ToolbarContent {
    let copy: BookclubCopy
    let onCancel: () -> Void

    var body: some ToolbarContent {
        ToolbarItem(placement: .topBarTrailing) {
            Button(copy.cancelAction) { onCancel() }
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.primary)
        }
    }
}
