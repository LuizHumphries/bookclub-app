import Foundation
import Observation
import SwiftUI

/// State and actions of the book screen. The view owns it as `@State` and hands it to the
/// components that need to read or flip a piece of it; the components stay stateless.
///
/// Everything writable here is writable at the API: `rating` and `notes` are a PATCH on
/// the user-book, the page and the status are POSTs on the reading record. The screen
/// offers only the moves the current status allows, because the server rejects the rest.
@MainActor
@Observable
final class UserBookModel {
    static let noteCap = 3

    let bookID: String
    @ObservationIgnored let store: LibraryStore

    var isEditingPage = false
    var isConfirmingRemove = false
    var isConfirmingReadingDelete = false
    var isConfirmingDidNotFinish = false
    var isConfirmingNoteDelete = false
    var noteToDelete: BookNoteDeletion?
    var readingRecordToDelete: APIReadingRecord?
    var composerTarget: NoteComposerTarget?
    var annotationTab = UserBookAnnotationKind.note
    var audienceOptions: [ClubBookAudienceOption] = []
    var isShowingAudiencePicker = false
    var isLoadingAudienceOptions = false
    var audiencePickerInitialSelection = UserBookAnnotationAudience.allClubs
    var audiencePickerAnnotationID: String?
    var audiencePickerInitialShared = false
    var isShowingAllNotes = false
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

    var isDeletingReview: Bool {
        guard let id = noteToDelete?.annotationID else { return false }
        return entry?.reviewAnnotation?.annotationId == id
    }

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

    /// New notes and reviews start visible to all the reader's clubs, as before; the composer's
    /// switch only decides whether the same text is also shown, anonymously, on the book page.
    /// Editing changes the text only: kind and audience are untouched.
    func saveNote(
        _ text: String,
        kind: UserBookAnnotationKind,
        sharesWithCommunity: Bool,
        editing annotation: APIUserBookAnnotation?
    ) async -> NoteSaveResult {
        guard !isWorking else { return .failed }
        errorMessage = nil
        isWorking = true
        defer { isWorking = false }
        do {
            if let annotation {
                try await store.updateAnnotationText(text, annotationID: annotation.annotationId, for: bookID)
            } else {
                try await store.addNote(
                    text,
                    kind: kind,
                    for: bookID,
                    audience: .allClubs,
                    sharedWithCommunity: sharesWithCommunity
                )
            }
            toasts?.show(copy.savedToast)
            return .saved
        } catch {
            if kind == .review, isReviewAlreadyExists(error) {
                // The server (or a stale local list) says a review exists: pick it up so the
                // composer can offer to edit it instead of surfacing a raw error.
                await loadNotes()
                return .reviewExists
            }
            toasts?.show(copy.bookUpdateFailed, isError: true)
            return .failed
        }
    }

    private func isReviewAlreadyExists(_ error: Error) -> Bool {
        if case BookNoteDeletionError.reviewAlreadyExists = error { return true }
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

    func askToDelete(noteAt index: Int, notes: [String], annotationID: String?) {
        noteToDelete = BookNoteDeletion(index: index, notes: notes, annotationID: annotationID)
        isConfirmingNoteDelete = true
    }

    func confirmNoteDelete() {
        guard let deletion = noteToDelete else { return }
        let wasReview = isDeletingReview
        noteToDelete = nil
        run(
            confirming: true,
            successMessage: wasReview ? copy.bookReviewDeleted : copy.bookNoteDeleted,
            failureMessage: wasReview ? copy.bookReviewDeleteFailed : copy.bookNoteDeleteFailed,
            showsFailureToast: true
        ) { [self] in
            try await store.deleteNote(deletion, for: bookID)
        }
    }

    // MARK: Audience

    func openAudiencePicker(
        selection: UserBookAnnotationAudience,
        shared: Bool,
        annotationID: String?,
        for entry: LibraryBook
    ) {
        audiencePickerInitialSelection = selection
        audiencePickerInitialShared = shared
        audiencePickerAnnotationID = annotationID
        isShowingAudiencePicker = true
        isLoadingAudienceOptions = true
        audienceOptions = []
        Task { @MainActor in
            let options = await store.annotationAudienceOptions(for: entry.book)
            guard isShowingAudiencePicker else { return }
            audienceOptions = options
            isLoadingAudienceOptions = false
        }
    }

    func applyAudience(selection: UserBookAnnotationAudience, shared: Bool) {
        guard let annotationID = audiencePickerAnnotationID else { return }
        let audienceChanged = selection != audiencePickerInitialSelection
        let sharedChanged = shared != audiencePickerInitialShared
        run(
            confirming: true,
            successMessage: copy.bookNotePrivacySaved,
            failureMessage: copy.bookNotePrivacySaveFailed,
            showsFailureToast: true,
            onSuccess: { [self] in
                audiencePickerAnnotationID = nil
                isShowingAudiencePicker = false
            }
        ) { [self] in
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

    // MARK: Composer

    /// Composer from inside a "view more" sheet: dismiss it first, since one presenter cannot
    /// stack a second sheet over a sibling.
    func presentComposer(_ target: NoteComposerTarget) {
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
}
