import SwiftUI

/// The Notes tab: loading, failed, empty or the (capped) rows, then the write action and,
/// when there is more, "view more".
struct PersonalBookNotesCard: View {
    let entry: LibraryBook
    let copy: BookclubCopy
    @Bindable var model: UserBookModel

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                if !entry.notesLoaded {
                    if model.notesLoadFailed {
                        BookclubNotice(text: copy.bookLoadFailed, isError: true)
                        Button(copy.libraryRetry) { Task { await model.loadNotes() } }
                            .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                    } else {
                        BookclubNotice(text: copy.bookNotesLoading, leading: .progress)
                    }
                } else if entry.notes.isEmpty {
                    Text(copy.bookNotesEmpty)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                } else {
                    PersonalBookNoteRows(entry: entry, limit: UserBookModel.noteCap, copy: copy, model: model)
                }

                if entry.notes.isEmpty {
                    Button(copy.bookCreateNote) { model.composerTarget = NoteComposerTarget(annotation: nil) }
                        .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md, fullWidth: true))
                        .disabled(!entry.notesLoaded || model.isWorking)
                        .accessibilityIdentifier("note.create")
                } else {
                    PersonalBookAnnotationFooter(
                        writeLabel: copy.bookWriteNote,
                        writeID: "note.create",
                        viewMoreLabel: copy.bookViewMore,
                        viewMoreID: "notes.see-all",
                        isEnabled: entry.notesLoaded && !model.isWorking,
                        onWrite: { model.composerTarget = NoteComposerTarget(annotation: nil) },
                        onViewMore: entry.notes.count > UserBookModel.noteCap ? { model.isShowingAllNotes = true } : nil
                    )
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .disabled(model.isWorking)
        }
    }
}
