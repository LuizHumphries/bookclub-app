import Foundation

extension LibraryStore {
    func clearPendingMutationJournal() {
        pendingMutationIDs.removeAll()
        pendingCompletionCorrections.removeAll()
        pendingMutationJournal?.clear(accountID: activeAccountID ?? "")
    }

    /// Rebinds all in-memory mutation state at the same boundary as the protected journal.
    /// The account scope clears the previous account's persisted entries; this map must also
    /// be cleared so an old response-less request cannot reuse its id for the next account.
    func bindPendingMutationAccount(_ accountID: String?) {
        pendingMutationAccountScope?.bind(accountID)
        pendingMutationIDs.removeAll()
        pendingCompletionCorrections.removeAll()
    }

    func recoverablePendingMutations() -> [PendingMutationRecovery] {
        pendingMutationJournal?.recoverableIntents(accountID: activeAccountID ?? "") ?? []
    }

    /// Keeps Undo reachable after a restart or after DELETE cleared the current record.
    func hasPendingCompletionCorrection(for bookID: String) -> Bool {
        if pendingCompletionCorrections[bookID] != nil { return true }
        return recoverableCompletionCorrection(for: bookID) != nil
    }

    var activeAccountID: String? {
        pendingMutationAccountScope?.accountID ?? initialAccountID
    }

    /// The server's answer is the truth. Nothing here is optimistic: a page that did not
    /// land must not look like it did.
    @discardableResult
    func apply(
        record: APIReadingRecord,
        removingRecordID: String? = nil
    ) -> LibraryBook? {
        guard let index = books.firstIndex(where: { $0.id == record.userBookId }) else {
            return nil
        }
        books[index].history.removeAll { item in
            item.id == record.id || (removingRecordID.map { item.id == $0 } ?? false)
        }
        books[index].history.append(record)
        books[index].record = record
        promote(index)
        return books.first { $0.id == record.userBookId }
    }

    @discardableResult
    func apply(userBook: APIUserBook) -> LibraryBook? {
        guard let index = books.firstIndex(where: { $0.id == userBook.id }) else { return nil }
        var accepted = userBook
        if accepted.annotations == nil {
            accepted.annotations = books[index].userBook.annotations
        }
        if accepted.notes == nil {
            accepted.notes = books[index].userBook.notes
        }
        books[index].userBook = accepted
        return books[index]
    }

    @discardableResult
    func apply(annotations: [APIUserBookAnnotation], for id: String) -> LibraryBook? {
        guard let index = books.firstIndex(where: { $0.id == id }) else { return nil }
        books[index].userBook.annotations = annotations
        books[index].userBook.notes = annotations.filter { $0.kind == .note }.compactMap(\.text)
        return books[index]
    }

    @discardableResult
    func apply(annotation: APIUserBookAnnotation, for id: String) -> LibraryBook? {
        guard let current = book(id: id) else { return nil }
        var annotations = current.noteAnnotations
        annotations.removeAll { $0.annotationId == annotation.annotationId }
        annotations.append(annotation)
        annotations.sort { $0.createdAt > $1.createdAt }
        return apply(annotations: annotations, for: id)
    }

    /// Touching a book makes it the most recent one. Re-sorting the whole shelf would
    /// reorder rows the reader is looking at.
    func promote(_ index: Int) {
        guard index > 0 else { return }
        books.insert(books.remove(at: index), at: 0)
    }
}
