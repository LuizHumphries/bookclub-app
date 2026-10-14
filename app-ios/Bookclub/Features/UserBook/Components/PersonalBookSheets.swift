import SwiftUI

/// Every sheet the book screen can present, in their original order: page editor, audience
/// editor (only while the all-notes sheet is not up; that sheet presents its own), all
/// notes, full review and the note composer.
struct PersonalBookSheets: ViewModifier {
    let copy: BookclubCopy
    @Bindable var model: UserBookModel

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: $model.isEditingPage) {
                if let entry = model.entry {
                    BookPageSheet(entry: entry, copy: copy) { page, finish, readAt in
                        await model.save(page: page, readAt: readAt, finishing: finish)
                    }
                    .bookclubSheet([.large])
                }
            }
            .sheet(isPresented: Binding(
                get: { model.isShowingAudiencePicker && !model.isShowingAllNotes },
                set: { model.isShowingAudiencePicker = $0 }
            )) {
                UserBookNoteAudienceEditor(copy: copy, model: model)
                    .bookclubSheet([.medium, .large])
            }
            .sheet(isPresented: $model.isShowingAllNotes) {
                PersonalBookAllNotesSheet(entry: model.entry, copy: copy, model: model)
            }
            .sheet(isPresented: $model.isShowingReview) {
                PersonalBookReviewSheet(
                    title: copy.bookReviewTitle,
                    text: model.entry?.reviewAnnotation.map { $0.text ?? "" },
                    editLabel: copy.bookEditReviewShort,
                    doneLabel: copy.bookNoteAudienceDone,
                    onEdit: {
                        if let review = model.entry?.reviewAnnotation {
                            model.presentComposer(NoteComposerTarget(annotation: review))
                        }
                    },
                    onDone: { model.isShowingReview = false }
                )
            }
            .sheet(item: $model.composerTarget) { target in
                BookNoteComposerSheet(
                    copy: copy,
                    bookTitle: model.entry?.title ?? "",
                    editing: target.annotation,
                    canWriteReview: model.entry?.reviewAnnotation == nil,
                    initialKind: target.initialKind,
                    onSave: { text, kind, sharesWithCommunity in
                        await model.saveNote(
                            text,
                            kind: kind,
                            sharesWithCommunity: sharesWithCommunity,
                            editing: target.annotation
                        )
                    },
                    onEditExistingReview: {
                        if let review = model.entry?.reviewAnnotation {
                            model.composerTarget = NoteComposerTarget(annotation: review)
                        }
                    }
                )
                .bookclubSheet([.medium, .large])
            }
    }
}
