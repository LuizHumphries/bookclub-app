import SwiftUI

extension UserBookView {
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
        NavigationStack {
            ScrollView {
                if let review = entry?.reviewAnnotation {
                    Text(review.text ?? "")
                        .bookclubText(.bodyMdStrong)
                        .foregroundStyle(BookclubColor.onSurface)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(BookclubSpace.containerMargin)
                }
            }
            .background { BookclubNookArtBackground() }
            .navigationTitle(copy.bookReviewTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button(copy.bookEditReviewShort) {
                        if let review = entry?.reviewAnnotation {
                            presentComposer(NoteComposerTarget(annotation: review))
                        }
                    }
                    .accessibilityIdentifier("review.sheet.edit")
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteAudienceDone) { isShowingReview = false }
                }
            }
        }
        .bookclubSheet([.medium, .large])
    }

    func allNotesSheet() -> some View {
        NavigationStack {
            ScrollView {
                if let entry {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                        noteRows(entry, limit: nil)
                    }
                    .padding(BookclubSpace.containerMargin)
                }
            }
            .background { BookclubNookArtBackground() }
            .navigationTitle(copy.bookNotesAllTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button(copy.bookWriteNote) { presentComposer(NoteComposerTarget(annotation: nil)) }
                        .accessibilityIdentifier("notes.write")
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteAudienceDone) { isShowingAllNotes = false }
                }
            }
            .sheet(isPresented: Binding(
                get: { isShowingAudiencePicker && isShowingAllNotes },
                set: { isShowingAudiencePicker = $0 }
            )) {
                audienceEditorSheet()
            }
            .confirmationDialog(
                copy.bookDeleteNoteTitle,
                isPresented: Binding(
                    get: { isConfirmingNoteDelete && isShowingAllNotes },
                    set: { isConfirmingNoteDelete = $0 }
                ),
                titleVisibility: .visible
            ) {
                noteDeleteDialogActions()
            } message: {
                Text(copy.bookDeleteNoteBody)
            }
        }
        .bookclubSheet([.large])
    }
}
