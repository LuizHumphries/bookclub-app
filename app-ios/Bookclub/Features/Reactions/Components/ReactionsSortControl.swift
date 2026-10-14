import SwiftUI

/// Sort button with its own popover (book order / latest first).
struct ReactionsSortControl: View {
    let sort: ReactionsSort
    let copy: BookclubCopy
    let onSelect: (ReactionsSort) -> Void

    @State private var isShowingPopover = false

    var body: some View {
        Button {
            isShowingPopover = true
        } label: {
            ReactionsUtilityControl(
                icon: "list.number",
                title: sort == .bookOrder ? copy.reactionsBookOrder : copy.reactionsLatestFirst
            )
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(copy.reactionsSort)
        .accessibilityValue(sort == .bookOrder ? copy.reactionsBookOrder : copy.reactionsLatestFirst)
        .popover(isPresented: $isShowingPopover, attachmentAnchor: .rect(.bounds), arrowEdge: .bottom) {
            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                Button {
                    onSelect(.bookOrder)
                    isShowingPopover = false
                } label: {
                    Label(copy.reactionsBookOrder, systemImage: "list.number")
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                .frame(minHeight: BookclubSpace.tapTarget)
                Button {
                    onSelect(.latestFirst)
                    isShowingPopover = false
                } label: {
                    Label(copy.reactionsLatestFirst, systemImage: "clock")
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                .frame(minHeight: BookclubSpace.tapTarget)
            }
            .buttonStyle(.plain)
            .padding(BookclubSpace.cardPadding)
            .presentationCompactAdaptation(.popover)
        }
    }
}
