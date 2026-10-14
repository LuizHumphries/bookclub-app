import SwiftUI

extension UserBookView {
    /// The sheet group, composed from the screen's own sheet bodies.
    var sheets: PersonalBookSheets<some View, some View, some View, some View, some View> {
        PersonalBookSheets(
            isEditingPage: $isEditingPage,
            isShowingAudiencePicker: $isShowingAudiencePicker,
            isShowingAllNotes: $isShowingAllNotes,
            isShowingReview: $isShowingReview,
            composerTarget: $composerTarget,
            page: {
                if let entry {
                    BookPageSheet(entry: entry, copy: copy) { page, finish, readAt in
                        await save(page: page, readAt: readAt, finishing: finish)
                    }
                    .bookclubSheet([.large])
                }
            },
            audience: { audienceEditorSheet() },
            allNotes: { allNotesSheet() },
            review: { reviewSheet() },
            composer: { target in composerSheet(target) }
        )
    }

    func composerSheet(_ target: NoteComposerTarget) -> some View {
        BookNoteComposerSheet(
            copy: copy,
            bookTitle: entry?.title ?? "",
            editing: target.annotation,
            canWriteReview: entry?.reviewAnnotation == nil,
            initialKind: target.initialKind,
            onSave: { text, kind, sharesWithCommunity in
                await saveNote(text, kind: kind, sharesWithCommunity: sharesWithCommunity, editing: target.annotation)
            },
            onEditExistingReview: {
                if let review = entry?.reviewAnnotation {
                    composerTarget = NoteComposerTarget(annotation: review)
                }
            }
        )
        .bookclubSheet([.medium, .large])
    }

    func audienceEditorSheet() -> some View {
        UserBookNoteAudienceEditor(
            copy: copy,
            initialSelection: audiencePickerInitialSelection,
            initialShared: audiencePickerInitialShared,
            options: audienceOptions,
            isLoading: isLoadingAudienceOptions,
            isApplying: isWorking,
            onApply: { selection, shared in
                guard let annotationID = audiencePickerAnnotationID else { return }
                let audienceChanged = selection != audiencePickerInitialSelection
                let sharedChanged = shared != audiencePickerInitialShared
                run(
                    confirming: true,
                    successMessage: copy.bookNotePrivacySaved,
                    failureMessage: copy.bookNotePrivacySaveFailed,
                    showsFailureToast: true,
                    onSuccess: {
                        audiencePickerAnnotationID = nil
                        isShowingAudiencePicker = false
                    }
                ) {
                    // One PATCH carries both fields; a private note can never be shared, so the
                    // flag is omitted there (the server clears it).
                    let isPrivate = selection.visibility == .private
                    let sharedToSend: Bool? = isPrivate ? nil : (sharedChanged || audienceChanged && shared ? shared : nil)
                    if audienceChanged || sharedToSend != nil {
                        try await store.updateNoteAudience(
                            selection,
                            sharedWithCommunity: sharedToSend,
                            annotationID: annotationID,
                            for: bookID
                        )
                    }
                }
            }
        )
        .bookclubSheet([.medium, .large])
    }

    /// Composer from inside a "view more" sheet: dismiss it first, since one presenter cannot
    /// stack a second sheet over a sibling.
    private func presentComposer(_ target: NoteComposerTarget) {
        guard isShowingAllNotes || isShowingReview else {
            composerTarget = target
            return
        }
        isShowingAllNotes = false
        isShowingReview = false
        Task {
            try? await Task.sleep(for: .milliseconds(400))
            composerTarget = target
        }
    }

    func reviewSheet() -> some View {
        PersonalBookReviewSheet(
            title: copy.bookReviewTitle,
            text: entry?.reviewAnnotation.map { $0.text ?? "" },
            editLabel: copy.bookEditReviewShort,
            doneLabel: copy.bookNoteAudienceDone,
            onEdit: {
                if let review = entry?.reviewAnnotation {
                    presentComposer(NoteComposerTarget(annotation: review))
                }
            },
            onDone: { isShowingReview = false }
        )
    }

    func allNotesSheet() -> some View {
        PersonalBookAllNotesSheet(
            title: copy.bookNotesAllTitle,
            writeLabel: copy.bookWriteNote,
            doneLabel: copy.bookNoteAudienceDone,
            hasEntry: entry != nil,
            onWrite: { presentComposer(NoteComposerTarget(annotation: nil)) },
            onDone: { isShowingAllNotes = false },
            presentations: PersonalBookAllNotesPresentations(
                isShowingAudience: Binding(
                    get: { isShowingAudiencePicker && isShowingAllNotes },
                    set: { isShowingAudiencePicker = $0 }
                ),
                audience: { audienceEditorSheet() },
                deleteDialog: noteDeleteDialog(inAllNotes: true)
            ),
            rows: {
                if let entry { noteRows(entry, limit: nil) }
            }
        )
    }
}
