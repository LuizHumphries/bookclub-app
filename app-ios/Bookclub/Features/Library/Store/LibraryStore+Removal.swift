import Foundation

extension LibraryStore {
    func progressHistory(
        recordID: String,
        order: ProgressHistorySort,
        page: Int
    ) async throws -> APIProgressHistory {
        guard let service else { return APIProgressHistory(progressEntries: [], hasMoreProgress: false) }
        return try await service.progressHistory(recordID: recordID, order: order, page: page)
    }

    func loadBookDetails(id: String) async throws {
        guard let snapshot = book(id: id)?.userBook,
              let service else { return }
        let annotations = try await service.listAnnotations(userBookId: id)
        // A concurrent edit or refreshed summary owns the newer projection.
        guard book(id: id)?.userBook.annotations == snapshot.annotations else { return }
        apply(annotations: annotations, for: id)
    }

    func deleteNote(_ deletion: BookNoteDeletion, for id: String) async throws {
        guard let current = book(id: id),
              let annotationID = deletion.annotationID,
              let service else {
            throw BookNoteDeletionError.notesChanged
        }
        // Reviews are not in the notes array, so the note-index check only guards notes.
        let isReview = current.reviewAnnotation?.annotationId == annotationID
        guard isReview || deletion.remainingNotes(in: current.notes) != nil else {
            throw BookNoteDeletionError.notesChanged
        }
        let key = "user-book-annotation-delete:\(id):\(annotationID)"
        try await service.deleteAnnotation(
            userBookId: id,
            annotationID: annotationID,
            mutationID: try mutationID(for: key)
        )
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        let annotations = book(id: id)?.noteAnnotations.filter { $0.annotationId != annotationID } ?? []
        let applied = apply(annotations: annotations, for: id)
        if let applied {
            await refreshClubProjectionsAfterLibraryMutation(for: applied.book, generation: acceptedGeneration)
        }
    }

    func remove(id: String) async throws {
        guard let service else { return }
        let removedBook = book(id: id)?.book
        let key = "user-book-delete:\(id)"
        try await service.removeFromLibrary(userBookId: id, mutationID: try mutationID(for: key))
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        books.removeAll { $0.id == id }
        if let removedBook {
            await refreshClubProjectionsAfterLibraryMutation(
                for: removedBook,
                generation: acceptedGeneration
            )
        }
    }

    func deleteReadingRecord(recordID: String) async throws {
        guard let service else { return }
        guard let index = books.firstIndex(where: { entry in
            entry.record?.id == recordID || entry.history.contains { $0.id == recordID }
        }) else {
            return
        }

        let bookID = books[index].id
        let removedBook = books[index].book
        let key = "reading-delete:\(recordID)"
        try await service.deleteReadingRecord(
            recordID: recordID,
            mutationID: try mutationID(for: key)
        )
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()

        guard let currentIndex = books.firstIndex(where: { $0.id == bookID }) else { return }
        books[currentIndex].history.removeAll { $0.id == recordID }

        if books[currentIndex].record?.id == recordID {
            books[currentIndex].record = books[currentIndex].history.max {
                (APITimestamp.parse($0.updatedAt) ?? .distantPast)
                    < (APITimestamp.parse($1.updatedAt) ?? .distantPast)
            }
        }
        await refreshClubProjectionsAfterLibraryMutation(
            for: removedBook,
            generation: acceptedGeneration
        )
    }

    /// Confirms a Club-imported completion and installs the server's returned record
    /// across the current shelf and history projection. The intent key keeps the same
    /// mutation ID alive through a transport retry.
    func confirmImportedReadingRecord(recordID: String) async throws {
        guard let service else { return }
        guard let entry = books.first(where: { book in
            book.record?.id == recordID || book.history.contains { $0.id == recordID }
        }) else {
            return
        }

        let key = "reading-confirm-import:\(recordID)"
        let updated = try await service.confirmImportedReadingRecord(
            recordID: recordID,
            mutationID: try mutationID(for: key)
        )
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        _ = apply(record: updated)
        await refreshClubProjectionsAfterLibraryMutation(
            for: entry.book,
            generation: acceptedGeneration
        )
    }
}
