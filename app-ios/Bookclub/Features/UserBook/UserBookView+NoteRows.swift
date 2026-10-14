import SwiftUI

extension UserBookView {
    static let noteCap = 3

    /// Delete confirmation for a note or the review. Inline it presents while the all-notes
    /// sheet is down; the sheet carries its own copy for while it is up.
    func noteDeleteDialog(inAllNotes: Bool) -> PersonalBookDeleteNoteDialog {
        let deletingReview = !inAllNotes && isDeletingReview
        return PersonalBookDeleteNoteDialog(
            isPresented: Binding(
                get: { isConfirmingNoteDelete && (isShowingAllNotes == inAllNotes) },
                set: { isConfirmingNoteDelete = $0 }
            ),
            title: deletingReview ? copy.bookDeleteReviewTitle : copy.bookDeleteNoteTitle,
            confirmLabel: isDeletingReview ? copy.bookDeleteReview : copy.bookDeleteNote,
            cancelLabel: copy.bookCancel,
            message: deletingReview ? copy.bookDeleteReviewBody : copy.bookDeleteNoteBody,
            canConfirm: noteToDelete != nil,
            onConfirm: { confirmNoteDelete() },
            onCancel: { noteToDelete = nil }
        )
    }

    private func confirmNoteDelete() {
        guard let deletion = noteToDelete else { return }
        let wasReview = isDeletingReview
        noteToDelete = nil
        run(
            confirming: true,
            successMessage: wasReview ? copy.bookReviewDeleted : copy.bookNoteDeleted,
            failureMessage: wasReview ? copy.bookReviewDeleteFailed : copy.bookNoteDeleteFailed,
            showsFailureToast: true
        ) {
            try await store.deleteNote(deletion, for: bookID)
        }
    }

    @ViewBuilder
    func noteRows(_ entry: LibraryBook, limit: Int?) -> some View {
        let textAnnotations = entry.noteAnnotations.filter { $0.kind == .note && $0.text != nil }
        let visible = Array(entry.notes.enumerated()).prefix(limit ?? entry.notes.count)
        ForEach(Array(visible), id: \.offset) { index, note in
            noteRow(
                note,
                index: index,
                annotation: textAnnotations.indices.contains(index) ? textAnnotations[index] : nil,
                in: entry
            )
        }
    }

    func loadNotes() async {
        notesLoadFailed = false
        do {
            try await store.loadBookDetails(id: bookID)
        } catch is CancellationError {
            return
        } catch {
            notesLoadFailed = true
        }
    }

    private func noteRow(
        _ note: String,
        index: Int,
        annotation: APIUserBookAnnotation?,
        in entry: LibraryBook
    ) -> some View {
        let audience = annotation?.audience ?? .allClubs
        let accent = noteAccent(for: audience)
        return PersonalBookNoteCard(
            text: note,
            accent: accent,
            deleteLabel: copy.bookDeleteNote,
            isWorking: isWorking,
            onDelete: {
                noteToDelete = BookNoteDeletion(
                    index: index,
                    notes: entry.notes,
                    annotationID: annotation?.annotationId
                )
                isConfirmingNoteDelete = true
            },
            audienceChip: {
                audienceChip(for: annotation, audience: audience, accent: accent, in: entry)
            }
        )
    }

    /// The audience colours the note: moss for All clubs, amber for chosen clubs, cobalt
    /// for private. The note text carries the colour; the audience control stays quiet.
    private func noteAccent(for audience: UserBookAnnotationAudience) -> BookclubAccent {
        switch audience.visibility {
        case .allClubs: .moss
        case .private, .unknown: .cobalt
        case .club: .amber
        }
    }

    /// Legacy notes without a stable annotation id are read-only because the PATCH
    /// endpoints need it.
    func audienceChip(
        for annotation: APIUserBookAnnotation?,
        audience: UserBookAnnotationAudience,
        accent: BookclubAccent,
        in entry: LibraryBook
    ) -> some View {
        let label = chipLabel(audience: audience, shared: annotation?.sharedWithCommunity ?? false)
        return PersonalBookAudienceChip(
            label: label,
            symbol: privacySymbol(for: audience),
            accent: accent,
            isDisabled: isWorking || annotation == nil,
            changeLabel: copy.bookNoteAudienceChange,
            accessibilityValue: copy.bookNoteAudienceAccessibility(label),
            identifier: "note.audience.\(annotation?.annotationId ?? "legacy")",
            onTap: {
                openAudiencePicker(
                    selection: audience,
                    shared: annotation?.sharedWithCommunity ?? false,
                    annotationID: annotation?.annotationId,
                    for: entry
                )
            }
        )
    }

    private func chipLabel(audience: UserBookAnnotationAudience, shared: Bool) -> String {
        let base: String
        switch audience.visibility {
        case .allClubs: base = copy.bookNoteAudienceAllClubs
        case .private, .unknown: base = copy.bookNoteAudienceOnlyMe
        case .club:
            base = audience.clubBookIDs.count == 1
                ? copy.bookNoteAudienceOneClub
                : copy.bookNoteAudienceCount(audience.clubBookIDs.count)
        }
        let isPrivate: Bool
        switch audience.visibility {
        case .private, .unknown: isPrivate = true
        case .allClubs, .club: isPrivate = false
        }
        return shared && !isPrivate ? base + copy.bookNoteAudienceAnonymousSuffix : base
    }
}
