import SwiftUI

/// The reader's own sheets: the page editor.
struct ClubVaultPersonalSheets: ViewModifier {
    let localBook: LibraryBook?
    let copy: BookclubCopy
    @Binding var isEditingPage: Bool
    let onSavePage: (_ entry: LibraryBook, _ page: Int, _ finish: Bool, _ readAt: PartialDate?) async -> Bool

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: $isEditingPage) {
                if let entry = localBook {
                    BookPageSheet(entry: entry, copy: copy) { page, finish, readAt in
                        await onSavePage(entry, page, finish, readAt)
                    }
                    .bookclubSheet([.large])
                }
            }
    }
}
