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

    @discardableResult
    func addNote(
        _ text: String,
        kind: UserBookAnnotationKind = .note,
        for id: String,
        audience: UserBookAnnotationAudience = .allClubs,
        sharedWithCommunity: Bool = false
    ) async throws -> LibraryBook? {
        guard let current = book(id: id), current.userBook.annotations != nil, let service else {
            throw BookNoteDeletionError.unavailable
        }
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty, audience.isValid else { throw BookNoteDeletionError.unavailable }
        if kind == .review, current.reviewAnnotation != nil {
            throw BookNoteDeletionError.reviewAlreadyExists
        }
        // A private note is never shared; the flag is dropped rather than sent and rejected.
        let shares = sharedWithCommunity && audience.visibility != .private
        let key = "user-book-annotation-create:\(id):\(audience.mutationKey):\(shares):\(kind.rawValue):\(trimmed)"
        let annotation: APIUserBookAnnotation
        do {
            annotation = try await service.createAnnotation(
                userBookId: id,
                kind: kind,
                text: trimmed,
                mutationID: try mutationID(for: key),
                audience: audience,
                sharedWithCommunity: shares ? true : nil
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

    /// Replaces one saved annotation's text. The kind never changes, so the limit is the
    /// annotation's own: 200 for a note, 2,000 for a review.
    @discardableResult
    func updateAnnotationText(
        _ text: String,
        annotationID: String,
        for id: String
    ) async throws -> LibraryBook? {
        guard let current = book(id: id),
              let annotation = current.noteAnnotations.first(where: { $0.annotationId == annotationID }),
              let service else {
            throw BookNoteDeletionError.unavailable
        }
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty, trimmed.unicodeScalars.count <= annotation.kind.characterLimit else {
            throw BookNoteDeletionError.unavailable
        }
        let key = "user-book-annotation-update:\(id):\(annotationID):text:\(trimmed)"
        let updated: APIUserBookAnnotation
        do {
            updated = try await service.updateAnnotation(
                userBookId: id,
                annotationID: annotationID,
                text: .value(trimmed),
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
