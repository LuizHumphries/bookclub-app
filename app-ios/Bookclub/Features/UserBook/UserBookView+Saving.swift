import SwiftUI

extension UserBookView {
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
            toasts.show(copy.savedToast)
            return .saved
        } catch {
            if kind == .review, isReviewAlreadyExists(error) {
                // The server (or a stale local list) says a review exists: pick it up so the
                // composer can offer to edit it instead of surfacing a raw error.
                await loadNotes()
                return .reviewExists
            }
            toasts.show(copy.bookUpdateFailed, isError: true)
            return .failed
        }
    }

    private func isReviewAlreadyExists(_ error: Error) -> Bool {
        if case BookNoteDeletionError.reviewAlreadyExists = error { return true }
        return (error as? APIClientError)?.errorCode?.rawValue == "REVIEW_ALREADY_EXISTS"
    }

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

    func privacySymbol(for audience: UserBookAnnotationAudience) -> String {
        switch audience.visibility {
        case .allClubs: "globe"
        case .private, .unknown: "lock.fill"
        case .club: "person.2.fill"
        }
    }

    private func audienceSummary(_ audience: UserBookAnnotationAudience) -> String {
        switch audience.visibility {
        case .allClubs:
            return copy.bookNoteAudienceAllClubs
        case .private:
            return copy.bookNoteAudiencePrivate
        case .club:
            let names = audienceOptions
                .filter { audience.clubBookIDs.contains($0.clubBookID) }
                .map(\.clubName)
            if names.count == 1, let name = names.first {
                return name
            }
            return copy.bookNoteAudiencePerClub + " (\(audience.clubBookIDs.count))"
        case .unknown:
            return copy.bookNoteAudiencePrivate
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
                toasts.show(copy.savedToast)
            }
            return true
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.bookUpdateFailed)
            return false
        }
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
                if confirming { toasts.show(successMessage ?? copy.savedToast) }
                onSuccess?()
            } catch {
                errorMessage = failureMessage ?? copy.bookUpdateFailed
                if showsFailureToast {
                    toasts.show(failureMessage ?? copy.bookUpdateFailed, isError: true)
                }
                onFailure?()
            }
        }
    }
}
