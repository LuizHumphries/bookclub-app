import SwiftUI

/// Club-shelf mutations (finish, extend grace) on the book this screen shows.
extension ClubVaultView {
    private func installShelfBook(_ returned: APIClubBook) {
        guard returned.id == clubBookID, returned.clubId == clubID else { return }
        book = returned
        if let adopted = service.adoptReturnedClubBook(returned, clubID: clubID) {
            clubSnapshot = adopted
        } else if let snapshot = service.snapshot(for: clubID),
                  let updated = snapshot.replacingClubBook(returned, matching: clubBookID) {
            clubSnapshot = service.store(updated)
        }
    }

    func finishClubBook() async {
        guard canManageClubBooks,
              !isSharedReadingBook,
              book?.typedState == .available,
              !isShelfMutationInFlight else { return }
        isShelfMutationInFlight = true
        shelfMutationError = nil
        defer { isShelfMutationInFlight = false }
        let mutationID = finishMutationID ?? UUID().uuidString
        finishMutationID = mutationID
        do {
            let returned = try await service.finishClubBook(
                clubID: clubID,
                clubBookID: clubBookID,
                mutationID: mutationID
            )
            guard returned.id == clubBookID,
                  returned.clubId == clubID,
                  returned.typedState == .pastRead else {
                throw ClubServiceError.unavailable
            }
            installShelfBook(returned)
            finishMutationID = nil
            toasts.show(copy.clubBookFinishedToast)
            _ = await store.reload()
        } catch is CancellationError {
            return
        } catch {
            if !isRetryableShelfMutationError(error) {
                finishMutationID = nil
            }
            shelfMutationError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubBookFinishBody)
        }
    }

    func extendClubBookGrace() async {
        guard canManageClubBooks,
              !isSharedReadingBook,
              book?.typedState == .available,
              !isShelfMutationInFlight else { return }
        isShelfMutationInFlight = true
        shelfMutationError = nil
        defer { isShelfMutationInFlight = false }
        let mutationID = graceMutationID ?? UUID().uuidString
        graceMutationID = mutationID
        do {
            let returned = try await service.extendClubBookGrace(
                clubID: clubID,
                clubBookID: clubBookID,
                mutationID: mutationID
            )
            guard returned.id == clubBookID,
                  returned.clubId == clubID,
                  returned.typedState == .available else {
                throw ClubServiceError.unavailable
            }
            installShelfBook(returned)
            graceMutationID = nil
            toasts.show(copy.clubBookGraceToast)
        } catch is CancellationError {
            return
        } catch {
            if !isRetryableShelfMutationError(error) {
                graceMutationID = nil
            }
            shelfMutationError = localizedAPIErrorMessage(
                for: error,
                copy: copy,
                fallback: copy.clubBookGraceBody
            )
        }
    }
}
