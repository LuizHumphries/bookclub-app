import SwiftUI

extension ClubVaultView {
    func savePage(_ page: Int, readAt: PartialDate?, finishing: Bool, for bookID: String) async -> Bool {
        pageError = nil

        do {
            let updated = try await store.setPage(page, readAt: readAt, for: bookID)
            if finishing, updated?.isFinished != true {
                _ = try await store.transition(id: bookID, to: .complete)
            }
            await store.reload()
            toasts.show(copy.savedToast)
            return true
        } catch {
            pageError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.bookUpdateFailed)
            return false
        }
    }

    func saveRating(_ rating: Double?, for bookID: String) {
        guard !isPersonalMutationInFlight else { return }
        isPersonalMutationInFlight = true
        personalMutationError = nil
        Task { @MainActor in
            defer { isPersonalMutationInFlight = false }
            do {
                _ = try await store.setRating(rating, for: bookID)
                toasts.show(copy.savedToast)
            } catch is CancellationError {
                return
            } catch {
                personalMutationError = localizedAPIErrorMessage(
                    for: error,
                    copy: copy,
                    fallback: copy.bookUpdateFailed
                )
            }
        }
    }

    func prepareNoteComposer(for entry: LibraryBook, kind: UserBookAnnotationKind) {
        guard !isPreparingNote, !isPersonalMutationInFlight, let currentBook = book else { return }
        isPreparingNote = true
        notePreparationError = nil

        Task { @MainActor in
            defer { isPreparingNote = false }
            do {
                // A summary may carry a legacy notes array without the stable annotation
                // identities required by the create operation. Always hydrate that detail
                // before the Club vault can publish a note.
                if entry.userBook.annotations == nil {
                    try await store.loadBookDetails(id: entry.id)
                }
                guard let hydrated = store.book(id: entry.id), hydrated.userBook.annotations != nil else {
                    throw BookNoteDeletionError.unavailable
                }

                let options = await store.annotationAudienceOptions(for: hydrated.book)
                noteComposerContext = ClubVaultNoteContext(
                    book: currentBook,
                    userBookID: hydrated.id,
                    clubID: clubID,
                    clubBookID: clubBookID,
                    clubName: clubSnapshot?.club.name,
                    kind: kind,
                    editing: kind == .review ? hydrated.reviewAnnotation : nil,
                    initialRating: hydrated.rating,
                    audienceOptions: options,
                    initialAudience: clubVaultDefaultNoteAudience(
                        options: options,
                        currentClubBookID: clubBookID
                    )
                )
            } catch is CancellationError {
                return
            } catch {
                notePreparationError = localizedAPIErrorMessage(
                    for: error,
                    copy: copy,
                    fallback: copy.bookLoadFailed
                )
            }
        }
    }

    func noteAudienceSummary(
        _ audience: UserBookAnnotationAudience,
        options: [ClubBookAudienceOption]
    ) -> String {
        switch audience.visibility {
        case .allClubs:
            return copy.bookNoteAudienceAllClubs
        case .private, .unknown:
            return copy.bookNoteAudiencePrivate
        case .club:
            let names = options
                .filter { audience.clubBookIDs.contains($0.clubBookID) }
                .map(\.clubName)
            if names.count == 1, let name = names.first { return name }
            return copy.bookNoteAudiencePerClub + " (\(audience.clubBookIDs.count))"
        }
    }

    func addToLibrary(_ book: APIClubBook) async {
        guard !isAddingToLibrary,
              localBook == nil,
              BookSearchItem.Source.isProvider(wireValue: book.book.source),
              let externalID = book.book.externalId,
              !externalID.isEmpty else { return }

        isAddingToLibrary = true
        addToLibraryError = nil
        let mutationID = addToLibraryMutationID ?? UUID().uuidString
        addToLibraryMutationID = mutationID
        defer { isAddingToLibrary = false }

        do {
            let userBook = try await bookSearchService.addToLibrary(
                source: book.book.source,
                externalId: externalID,
                mutationID: mutationID
            )
            store.insert(userBook)
            addToLibraryMutationID = nil
            toasts.show(copy.savedToast)
        } catch is CancellationError {
            return
        } catch {
            addToLibraryError = localizedAPIErrorMessage(
                for: error,
                copy: copy,
                fallback: copy.searchAddFailed
            )
        }
    }
}
