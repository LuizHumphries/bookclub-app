import SwiftUI

/// The reader's notes, newest first, capped at `limit` when one is given. Each row is a
/// note card whose audience control opens the audience editor.
struct PersonalBookNoteRows: View {
    let entry: LibraryBook
    let limit: Int?
    let copy: BookclubCopy
    @Bindable var model: UserBookModel

    var body: some View {
        let textAnnotations = entry.noteAnnotations.filter { $0.kind == .note && $0.text != nil }
        let visible = Array(entry.notes.enumerated()).prefix(limit ?? entry.notes.count)
        ForEach(Array(visible), id: \.offset) { index, note in
            let annotation = textAnnotations.indices.contains(index) ? textAnnotations[index] : nil
            let audience = annotation?.audience ?? .allClubs
            let accent = audience.noteAccent
            PersonalBookNoteCard(
                text: note,
                accent: accent,
                deleteLabel: copy.bookDeleteNote,
                isWorking: model.isWorking,
                onDelete: {
                    model.askToDelete(noteAt: index, notes: entry.notes, annotationID: annotation?.annotationId)
                },
                audienceChip: {
                    PersonalBookAudienceChip(
                        annotation: annotation,
                        audience: audience,
                        accent: accent,
                        entry: entry,
                        copy: copy,
                        model: model
                    )
                }
            )
        }
    }
}
