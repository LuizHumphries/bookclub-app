import SwiftUI

extension UserBookView {
    func notesSection(_ entry: LibraryBook) -> some View {
        PersonalBookNotesSection(
            heading: copy.bookNotesTitle,
            notesTabLabel: copy.bookTabNotes,
            reviewsTabLabel: copy.bookTabReviews,
            selectedTab: $annotationTab,
            notesCard: { notesCard(entry) },
            reviewCard: { reviewCard(entry) }
        )
        .modifier(noteDeleteDialog(inAllNotes: false))
    }

    private func notesCard(_ entry: LibraryBook) -> some View {
        PersonalBookNotesCard(
            isLoaded: entry.notesLoaded,
            loadFailed: notesLoadFailed,
            hasNotes: !entry.notes.isEmpty,
            hasMoreNotes: entry.notes.count > Self.noteCap,
            isWorking: isWorking,
            loadingText: copy.bookNotesLoading,
            failedText: copy.bookLoadFailed,
            retryLabel: copy.libraryRetry,
            emptyText: copy.bookNotesEmpty,
            createLabel: copy.bookCreateNote,
            writeLabel: copy.bookWriteNote,
            viewMoreLabel: copy.bookViewMore,
            onRetry: { Task { await loadNotes() } },
            onCreate: { composerTarget = NoteComposerTarget(annotation: nil) },
            onViewMore: { isShowingAllNotes = true },
            rows: { noteRows(entry, limit: Self.noteCap) }
        )
    }

    // MARK: Review

    var isDeletingReview: Bool {
        guard let id = noteToDelete?.annotationID else { return false }
        return entry?.reviewAnnotation?.annotationId == id
    }

    /// The reader's one review, on the Reviews tab with an emphasized card. Tapping the text
    /// edits it; the kind itself never changes. Before one exists the tab invites writing it.
    @ViewBuilder
    private func reviewCard(_ entry: LibraryBook) -> some View {
        if let review = entry.reviewAnnotation {
            let accent = BookclubAccent.lagoon
            PersonalBookReviewPreview(
                text: review.text ?? "",
                accent: accent,
                fullHeight: $reviewFullHeight,
                isWorking: isWorking,
                editHint: copy.bookReviewEdit,
                deleteLabel: copy.bookDeleteReview,
                onEdit: { composerTarget = NoteComposerTarget(annotation: review) },
                onDelete: {
                    noteToDelete = BookNoteDeletion(
                        index: 0,
                        notes: entry.notes,
                        annotationID: review.annotationId
                    )
                    isConfirmingNoteDelete = true
                },
                audienceChip: {
                    audienceChip(
                        for: review,
                        audience: review.audience,
                        accent: accent,
                        in: entry
                    )
                },
                footer: {
                    PersonalBookAnnotationFooter(
                        writeLabel: copy.bookEditReviewShort,
                        writeID: "review.write",
                        viewMoreLabel: copy.bookViewMore,
                        viewMoreID: "review.see-all",
                        isEnabled: !isWorking,
                        onWrite: { composerTarget = NoteComposerTarget(annotation: review) },
                        onViewMore: reviewFullHeight > BookclubReviewMetric.previewMaxHeight
                            ? { isShowingReview = true } : nil
                    )
                }
            )
        } else {
            PersonalBookReviewEmpty(
                emptyText: copy.bookReviewsEmpty,
                createLabel: copy.bookCreateReview,
                canWrite: entry.notesLoaded && !isWorking,
                onCreate: { composerTarget = NoteComposerTarget(annotation: nil, initialKind: .review) }
            )
        }
    }

    func reactionsSection(_ entry: LibraryBook) -> some View {
        PersonalBookReactionsLink(
            userBookID: entry.id,
            title: copy.reactionsTitle,
            seeAllLabel: copy.reactionsSeeAll
        )
    }
}
