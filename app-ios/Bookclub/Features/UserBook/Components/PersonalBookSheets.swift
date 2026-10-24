import SwiftUI

/// Every sheet the book screen can present: page editor, full review and the Review editor.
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
            .sheet(isPresented: $model.isShowingReview) {
                PersonalBookReviewSheet(
                    title: copy.bookReviewTitle,
                    text: model.entry?.reviewAnnotation.map { $0.text ?? "" },
                    editLabel: copy.bookEditReviewShort,
                    doneLabel: copy.bookReviewDone,
                    onEdit: {
                        if let review = model.entry?.reviewAnnotation {
                            model.presentComposer(ReviewEditorTarget(annotation: review))
                        }
                    },
                    onDone: { model.isShowingReview = false }
                )
            }
            .sheet(item: $model.composerTarget) { target in
                ReviewEditorSheet(
                    copy: copy,
                    bookTitle: model.entry?.title ?? "",
                    editing: target.annotation,
                    onSave: { text, sharesAnonymously in
                        await model.saveReview(
                            text,
                            sharesAnonymously: sharesAnonymously,
                            editing: target.annotation
                        )
                    },
                    onEditExistingReview: {
                        if let review = model.entry?.reviewAnnotation {
                            model.composerTarget = ReviewEditorTarget(annotation: review)
                        }
                    }
                )
                .bookclubSheet([.medium, .large])
            }
    }
}
