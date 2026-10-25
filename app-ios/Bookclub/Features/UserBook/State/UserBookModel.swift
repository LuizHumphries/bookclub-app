import Foundation
import Observation
import SwiftUI

/// State and actions of the book screen. The view owns it as `@State` and hands it to the
/// components that need to read or flip a piece of it; the components stay stateless.
///
/// Everything writable here is writable at the API: `rating` is a PATCH on
/// the user-book, the page and the status are POSTs on the reading record. The screen
/// offers only the moves the current status allows, because the server rejects the rest.
@MainActor
@Observable
final class UserBookModel {
    let bookID: String
    @ObservationIgnored let store: LibraryStore

    var isEditingPage = false
    var isConfirmingRemove = false
    var isConfirmingReadingDelete = false
    var isConfirmingDidNotFinish = false
    var isConfirmingReviewDelete = false
    var reviewToDelete: APIUserBookAnnotation?
    var readingRecordToDelete: APIReadingRecord?
    var composerTarget: ReviewEditorTarget?
    var isShowingReview = false
    var reviewFullHeight: CGFloat = 0
    var errorMessage: String?
    var isWorking = false
    var notesLoadFailed = false
    var isShowingFinishCelebration = false
    var finishStats: BookclubCompletionStats?

    // Environment values the view refreshes on every pass; they are not observed state.
    @ObservationIgnored private(set) var copy = BookclubCopy(language: .englishUS)
    @ObservationIgnored private var toasts: BookclubToastCenter?
    @ObservationIgnored private var dismiss: DismissAction?

    init(bookID: String, store: LibraryStore) {
        self.bookID = bookID
        self.store = store
    }

    func bind(copy: BookclubCopy, toasts: BookclubToastCenter, dismiss: DismissAction) {
        self.copy = copy
        self.toasts = toasts
        self.dismiss = dismiss
    }

    var entry: LibraryBook? { store.book(id: bookID) }

    var pendingReadingPeriod: String {
        guard let record = readingRecordToDelete else {
            return copy.bookReadingHistoryTitle
        }
        return copy.readingPeriod(for: record, fallbackIndex: 1)
    }

    func leave() {
        dismiss?()
    }

    // MARK: Loading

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

    // MARK: Writing

