import SwiftUI

extension UserBookView {
    @ViewBuilder
    func content(_ entry: LibraryBook) -> some View {
        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
            topSection(entry)

            pendingImportedReadingsSection(entry)

            if entry.isFinished {
                finishedPanel(entry)
            } else {
                progressPanel(entry)
            }

            if !entry.previousReadings.isEmpty {
                readingHistorySection(entry)
            }

            ratingSection(entry)

            if let community = entry.book.communityRating {
                BookclubCommunityRating(rating: community, language: settings.language)
            }

            notesSection(entry)

            reactionsSection(entry)

            if let record = entry.record {
                ProgressHistorySection(
                    recordID: record.id,
                    refreshToken: record.updatedAt,
                    store: store
                )
            }

            if let errorMessage {
                BookclubNotice(text: errorMessage, isError: true)
            }
        }
        .confirmationDialog(
            copy.bookDeleteReadingTitle(pendingReadingPeriod),
            isPresented: $isConfirmingReadingDelete,
            titleVisibility: .visible
        ) {
            if let record = readingRecordToDelete {
                Button(copy.bookDeleteReadingConfirm, role: .destructive) {
                    let recordID = record.id
                    readingRecordToDelete = nil
                    run(
                        confirming: true,
                        successMessage: copy.bookReadingDeleted,
                        failureMessage: copy.bookReadingDeleteFailed
                    ) {
                        try await store.deleteReadingRecord(recordID: recordID)
                    }
                }
            }
            Button(copy.bookCancel, role: .cancel) {}
        } message: {
            Text(copy.bookDeleteReadingBody)
        }
    }

    @ViewBuilder
    private func pendingImportedReadingsSection(_ entry: LibraryBook) -> some View {
        let records = entry.record.map { current in
            [current] + entry.history.filter { $0.id != current.id }
        } ?? entry.history
        let pendingRecords = records.filter(\.confirmationPending)
        if !pendingRecords.isEmpty {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                ForEach(pendingRecords) { record in
                    BookclubCard(padding: BookclubSpace.cardPadding, fill: BookclubColor.tertiaryTint10) {
                        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                            Label(copy.bookImportedReadingPendingTitle, systemImage: "arrow.down.doc")
                                .bookclubText(.headlineSm)
                                .foregroundStyle(BookclubColor.onSurface)

                            Text(copy.bookImportedReadingPendingBody)
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)

                            BookclubActionGroup {
                                Button(copy.bookConfirmImportedReading) {
                                    run(
                                        confirming: true,
                                        successMessage: copy.bookImportedReadingConfirmed,
                                        failureMessage: copy.bookImportedReadingConfirmFailed,
                                        showsFailureToast: true
                                    ) {
                                        try await store.confirmImportedReadingRecord(recordID: record.id)
                                    }
                                }
                                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                                .disabled(isWorking)

                                Button(copy.bookRejectImportedReading, role: .destructive) {
                                    readingRecordToDelete = record
                                    isConfirmingReadingDelete = true
                                }
                                .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                                .disabled(isWorking)
                            }
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }
            }
        }
    }

    @ViewBuilder
    private func topSection(_ entry: LibraryBook) -> some View {
        if let club = store.connectedClub(for: entry) {
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                BookclubClubTape(clubName: club.name, activity: tapeActivity(for: entry))
                    .accessibilityLabel(copy.bookReadingWithClubAccessibility(club.name))

                header(entry)
            }
        } else {
            header(entry)
        }
    }

    private func tapeActivity(for entry: LibraryBook) -> BookclubClubTape.Activity {
        switch entry.status {
        case .reading: .reading
        case .none, .paused, .completed, .abandoned, .unknown: .inactive
        }
    }

    // MARK: Header

    @ViewBuilder
    private func header(_ entry: LibraryBook) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            HStack(spacing: 0) {
                Button {
                    dismiss()
                } label: {
                    Image(systemName: "chevron.left")
                        .bookclubIcon(BookclubIcon.sm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                        .contentShape(Rectangle())
                }
                .buttonStyle(BookclubPressStyle(scale: 0.9))
                .accessibilityLabel(copy.backAction)

                Spacer(minLength: 0)

                Menu {
                    ForEach(actions(for: entry), id: \.self) { action in
                        Button {
                            if action == .didNotFinish {
                                isConfirmingDidNotFinish = true
                                return
                            }
                            run(confirming: action != .transition(.complete)) {
                                switch action {
                                case .transition(let move):
                                    let updated = try await store.transition(id: bookID, to: move)
                                    if move == .complete, updated?.isFinished == true {
                                        isShowingFinishCelebration = true
                                    }
                                case .readAgain, .startAgain:
                                    try await store.startReading(id: bookID)
                                case .didNotFinish:
                                    break
                                }
                            }
                        } label: {
                            Label(label(for: action), systemImage: symbol(for: action))
                        }
                    }

                    Divider()

                    Button(copy.bookRemove, systemImage: "trash", role: .destructive) {
                        isConfirmingRemove = true
                    }
                } label: {
                    Image(systemName: "ellipsis")
                        .bookclubIcon(BookclubIcon.sm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                        .contentShape(Rectangle())
                        .opacity(isWorking ? 0 : 1)
                        .overlay {
                            if isWorking {
                                ProgressView()
                                    .tint(BookclubColor.primary)
                            }
                        }
                        .animation(BookclubMotion.standard, value: isWorking)
                }
                .menuOrder(.fixed)
                .disabled(isWorking)
                .accessibilityLabel(copy.bookMoreActions)
                .confirmationDialog(
                    copy.bookDidNotFinish,
                    isPresented: $isConfirmingDidNotFinish,
                    titleVisibility: .visible
                ) {
                    Button(copy.bookDidNotFinishConfirm, role: .destructive) {
                        run(
                            confirming: true,
                            successMessage: copy.bookCompletionCorrected,
                            failureMessage: copy.bookCompletionCorrectionFailed
                        ) {
                            try await store.correctMistakenCompletion(id: bookID)
                        }
                    }
                    Button(copy.bookCancel, role: .cancel) {}
                } message: {
                    Text(copy.bookDidNotFinishBody)
                }
                .confirmationDialog(
                    copy.bookRemoveTitle,
                    isPresented: $isConfirmingRemove,
                    titleVisibility: .visible
                ) {
                    Button(copy.bookRemoveConfirm, role: .destructive) {
                        run {
                            try await store.remove(id: bookID)
                            dismiss()
                        }
                    }
                    Button(copy.bookCancel, role: .cancel) {}
                } message: {
                    Text(copy.bookRemoveBody)
                }
            }
            // The two glyphs are 44pt targets around 17pt marks; pulling the row out by
            // the difference lands the marks on the page margin instead of inside it.
            .padding(.horizontal, -13)

            HStack(alignment: .top, spacing: BookclubSpace.stackMd) {
                coverArt(entry)

                VStack(alignment: .leading, spacing: 6) {
                    Text(entry.title)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(entry.author)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)

                    if !entry.book.publisher.isEmpty {
                        Text(entry.book.publisher)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .padding(.top, 2)
                            .fixedSize(horizontal: false, vertical: true)
                    }

                    // Three marks next to a large cover run out of room quickly — a
                    // club's name can be as long as the book's. They wrap rather than
                    // all three truncating to ellipses.
                    ViewThatFits(in: .horizontal) {
                        HStack(spacing: BookclubSpace.s1) {
                            badges(entry)
                        }

                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            badges(entry)
                        }
                    }
                    .padding(.top, BookclubSpace.s1)

                    // Pinned to the cover's bottom edge: the spacer absorbs whatever
                    // height the cover has over the text.
                    Spacer(minLength: 0)

                    NavigationLink(value: AppRoute.bookDetails(entry.id)) {
                        HStack(spacing: BookclubSpace.micro) {
                            Text(copy.bookViewMoreDetails)
                                .bookclubText(.labelBold)
                            Image(systemName: "chevron.right")
                                .bookclubIcon(BookclubIcon.sm)
                        }
                        .foregroundStyle(BookclubColor.primary)
                        .frame(minHeight: BookclubSpace.tapTarget, alignment: .bottomLeading)
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(BookclubPressStyle())
                    .accessibilityIdentifier("book.details.open")
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            }
        }
    }

    enum BookMenuAction: Hashable {
        case transition(ReadingTransition)
        case readAgain
        case didNotFinish
        case startAgain
    }
}
