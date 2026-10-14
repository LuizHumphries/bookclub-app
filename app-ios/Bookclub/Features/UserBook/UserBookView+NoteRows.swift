import SwiftUI

extension UserBookView {
    func notesHeader(_ entry: LibraryBook) -> some View {
        Text(copy.bookNotesTitle)
            .bookclubText(.headlineLg)
            .foregroundStyle(BookclubColor.onSurface)
            .accessibilityAddTraits(.isHeader)
    }

    static let noteCap = 3

    @ViewBuilder
    func noteDeleteDialogActions() -> some View {
        if let deletion = noteToDelete {
            Button(isDeletingReview ? copy.bookDeleteReview : copy.bookDeleteNote, role: .destructive) {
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
        }
        Button(copy.bookCancel, role: .cancel) { noteToDelete = nil }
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

    @ViewBuilder
    private func noteRow(
        _ note: String,
        index: Int,
        annotation: APIUserBookAnnotation?,
        in entry: LibraryBook
    ) -> some View {
        let firstLineHeight = noteFirstLineHeight
        let audience = annotation?.audience ?? .allClubs
        let accent = noteAccent(for: audience)
        HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
            VStack(alignment: .leading, spacing: 0) {
                Text(note)
                    .bookclubText(.bodyMdStrong)
                    .foregroundStyle(accent.ink)
                    .fixedSize(horizontal: false, vertical: true)

                audienceChip(for: annotation, audience: audience, accent: accent, in: entry)
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            Button {
                noteToDelete = BookNoteDeletion(
                    index: index,
                    notes: entry.notes,
                    annotationID: annotation?.annotationId
                )
                isConfirmingNoteDelete = true
            } label: {
                // Quiet by default: a destructive action should not out-shout the note
                // it belongs to. The confirmation dialog carries the weight.
                Image(systemName: "trash")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(accent.ink)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .contentShape(Rectangle())
            }
            .buttonStyle(BookclubPressStyle(scale: 0.9))
            .disabled(isWorking)
            .accessibilityLabel(copy.bookDeleteNote)
            .alignmentGuide(.top) { _ in
                (BookclubSpace.tapTarget - firstLineHeight) / 2
            }
        }
        .padding(BookclubSpace.stackSm)
        .background(accent.fill)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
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

    /// Always-visible audience of one note. Tapping opens the audience editor; legacy notes
    /// without a stable annotation id are read-only because the PATCH endpoints need it.
    /// A quiet text control under the note: no fill or outline, so the note stays the focus.
    func audienceChip(
        for annotation: APIUserBookAnnotation?,
        audience: UserBookAnnotationAudience,
        accent: BookclubAccent,
        in entry: LibraryBook
    ) -> some View {
        let label = chipLabel(audience: audience, shared: annotation?.sharedWithCommunity ?? false)
        return Button {
            openAudiencePicker(
                selection: audience,
                shared: annotation?.sharedWithCommunity ?? false,
                annotationID: annotation?.annotationId,
                for: entry
            )
        } label: {
            HStack(spacing: BookclubSpace.micro) {
                Image(systemName: privacySymbol(for: audience))
                    .bookclubIcon(BookclubIcon.sm)
                Text(label)
                    .bookclubText(.labelSm)
                    .fixedSize(horizontal: false, vertical: true)
                Image(systemName: "chevron.down")
                    .bookclubIcon(BookclubIcon.sm)
            }
            .foregroundStyle(accent.ink)
            .frame(minHeight: BookclubSpace.tapTarget)
            .contentShape(Rectangle())
        }
        .buttonStyle(BookclubPressStyle())
        .disabled(isWorking || annotation == nil)
        .accessibilityLabel(copy.bookNoteAudienceChange)
        .accessibilityValue(copy.bookNoteAudienceAccessibility(label))
        .accessibilityIdentifier("note.audience.\(annotation?.annotationId ?? "legacy")")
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
