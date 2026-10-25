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
