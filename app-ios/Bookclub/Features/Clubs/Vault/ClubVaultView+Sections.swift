import SwiftUI

extension ClubVaultView {
    /// One review per member: once the reader has one, the review tab edits it.
    private var viewerHasReview: Bool { localBook?.reviewAnnotation != nil }

    var addActionLabel: String {
        switch vaultTab {
        case .note: copy.clubVaultAddNote
        case .review: viewerHasReview ? copy.bookEditReviewShort : copy.clubVaultAddReview
        }
    }

    /// Members who have something to show on the selected tab. Rating-only members stay
    /// on Notes (as "still reading" / stars) so the roster does not vanish; the Reviews
    /// tab lists only those who wrote one.
    var tabEntries: [APIClubBookShared] {
        entries.filter { entry in
            let hasReview = entry.annotations.contains { $0.isReview && !$0.notesRestricted && $0.text != nil }
            switch vaultTab {
            case .review: return hasReview
            case .note: return !hasReview || entry.annotations.contains { !$0.isReview } || entry.annotations.isEmpty
            }
        }
    }

    @ViewBuilder
    var notesSectionHeader: some View {
        HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.stackSm) {
            Image(systemName: "quote.bubble")
                .bookclubIcon(BookclubIcon.lg)
                .foregroundStyle(BookclubGrade.goldDeep)
                .accessibilityHidden(true)

            Text(copy.bookNotesTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .accessibilityAddTraits(.isHeader)

            Spacer(minLength: 0)

            if let localBook {
                Button {
                    preparingFromEmptyState = false
                    prepareNoteComposer(for: localBook, kind: vaultTab)
                } label: {
                    Text(addActionLabel)
                }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .text,
                        size: .sm,
                        fullWidth: false,
                        isLoading: isPreparingNote && !preparingFromEmptyState
                    )
                )
                .accessibilityHint(copy.bookNoteAudienceTitle)
                .accessibilityIdentifier(vaultTab == .review ? "club.review.create" : "club.note.create")
            }
        }
    }

    /// Everything the reader can do with this book is one group, so it stacks on the
    /// component rhythm rather than the page-section rhythm that separates the header,
    /// the verdict, and the vault. Hierarchy stays in the variants: at most one solid
    /// action leads and its alternative sits directly beneath it, close enough to read
    /// as the same decision.
    @ViewBuilder
    func actions(_ book: APIClubBook) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            if needsSharedReadingSelection {
                NavigationLink(value: AppRoute.sharedReading(clubID)) {
                    Label(copy.sharedReadingLinkProgress, systemImage: "link")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
                .accessibilityHint(copy.sharedReadingPending)
            }

            if libraryProjectionUnavailable {
                libraryProjectionRecovery
            } else if let localBook {
                if needsLibraryHydration {
                    libraryHydrationRecovery
                } else if !needsSharedReadingSelection {
                    if localBook.status == .completed || localBook.status == .abandoned {
                        NavigationLink(value: AppRoute.book(localBook.id)) {
                            Label(copy.bookStartAgain, systemImage: "book.closed")
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
                    } else {
                        ClubVaultProgress(entry: localBook, copy: copy) {
                            pageError = nil
                            isEditingPage = true
                        }
                        .accessibilityFocused($accessibilityFocus, equals: .personalProgress)
                    }
                }
            } else if needsLibraryHydration {
                // A confirmed Club reading means the server already owns the
                // corresponding personal record. If the library refresh missed it,
                // never offer Add or a page editor that could create a second record.
                libraryHydrationRecovery
            } else {
                addToLibraryAction(for: book)
            }

            // The page editor lives in the progress card above, so its failure belongs
            // inside the same group instead of a page-section away from what failed.
            if let pageError {
                BookclubNotice(text: pageError, isError: true)
            }
        }
    }

    @ViewBuilder
    private var libraryProjectionRecovery: some View {
        if store.isInitialLoad || store.isLoading {
            Text(copy.libraryLoading)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .frame(maxWidth: .infinity, alignment: .leading)
        } else {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(text: copy.libraryLoadFailed, isError: true)
                Button(copy.libraryRetry) {
                    Task { _ = await store.reload() }
                }
                .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
            }
        }
    }

    /// Stale-projection recovery, shared by the two branches that can reach it.
    private var libraryHydrationRecovery: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubNotice(text: copy.libraryLoadFailed, isError: true)
            Button(copy.libraryRetry) {
                Task { _ = await store.reload() }
            }
            .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
            .disabled(store.isLoading)
        }
    }

    @ViewBuilder
    private func addToLibraryAction(for book: APIClubBook) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            if let addToLibraryError {
                BookclubNotice(text: addToLibraryError, isError: true)
            }

            Text(copy.clubVaultPersonalEditBody)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            Button {
                Task { await addToLibrary(book) }
            } label: {
                Text(isAddingToLibrary ? copy.clubVaultAddingToLibrary : copy.clubVaultAddToLibrary)
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(
                BookclubButtonStyle(
                    variant: needsSharedReadingSelection ? .tonal : .solid,
                    size: needsSharedReadingSelection ? .md : .lg,
                    isLoading: isAddingToLibrary
                )
            )
            .disabled(
                isAddingToLibrary ||
                    book.book.source != "google_books" ||
                    book.book.externalId?.isEmpty != false
            )
        }
    }

    func header(_ book: APIClubBook) -> some View {
        HStack(alignment: .top, spacing: BookclubSpace.stackMd) {
            BookclubCover(title: book.book.title, url: book.book.coverURL, size: .hero)

            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                Text(book.book.title)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
                    .accessibilityFocused($accessibilityFocus, equals: .bookState)

                Text(book.book.authorLine)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                if book.typedState == .archived {
                    BookclubStatusBadge(label: copy.clubArchivedBook, tone: .neutral)
                } else if book.typedState == .pastRead {
                    BookclubStatusBadge(label: copy.clubReadingFinished, tone: .progress)
                } else if case .unknown = book.typedState {
                    BookclubStatusBadge(label: copy.clubBookStateUnavailable, tone: .neutral)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    @ViewBuilder
    func managementMenu(for book: APIClubBook) -> some View {
        Menu {
            switch book.typedState {
            case .available:
                if !isSharedReadingBook {
                    Button(copy.clubBookFinishAction) {
                        isShowingFinishConfirmation = true
                    }
                    Button(copy.clubBookGraceAction) {
                        isShowingGraceConfirmation = true
                    }
                }
                Button(copy.clubBookArchiveAction) {
                    beginArchive(book)
                }
                Button(copy.clubBookDeleteAction, role: .destructive) {
                    beginDelete(book)
                }
            case .archived:
                Button(copy.clubBookUnarchiveAction) {
                    beginUnarchive(book)
                }
                Button(copy.clubBookDeleteAction, role: .destructive) {
                    beginDelete(book)
                }
            case .pastRead:
                Button(copy.clubBookDeleteAction, role: .destructive) {
                    beginDelete(book)
                }
            case .unknown:
                EmptyView()
            }
        } label: {
            Image(systemName: "ellipsis")
                .bookclubIcon(BookclubIcon.md)
                .foregroundStyle(BookclubColor.primary)
                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
        }
        .disabled(managementIsWorking)
        .accessibilityLabel(
            copy.clubBookManagementMenuAccessibility(book.book.title, book.typedState)
        )
    }
}
