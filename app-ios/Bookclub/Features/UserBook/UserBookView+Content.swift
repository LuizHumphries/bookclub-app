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
        .modifier(
            PersonalBookDeleteReadingDialog(
                isPresented: $isConfirmingReadingDelete,
                title: copy.bookDeleteReadingTitle(pendingReadingPeriod),
                confirmLabel: copy.bookDeleteReadingConfirm,
                cancelLabel: copy.bookCancel,
                message: copy.bookDeleteReadingBody,
                canConfirm: readingRecordToDelete != nil,
                onConfirm: { confirmReadingDelete() }
            )
        )
    }

    private func confirmReadingDelete() {
        guard let record = readingRecordToDelete else { return }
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

    @ViewBuilder
    private func pendingImportedReadingsSection(_ entry: LibraryBook) -> some View {
        let records = entry.record.map { current in
            [current] + entry.history.filter { $0.id != current.id }
        } ?? entry.history
        let pendingRecords = records.filter(\.confirmationPending)
        if !pendingRecords.isEmpty {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                ForEach(pendingRecords) { record in
                    PersonalBookPendingImport(
                        title: copy.bookImportedReadingPendingTitle,
                        message: copy.bookImportedReadingPendingBody,
                        confirmLabel: copy.bookConfirmImportedReading,
                        rejectLabel: copy.bookRejectImportedReading,
                        isWorking: isWorking,
                        onConfirm: {
                            run(
                                confirming: true,
                                successMessage: copy.bookImportedReadingConfirmed,
                                failureMessage: copy.bookImportedReadingConfirmFailed,
                                showsFailureToast: true
                            ) {
                                try await store.confirmImportedReadingRecord(recordID: record.id)
                            }
                        },
                        onReject: {
                            readingRecordToDelete = record
                            isConfirmingReadingDelete = true
                        }
                    )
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

    private func header(_ entry: LibraryBook) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            PersonalBookTopBar(
                backLabel: copy.backAction,
                onBack: { dismiss() },
                menu: { actionsMenu(entry) }
            )

            PersonalBookSummary(
                title: entry.title,
                author: entry.author,
                publisher: entry.book.publisher,
                detailsLabel: copy.bookViewMoreDetails,
                detailsRoute: AppRoute.bookDetails(entry.id),
                cover: { coverArt(entry) },
                badges: { badges(entry) }
            )
        }
    }

    private func actionsMenu(_ entry: LibraryBook) -> some View {
        PersonalBookMenu(
            items: actions(for: entry).map {
                PersonalBookMenuItem(action: $0, label: label(for: $0), symbol: symbol(for: $0))
            },
            isWorking: isWorking,
            moreLabel: copy.bookMoreActions,
            removeLabel: copy.bookRemove,
            onAction: { performMenuAction($0) },
            onRemove: { isConfirmingRemove = true }
        )
        .modifier(
            PersonalBookCorrectCompletionDialog(
                isPresented: $isConfirmingDidNotFinish,
                title: copy.bookDidNotFinish,
                confirmLabel: copy.bookDidNotFinishConfirm,
                cancelLabel: copy.bookCancel,
                message: copy.bookDidNotFinishBody,
                onConfirm: {
                    run(
                        confirming: true,
                        successMessage: copy.bookCompletionCorrected,
                        failureMessage: copy.bookCompletionCorrectionFailed
                    ) {
                        try await store.correctMistakenCompletion(id: bookID)
                    }
                }
            )
        )
        .modifier(
            PersonalBookRemoveDialog(
                isPresented: $isConfirmingRemove,
                title: copy.bookRemoveTitle,
                confirmLabel: copy.bookRemoveConfirm,
                cancelLabel: copy.bookCancel,
                message: copy.bookRemoveBody,
                onConfirm: {
                    run {
                        try await store.remove(id: bookID)
                        dismiss()
                    }
                }
            )
        )
    }
}
