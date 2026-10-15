import Foundation
import SwiftUI

struct ReactionsJumpSheet: View {
    let copy: BookclubCopy
    let totalPages: Int
    let initialPage: Int?
    let onJump: (Int) -> Void
    let onShowAll: () -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var value = ""

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.stackMd) {
            Text(copy.reactionsJumpToPage)
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
            Text(copy.reactionsJumpBody(totalPages))
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
            TextField("", text: $value)
                .keyboardType(.numberPad)
                .textFieldStyle(.roundedBorder)
                .accessibilityLabel(copy.reactionsPagePlaceholder)
            HStack(spacing: BookclubSpace.stackSm) {
                Button(copy.bookCancel) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                Button(copy.reactionsJump) {
                    guard let page = Int(value), page >= 0, page <= totalPages else { return }
                    onJump(page)
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                .disabled(Int(value) == nil || Int(value)! < 0 || Int(value)! > totalPages)
            }
            if initialPage != nil {
                ReactionsShowAllAction(copy: copy) {
                    onShowAll()
                    dismiss()
                }
            }
        }
        .onAppear { value = initialPage.map(String.init) ?? "" }
    }
}
