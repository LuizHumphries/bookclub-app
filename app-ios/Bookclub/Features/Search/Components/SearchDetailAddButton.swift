import SwiftUI

/// The add-to-library action: add, adding (spinner) and added (check) states.
struct SearchDetailAddButton: View {
    let copy: BookclubCopy
    let isAdded: Bool
    let isAdding: Bool
    let isDisabled: Bool
    let onAdd: () -> Void

    var body: some View {
        Button(action: onAdd) {
            HStack {
                if isAdded {
                    Image(systemName: "checkmark.circle.fill")
                    Text(copy.searchAdded)
                } else if isAdding {
                    ProgressView().tint(BookclubColor.onPrimary)
                    Text(copy.searchAdding)
                } else {
                    Text(copy.searchDetailAddAction)
                }
            }
        }
        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
        .disabled(isDisabled)
    }
}
