import SwiftUI

extension UserBookView {
    @ViewBuilder
    func notesSection(_ entry: LibraryBook) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            notesHeader(entry)

            Picker(copy.bookNotesTitle, selection: $annotationTab) {
                Text(copy.bookTabNotes).tag(UserBookAnnotationKind.note)
                Text(copy.bookTabReviews).tag(UserBookAnnotationKind.review)
            }
            .pickerStyle(.segmented)
            .accessibilityIdentifier("annotations.tab")

            if annotationTab == .review {
                reviewCard(entry)
            } else {
                BookclubCard(padding: BookclubSpace.cardPadding) {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                        if !entry.notesLoaded {
                            if notesLoadFailed {
                                BookclubNotice(text: copy.bookLoadFailed, isError: true)
                                Button(copy.libraryRetry) { Task { await loadNotes() } }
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
                            noteRows(entry, limit: Self.noteCap)
                        }

                        if entry.notes.isEmpty {
                            Button(copy.bookCreateNote) {
                                composerTarget = NoteComposerTarget(annotation: nil)
                            }
                            .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md, fullWidth: true))
                            .disabled(!entry.notesLoaded || isWorking)
                            .accessibilityIdentifier("note.create")
                        } else {
                            annotationFooter(
                                viewMore: entry.notes.count > Self.noteCap
                                    ? { isShowingAllNotes = true } : nil,
                                viewMoreID: "notes.see-all",
                                writeLabel: copy.bookWriteNote,
                                writeID: "note.create",
                                isEnabled: entry.notesLoaded && !isWorking
                            ) { composerTarget = NoteComposerTarget(annotation: nil) }
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .disabled(isWorking)
                }
            }
        }
        .confirmationDialog(
                isDeletingReview ? copy.bookDeleteReviewTitle : copy.bookDeleteNoteTitle,
                isPresented: Binding(
                    get: { isConfirmingNoteDelete && !isShowingAllNotes },
                    set: { isConfirmingNoteDelete = $0 }
                ),
                titleVisibility: .visible
            ) {
                noteDeleteDialogActions()
            } message: {
                Text(isDeletingReview ? copy.bookDeleteReviewBody : copy.bookDeleteNoteBody)
            }
    }

    // MARK: Review

    var isDeletingReview: Bool {
        guard let id = noteToDelete?.annotationID else { return false }
        return entry?.reviewAnnotation?.annotationId == id
    }

    /// The review clamped to a fixed height; overflow fades into the card instead of cutting off.
    private func reviewPreview(_ text: String, accent: BookclubAccent) -> some View {
        Text(text)
            .bookclubText(.bodyMdStrong)
            .foregroundStyle(accent.ink)
            .multilineTextAlignment(.leading)
            .fixedSize(horizontal: false, vertical: true)
            .background(
                GeometryReader { proxy in
                    Color.clear.preference(key: ReviewHeightKey.self, value: proxy.size.height)
                }
            )
            .frame(maxWidth: .infinity, maxHeight: BookclubReviewMetric.previewMaxHeight, alignment: .topLeading)
            .clipped()
            .overlay(alignment: .bottom) {
                if reviewFullHeight > BookclubReviewMetric.previewMaxHeight {
                    LinearGradient(
                        colors: [accent.fill.opacity(0), accent.fill],
                        startPoint: .top,
                        endPoint: .bottom
                    )
                    .frame(height: BookclubReviewMetric.previewFadeHeight)
                    .allowsHitTesting(false)
                }
            }
            .onPreferenceChange(ReviewHeightKey.self) { reviewFullHeight = $0 }
            .contentShape(Rectangle())
    }

    /// The write action first, "view more" (only when there is more) under it.
    private func annotationFooter(
        viewMore: (() -> Void)?,
        viewMoreID: String,
        writeLabel: String,
        writeID: String,
        isEnabled: Bool,
        write: @escaping () -> Void
    ) -> some View {
        BookclubActionGroup {
            Button(writeLabel, action: write)
                .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                .disabled(!isEnabled)
                .accessibilityIdentifier(writeID)
            if let viewMore {
                Button(copy.bookViewMore, action: viewMore)
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                    .accessibilityIdentifier(viewMoreID)
            }
        }
    }

    /// The reader's one review, on the Reviews tab with an emphasized card. Tapping the text
    /// edits it; the kind itself never changes. Before one exists the tab invites writing it.
    @ViewBuilder
    private func reviewCard(_ entry: LibraryBook) -> some View {
        if let review = entry.reviewAnnotation {
            let accent = BookclubAccent.lagoon
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubCard(padding: BookclubSpace.stackSm, fill: accent.fill) {
                    VStack(alignment: .leading, spacing: 0) {
                        HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                            Button {
                                composerTarget = NoteComposerTarget(annotation: review)
                            } label: {
                                reviewPreview(review.text ?? "", accent: accent)
                            }
                            .buttonStyle(BookclubPressStyle())
                            .accessibilityHint(copy.bookReviewEdit)
                            .accessibilityIdentifier("review.edit")

                            Button {
                                noteToDelete = BookNoteDeletion(
                                    index: 0,
                                    notes: entry.notes,
                                    annotationID: review.annotationId
                                )
                                isConfirmingNoteDelete = true
                            } label: {
                                Image(systemName: "trash")
                                    .bookclubIcon(BookclubIcon.sm)
                                    .foregroundStyle(accent.ink)
                                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                                    .contentShape(Rectangle())
                            }
                            .buttonStyle(BookclubPressStyle(scale: 0.9))
                            .disabled(isWorking)
                            .accessibilityLabel(copy.bookDeleteReview)
                        }

                        audienceChip(
                            for: review,
                            audience: review.audience,
                            accent: accent,
                            in: entry
                        )

                        annotationFooter(
                            viewMore: reviewFullHeight > BookclubReviewMetric.previewMaxHeight
                                ? { isShowingReview = true } : nil,
                            viewMoreID: "review.see-all",
                            writeLabel: copy.bookEditReviewShort,
                            writeID: "review.write",
                            isEnabled: !isWorking
                        ) { composerTarget = NoteComposerTarget(annotation: review) }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
            }
        } else {
            BookclubCard(padding: BookclubSpace.cardPadding) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.bookReviewsEmpty)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)

                    Button(copy.bookCreateReview) {
                        composerTarget = NoteComposerTarget(annotation: nil, initialKind: .review)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md, fullWidth: true))
                    .disabled(!entry.notesLoaded || isWorking)
                    .accessibilityIdentifier("review.create")
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
    }

    @ViewBuilder
    func reactionsSection(_ entry: LibraryBook) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: copy.reactionsTitle)

            NavigationLink(value: AppRoute.reactions(
                ReactionsRoute(userBookID: entry.id, initialScope: .yours)
            )) {
                ClubReactionsCard(label: copy.reactionsSeeAll)
            }
            .buttonStyle(BookclubPressStyle())
            .accessibilityLabel(copy.reactionsSeeAll)
            .accessibilityIdentifier("reactions.open")

        }
    }
}
