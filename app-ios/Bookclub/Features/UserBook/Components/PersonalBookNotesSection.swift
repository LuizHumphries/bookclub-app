import SwiftUI

/// "Notes and Reviews": heading, the Notes | Reviews switch, and whichever card the switch
/// selects.
struct PersonalBookNotesSection: View {
    let entry: LibraryBook
    let copy: BookclubCopy
    @Bindable var model: UserBookModel

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(copy.bookNotesTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .accessibilityAddTraits(.isHeader)

            Picker(copy.bookNotesTitle, selection: $model.annotationTab) {
                Text(copy.bookTabNotes).tag(UserBookAnnotationKind.note)
                Text(copy.bookTabReviews).tag(UserBookAnnotationKind.review)
            }
            .pickerStyle(.segmented)
            .accessibilityIdentifier("annotations.tab")

            if model.annotationTab == .review {
                if let review = entry.reviewAnnotation {
                    PersonalBookReviewPreview(review: review, entry: entry, copy: copy, model: model)
                } else {
                    PersonalBookReviewEmpty(
                        emptyText: copy.bookReviewsEmpty,
                        createLabel: copy.bookCreateReview,
                        canWrite: entry.notesLoaded && !model.isWorking,
                        onCreate: { model.composerTarget = NoteComposerTarget(annotation: nil, initialKind: .review) }
                    )
                }
            } else {
                PersonalBookNotesCard(entry: entry, copy: copy, model: model)
            }
        }
        .modifier(PersonalBookDeleteNoteDialog(copy: copy, model: model, inAllNotes: false))
    }
}
