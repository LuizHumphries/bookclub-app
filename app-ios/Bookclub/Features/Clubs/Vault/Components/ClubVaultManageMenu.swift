import SwiftUI

/// The overflow menu for the people who manage the club's shelf. Which entries show
/// depends on the book's state; every choice reports through a closure.
/// Android counterpart: `ClubVaultManageMenu`.
struct ClubVaultManageMenu: View {
    let book: APIClubBook
    let copy: BookclubCopy
    let isSharedReadingBook: Bool
    let isWorking: Bool
    let onFinish: () -> Void
    let onExtendGrace: () -> Void
    let onArchive: () -> Void
    let onUnarchive: () -> Void
    let onDelete: () -> Void

    var body: some View {
        Menu {
            switch book.typedState {
            case .available:
                if !isSharedReadingBook {
                    Button(copy.clubBookFinishAction) {
                        onFinish()
                    }
                    Button(copy.clubBookGraceAction) {
                        onExtendGrace()
                    }
                }
                Button(copy.clubBookArchiveAction) {
                    onArchive()
                }
                Button(copy.clubBookDeleteAction, role: .destructive) {
                    onDelete()
                }
            case .archived:
                Button(copy.clubBookUnarchiveAction) {
                    onUnarchive()
                }
                Button(copy.clubBookDeleteAction, role: .destructive) {
                    onDelete()
                }
            case .pastRead:
                Button(copy.clubBookDeleteAction, role: .destructive) {
                    onDelete()
                }
            case .unknown:
                EmptyView()
            }
        } label: {
            Image(systemName: "ellipsis")
                .bookclubIcon(BookclubIcon.md)
                .foregroundStyle(BookclubColor.primary)
                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
        }
        .disabled(isWorking)
        .accessibilityLabel(
            copy.clubBookManagementMenuAccessibility(book.book.title, book.typedState)
        )
    }
}
