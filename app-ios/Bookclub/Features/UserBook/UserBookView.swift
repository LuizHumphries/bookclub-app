import SwiftUI

/// One book, as the reader owns it: the cover at size, where they are in it, what they
/// gave it and what they wrote about it.
///
/// Everything writable here is writable at the API: `rating` and `plannedYear` are a PATCH on
/// the user-book, the page and the status are POSTs on the reading record. The screen
/// offers only the moves the current status allows, because the server rejects the rest.
struct UserBookView: View {
    let bookID: String
    let store: LibraryStore
    let goal: ReadingGoalStore
    var namespace: Namespace.ID?
    var plannedYearBase = Calendar.current.component(.year, from: .now)

    @Environment(AppSettings.self) private var settings
    @Environment(BookclubToastCenter.self) private var toasts
    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    @State private var model: UserBookModel

    init(
        bookID: String,
        store: LibraryStore,
        goal: ReadingGoalStore,
        namespace: Namespace.ID? = nil,
        plannedYearBase: Int = Calendar.current.component(.year, from: .now)
    ) {
        self.plannedYearBase = plannedYearBase
        self.bookID = bookID
        self.store = store
        self.goal = goal
        self.namespace = namespace
        _model = State(initialValue: UserBookModel(bookID: bookID, store: store))
    }

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        let _ = model.bind(copy: copy, toasts: toasts, dismiss: dismiss)
        Group {
            if let entry = model.entry {
                content(entry)
            } else {
                PersonalBookMissing(
                    isInitialLoad: store.isInitialLoad,
                    backLabel: copy.backAction,
                    loadingLabel: copy.libraryLoading,
                    failedText: copy.bookLoadFailed,
                    onBack: { dismiss() }
                )
            }
        }
        .toolbar(.hidden, for: .navigationBar)
        .task { await store.loadIfNeeded() }
        .task { goal.clearSaveFailure(); await goal.loadIfNeeded() }
        .task(id: model.entry?.userBook.updatedAt) { await model.loadNotes() }
        .overlay {
            if model.isShowingFinishCelebration {
                BookclubFinishCelebration(copy: copy, stats: model.finishStats) {
                    withAnimation(reduceMotion ? nil : BookclubMotion.standard) {
                        model.isShowingFinishCelebration = false
                    }
                }
                .transition(.opacity)
            }
        }
        .animation(
            reduceMotion ? nil : BookclubMotion.standard,
            value: model.isShowingFinishCelebration
        )
        .modifier(PersonalBookSheets(copy: copy, model: model))
    }

    @ViewBuilder
    private func content(_ entry: LibraryBook) -> some View {
        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
            PersonalBookHeader(
                entry: entry,
                clubName: store.connectedClub(for: entry)?.visibleName(restrictedFallback: copy.clubRestrictedFallback),
                hasPendingCompletionCorrection: store.hasPendingCompletionCorrection(for: bookID),
                copy: copy,
                language: settings.language,
                namespace: namespace,
                model: model
            )

            pendingImportedReadings(entry)

            if let snapshot = goal.currentView {
                let isSelected = (snapshot.goalBooks ?? []).contains { $0.userBookId == entry.id }
                Button(isSelected ? copy.readingGoalAddedToGoal : copy.readingGoalAddToGoal) {
                    Task { _ = await goal.addBook(entry.id, year: goal.currentYear) }
                }
                .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
                .disabled(isSelected || goal.isSaving)
                .accessibilityIdentifier("reading-goal.book.add-current")
                if goal.saveFailed { BookclubNotice(text: goal.saveAtLimit ? copy.readingGoalSelectionLimit : copy.readingGoalSaveFailed, isError: true) }
            } else if goal.hasHomeLoadFailure {
                BookclubNotice(text: copy.readingGoalFailedBody, isError: true)
                Button(copy.retryAction) { Task { await goal.load(year: goal.currentYear) } }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
            }

            if entry.isFinished {
                PersonalBookFinishedCard(
                    title: copy.bookFinishedTitle,
                    durationText: entry.record.flatMap { copy.readingDurationText(for: $0) }.map { copy.bookFinishedIn($0) },
                    editableHint: copy.bookFinishedEditable,
                    readAgainLabel: copy.bookReadAgain,
                    didNotFinishLabel: copy.bookDidNotFinish,
                    isWorking: model.isWorking,
                    onReadAgain: { model.readAgain() },
                    onDidNotFinish: { model.isConfirmingDidNotFinish = true }
                )
            } else {
                PersonalBookProgressCard(
                    hasStarted: entry.hasStarted,
                    currentPage: entry.currentPage,
                    pageCount: entry.pageCount,
                    updatePrompt: copy.bookUpdatePrompt,
                    startPrompt: copy.bookStartPrompt,
                    pageOfText: copy.homePageOf(entry.currentPage, entry.pageCount),
                    isWorking: model.isWorking,
                    onOpen: { model.isEditingPage = true }
                )
            }

            if !entry.previousReadings.isEmpty {
                let records = entry.previousReadings
                PersonalBookHistorySection(
                    title: copy.bookReadingHistoryTitle,
                    items: records.enumerated().map { index, record in
                        let period = copy.readingPeriod(for: record, fallbackIndex: index + 1)
                        return PersonalBookHistoryItem(
                            id: record.id,
                            period: period,
                            detail: copy.readingHistoryDetail(for: record),
                            deleteLabel: copy.bookDeleteReadingAction(period)
                        )
                    },
                    onDelete: { id in
                        guard let record = records.first(where: { $0.id == id }) else { return }
                        model.askToDelete(reading: record)
                    }
                )
            }

            if entry.isWantToRead {
                PersonalBookPlannedYearSection(
                    title: copy.plannedYearPickerTitle,
                    plannedYear: entry.userBook.plannedYear,
                    copy: copy,
                    currentYear: plannedYearBase,
                    onChange: model.isWorking ? nil : { model.setPlannedYear($0) }
                )
            }

            PersonalBookRatingSection(
                title: copy.bookRatingTitle,
                rating: entry.rating,
                onChange: model.isWorking ? nil : { model.setRating($0) }
            )

            if let community = entry.book.communityRating {
                BookclubCommunityRating(rating: community, language: settings.language)
            }

            PersonalBookReviewSection(entry: entry, copy: copy, model: model)

            PersonalBookReactionsLink(
                userBookID: entry.id,
                title: copy.reactionsTitle,
                seeAllLabel: copy.reactionsSeeAll
            )

            if let record = entry.record {
                ProgressHistorySection(
                    recordID: record.id,
                    refreshToken: record.updatedAt,
                    store: store
                )
            }

            if let errorMessage = model.errorMessage {
                BookclubNotice(text: errorMessage, isError: true)
            }
        }
        .modifier(
            PersonalBookDeleteReadingDialog(
                isPresented: $model.isConfirmingReadingDelete,
                title: copy.bookDeleteReadingTitle(model.pendingReadingPeriod),
                confirmLabel: copy.bookDeleteReadingConfirm,
                cancelLabel: copy.bookCancel,
                message: copy.bookDeleteReadingBody,
                canConfirm: model.readingRecordToDelete != nil,
                onConfirm: { model.confirmReadingDelete() }
            )
        )
    }

    @ViewBuilder
    private func pendingImportedReadings(_ entry: LibraryBook) -> some View {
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
                        isWorking: model.isWorking,
                        onConfirm: { model.confirmImportedReading(record) },
                        onReject: { model.askToDelete(reading: record) }
                    )
                }
            }
        }
    }
}
