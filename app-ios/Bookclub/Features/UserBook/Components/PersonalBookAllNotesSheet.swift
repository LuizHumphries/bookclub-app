import SwiftUI

/// Every note, uncapped, with a Write shortcut and Done. The audience editor and the delete
/// dialog present from inside its navigation stack, where they always have.
struct PersonalBookAllNotesSheet: View {
    let entry: LibraryBook?
    let copy: BookclubCopy
    @Bindable var model: UserBookModel

    var body: some View {
        NavigationStack {
            ScrollView {
                if let entry {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                        PersonalBookNoteRows(entry: entry, limit: nil, copy: copy, model: model)
                    }
                    .padding(BookclubSpace.containerMargin)
                }
            }
            .background { BookclubNookArtBackground() }
            .navigationTitle(copy.bookNotesAllTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button(copy.bookWriteNote) { model.presentComposer(NoteComposerTarget(annotation: nil)) }
                        .accessibilityIdentifier("notes.write")
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteAudienceDone) { model.isShowingAllNotes = false }
                }
            }
            .modifier(PersonalBookAllNotesPresentations(copy: copy, model: model))
        }
        .bookclubSheet([.large])
    }
}