    func save(page: Int, readAt: PartialDate?, finishing: Bool) async -> Bool {
        errorMessage = nil
        do {
            var updated = try await store.setPage(page, readAt: readAt, for: bookID)
            if finishing, updated?.isFinished != true {
                updated = try await store.transition(id: bookID, to: .complete)
            }
            if let updated, updated.isFinished {
                finishStats = BookclubCompletionStats(entry: updated)
                isShowingFinishCelebration = true
            } else {
                toasts?.show(copy.savedToast)
            }
            return true
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.bookUpdateFailed)
            return false
        }
    }

    /// A new Review starts visible to all the reader's clubs; the editor's switch only decides
    /// whether the same text is also shown, anonymously, on the book page.
    func saveReview(
        _ text: String,
        sharesAnonymously: Bool,
        editing annotation: APIUserBookAnnotation?
    ) async -> ReviewSaveResult {
        guard !isWorking else { return .failed }
        errorMessage = nil
        isWorking = true
        defer { isWorking = false }
        do {
            if let annotation {
                try await store.updateReview(
                    text,
                    sharedWithCommunity: sharesAnonymously,
                    annotationID: annotation.annotationId,
                    for: bookID
                )
            } else {
                try await store.addReview(text, for: bookID, sharedWithCommunity: sharesAnonymously)
            }
            toasts?.show(copy.savedToast)
            return .saved
        } catch {
            if isReviewAlreadyExists(error) {
                // The server (or a stale local list) says a review exists: pick it up so the
                // editor can offer to edit it instead of surfacing a raw error.
                await loadNotes()
                return .reviewExists
            }
            toasts?.show(copy.bookUpdateFailed, isError: true)
            return .failed
        }
    }

    private func isReviewAlreadyExists(_ error: Error) -> Bool {
        if case BookReviewError.reviewAlreadyExists = error { return true }
        return (error as? APIClientError)?.errorCode?.rawValue == "REVIEW_ALREADY_EXISTS"
    }

    /// Serialize screen mutations and keep inline failures recoverable. Confirmed
    /// actions can also report their outcome through the shared toast center.
    func run(
        confirming: Bool = false,
        successMessage: String? = nil,
        failureMessage: String? = nil,
        showsFailureToast: Bool = false,
        onSuccess: (() -> Void)? = nil,
        onFailure: (() -> Void)? = nil,
        _ work: @escaping () async throws -> Void
    ) {
        guard !isWorking else { return }
        errorMessage = nil
        isWorking = true

        Task {
            defer { isWorking = false }
            do {
                try await work()
                if confirming { toasts?.show(successMessage ?? copy.savedToast) }
                onSuccess?()
            } catch {
                errorMessage = failureMessage ?? copy.bookUpdateFailed
                if showsFailureToast {
                    toasts?.show(failureMessage ?? copy.bookUpdateFailed, isError: true)
                }
                onFailure?()
            }
        }
    }

    /// One pick from the actions menu. "Did not finish" only asks for confirmation; the
    /// rest run now, and finishing is the one that celebrates.
    func performMenuAction(_ action: BookMenuAction) {
        if action == .didNotFinish {
            isConfirmingDidNotFinish = true
            return
        }
        run(confirming: action != .transition(.complete)) { [self] in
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
    }

    func readAgain() {
        run(confirming: true) { [self] in
            try await store.startReading(id: bookID)
        }
    }

    func confirmCompletionCorrection() {
        run(
            confirming: true,
            successMessage: copy.bookCompletionCorrected,
            failureMessage: copy.bookCompletionCorrectionFailed
        ) { [self] in
            try await store.correctMistakenCompletion(id: bookID)
        }
    }

    func confirmRemove() {
        run { [self] in
            try await store.remove(id: bookID)
            leave()
        }
    }

    func setRating(_ value: Double?) {
        run(confirming: true) { [self] in try await store.setRating(value, for: bookID) }
    }

    func setPlannedYear(_ value: Int?) {
        run(confirming: true, failureMessage: copy.plannedYearFailed) { [self] in
            try await store.setPlannedYear(value, for: bookID)
        }
    }

    func confirmImportedReading(_ record: APIReadingRecord) {
        run(
            confirming: true,
            successMessage: copy.bookImportedReadingConfirmed,
            failureMessage: copy.bookImportedReadingConfirmFailed,
            showsFailureToast: true
        ) { [self] in
            try await store.confirmImportedReadingRecord(recordID: record.id)
        }
    }

    func askToDelete(reading record: APIReadingRecord) {
        readingRecordToDelete = record
        isConfirmingReadingDelete = true
    }

    func confirmReadingDelete() {
        guard let record = readingRecordToDelete else { return }
        let recordID = record.id
        readingRecordToDelete = nil
        run(
            confirming: true,
            successMessage: copy.bookReadingDeleted,
            failureMessage: copy.bookReadingDeleteFailed
        ) { [self] in
            try await store.deleteReadingRecord(recordID: recordID)
        }
    }

    func askToDelete(review: APIUserBookAnnotation) {
        reviewToDelete = review
        isConfirmingReviewDelete = true
    }

    func confirmReviewDelete() {
        guard let review = reviewToDelete else { return }
        reviewToDelete = nil
        run(
            confirming: true,
            successMessage: copy.bookReviewDeleted,
            failureMessage: copy.bookReviewDeleteFailed,
            showsFailureToast: true
        ) { [self] in
            try await store.deleteReview(annotationID: review.annotationId, for: bookID)
        }
    }

    // MARK: Editor

    /// Editor from inside the full-review sheet: dismiss it first, since one presenter cannot
    /// stack a second sheet over a sibling.
    func presentComposer(_ target: ReviewEditorTarget) {
        guard isShowingReview else {
            composerTarget = target
            return
        }
        isShowingReview = false
        Task {
            try? await Task.sleep(for: .milliseconds(400))
            composerTarget = target
        }
    }
}
