import SwiftUI

/// Previous, "Page N of M", Next: five notes per page.
struct CommunityNotesPager: View {
    let page: Int
    let pageCount: Int
    let isLoading: Bool
    let copy: BookclubCopy
    let onPrevious: () -> Void
    let onNext: () -> Void

    var body: some View {
        let previous = Button { onPrevious() } label: {
            Label(copy.communityNotesPreviousPage, systemImage: "chevron.left")
        }
        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
        .disabled(page <= 1 || isLoading)
        .accessibilityIdentifier("community-notes.previous")
        let pageLabel = Text(copy.homePageOf(page, pageCount))
            .bookclubText(.labelBold)
            .foregroundStyle(BookclubColor.onSurfaceVariant)
            .frame(maxWidth: .infinity)
            .accessibilityIdentifier("community-notes.page")
        let next = Button { onNext() } label: {
            Label(copy.communityNotesNextPage, systemImage: "chevron.right")
                .labelStyle(.titleAndIcon)
        }
        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
        .disabled(page >= pageCount || isLoading)
        .accessibilityIdentifier("community-notes.next")
        // Large type or longer Portuguese labels stack the page label above the buttons.
        return ViewThatFits(in: .horizontal) {
            HStack(spacing: BookclubSpace.stackSm) {
                previous
                pageLabel
                next
            }
            VStack(spacing: BookclubSpace.stackSm) {
                pageLabel
                HStack(spacing: BookclubSpace.stackSm) {
                    previous
                    Spacer(minLength: 0)
                    next
                }
            }
        }
    }
}
