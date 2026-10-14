import Foundation
import SwiftUI

/// Trailing shortcut to the viewer's own library copy of the current round's book.
struct SharedReadingToolbar: ToolbarContent {
    let libraryBookID: LibraryBook.ID?
    let copy: BookclubCopy

    var body: some ToolbarContent {
        if let libraryBookID {
            ToolbarItem(placement: .topBarTrailing) {
                NavigationLink(value: AppRoute.book(libraryBookID)) {
                    Image(systemName: "books.vertical")
                        .bookclubIcon(BookclubIcon.md)
                }
                .accessibilityLabel(copy.clubVaultOpenLibrary)
                .accessibilityHint(copy.clubOpenBookHint)
            }
        }
    }
}
