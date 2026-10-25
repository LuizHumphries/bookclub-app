import Foundation

extension LibraryStore {
    @discardableResult
    func setRating(_ rating: Double?, for id: String) async throws -> LibraryBook? {
        guard let service else { return nil }
        let key = "user-book-rating:\(id):\(rating.map { String($0) } ?? "nil")"
        let updated = try await service.updateRating(
            userBookId: id,
            rating: rating,
            mutationID: try mutationID(for: key)
        )
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        let applied = apply(userBook: updated)
        await refreshClubProjectionsAfterLibraryMutation(
            for: updated.book,
            generation: acceptedGeneration
        )
        return applied
    }

    /// Sets or clears the year a Want-to-read book is planned for.
    @discardableResult
    func setPlannedYear(_ year: Int?, for id: String) async throws -> LibraryBook? {
        guard let service else { return nil }
        let key = "user-book-planned-year:\(id):\(year.map { String($0) } ?? "nil")"
        let updated: APIUserBook
        do {
            updated = try await service.updatePlannedYear(
                userBookId: id,
                year: year,
                mutationID: try mutationID(for: key)
            )
        } catch {
            settleFailedMutation(key, error: error)
            throw error
        }
        completeMutation(key)
        acceptPersonalMutationBoundary()
        return apply(userBook: updated)
    }

    /// Creates the reader's one Review of a book. It starts visible to all the reader's clubs;
    /// `sharedWithCommunity` only decides whether the same text also shows anonymously.
    @discardableResult
    func addReview(
        _ text: String,
        for id: String,
        sharedWithCommunity: Bool = false
    ) async throws -> LibraryBook? {
        guard let current = book(id: id), current.userBook.annotations != nil, let service else {
            throw BookReviewError.unavailable
        }
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { throw BookReviewError.unavailable }
        if current.reviewAnnotation != nil {
            throw BookReviewError.reviewAlreadyExists
        }
        let key = "user-book-review-create:\(id):\(sharedWithCommunity):\(trimmed)"
        let annotation: APIUserBookAnnotation
        do {
            annotation = try await service.createAnnotation(
                userBookId: id,
                text: trimmed,
                mutationID: try mutationID(for: key),
                sharedWithCommunity: sharedWithCommunity
            )
        } catch {
            settleFailedMutation(key, error: error)
            throw error
        }
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        let applied = apply(annotation: annotation, for: id)
        if let applied {
            await refreshClubProjectionsAfterLibraryMutation(for: applied.book, generation: acceptedGeneration)
        }
        return applied
    }

    /// Replaces the Review's text and anonymous-sharing switch. The limit is the Review's own:
    /// 2,000 characters, or the length a migrated Review arrived with if that is longer.
    @discardableResult
    func updateReview(
        _ text: String,
        sharedWithCommunity: Bool,
        annotationID: String,
        for id: String
    ) async throws -> LibraryBook? {
        guard let current = book(id: id),
              let annotation = current.noteAnnotations.first(where: { $0.annotationId == annotationID }),
              let service else {
            throw BookReviewError.unavailable
        }
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty, trimmed.unicodeScalars.count <= annotation.characterLimit else {
            throw BookReviewError.unavailable
        }
        let sharedChanged = sharedWithCommunity != annotation.sharedWithCommunity
        let key = "user-book-review-update:\(id):\(annotationID):\(sharedWithCommunity):\(trimmed)"
        let updated: APIUserBookAnnotation
        do {
            updated = try await service.updateAnnotation(
                userBookId: id,
                annotationID: annotationID,
                text: trimmed,
                sharedWithCommunity: sharedChanged ? sharedWithCommunity : nil,
                mutationID: try mutationID(for: key)
            )
        } catch {
            settleFailedMutation(key, error: error)
            throw error
        }
        completeMutation(key)
        let acceptedGeneration = acceptPersonalMutationBoundary()
        let applied = apply(annotation: updated, for: id)
        if let applied {
            await refreshClubProjectionsAfterLibraryMutation(for: applied.book, generation: acceptedGeneration)
        }
        return applied
    }
}
