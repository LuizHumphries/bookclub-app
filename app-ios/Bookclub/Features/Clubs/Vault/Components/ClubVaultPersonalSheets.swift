import SwiftUI

/// The reader's own sheets: the page editor and the note/review composer.
struct ClubVaultPersonalSheets: ViewModifier {
    let localBook: LibraryBook?
    let store: LibraryStore
    let copy: BookclubCopy
    @Binding var isEditingPage: Bool
    @Binding var noteComposerContext: ClubVaultNoteContext?
    let onSavePage: (_ entry: LibraryBook, _ page: Int, _ finish: Bool, _ readAt: PartialDate?) async -> Bool
    let onNoteSaved: (_ context: ClubVaultNoteContext, _ audience: UserBookAnnotationAudience?) -> Void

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
            .sheet(item: $noteComposerContext) { context in
                ClubVaultNoteSheet(
                    context: context,
                    store: store,
                    copy: copy,
                    onSaved: { audience in
                        onNoteSaved(context, audience)
                    }
                )
                .bookclubSheet([.medium, .large])
            }
    }
}
