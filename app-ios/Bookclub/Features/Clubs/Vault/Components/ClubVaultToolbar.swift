import SwiftUI

/// The navigation bar: only the people who manage the shelf get the manage menu, and
/// only for a book whose state the app understands. Title stays empty because the
/// book's title is set beside the cover.
struct ClubVaultToolbar: ToolbarContent {
    let book: APIClubBook?
    let canManage: Bool
    let copy: BookclubCopy
    let isSharedReadingBook: Bool
    let isWorking: Bool
    let onFinish: () -> Void
    let onExtendGrace: () -> Void
    let onArchive: (APIClubBook) -> Void
    let onUnarchive: (APIClubBook) -> Void
    let onDelete: (APIClubBook) -> Void

    var body: some ToolbarContent {
        if let book, canManage, book.typedState.isKnown {
            ToolbarItem(placement: .topBarTrailing) {
                ClubVaultManageMenu(
                    book: book,
                    copy: copy,
                    isSharedReadingBook: isSharedReadingBook,
                    isWorking: isWorking,
                    onFinish: onFinish,
                    onExtendGrace: onExtendGrace,
                    onArchive: { onArchive(book) },
                    onUnarchive: { onUnarchive(book) },
                    onDelete: { onDelete(book) }
                )
            }
        }
    }
}
