import SwiftUI

/// Previous / "page x of y" / next, which stacks when the row does not fit.
struct ClubEntriesPager: View {
    let copy: BookclubCopy
    let page: Int
    let pageCount: Int
    let onPrevious: () -> Void
    let onNext: () -> Void

    var body: some View {
        let previous = Button { onPrevious() } label: {
            Label(copy.communityNotesPreviousPage, systemImage: "chevron.left")
        }
        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
        .disabled(page <= 1)
        .accessibilityIdentifier("club.entries.previous")
        let label = Text(copy.homePageOf(page, pageCount))
            .bookclubText(.labelBold)
            .foregroundStyle(BookclubColor.onSurfaceVariant)
            .frame(maxWidth: .infinity)
            .accessibilityIdentifier("club.entries.page")
        let next = Button { onNext() } label: {
            Label(copy.communityNotesNextPage, systemImage: "chevron.right")
                .labelStyle(.titleAndIcon)
        }
        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
        .disabled(page >= pageCount)
        .accessibilityIdentifier("club.entries.next")
        return ViewThatFits(in: .horizontal) {
            HStack(spacing: BookclubSpace.stackSm) {
                previous
                label
                next
            }
            VStack(spacing: BookclubSpace.stackSm) {
                label
                HStack(spacing: BookclubSpace.stackSm) {
                    previous
                    next
                }
            }
        }
    }
}
