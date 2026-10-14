import Foundation

extension LibraryStore {
    @discardableResult
    func addReaction(
        _ reaction: ReactionKind,
        page: Int? = nil,
        readingRecordID: String? = nil,
        commentary: String? = nil,
        audience: UserBookAnnotationAudience = .private,
        for id: String
    ) async throws -> LibraryBook? {
        guard let current = book(id: id),
              current.userBook.annotations != nil,
              let service,
              audience.isValid else {
            throw BookNoteDeletionError.unavailable
        }

        switch reaction {
        case .unknown:
            throw BookNoteDeletionError.unavailable
        case .excited, .moved, .surprised, .confused, .sad:
            break
        }

        let selectedRecord: APIReadingRecord?
        if let page {
            guard page >= 0, let readingRecordID else {
                throw BookNoteDeletionError.unavailable
            }
            selectedRecord = ([current.record] + current.history)
                .compactMap { $0 }
                .first { $0.id == readingRecordID }
            guard let selectedRecord, page <= selectedRecord.pageCount else {
                throw BookNoteDeletionError.unavailable
            }
        } else {
            selectedRecord = nil
        }

        let normalizedCommentary = commentary?.trimmingCharacters(in: .whitespacesAndNewlines)
        let trimmedCommentary: String?
        if let normalizedCommentary, !normalizedCommentary.isEmpty {
            trimmedCommentary = normalizedCommentary
        } else {
            trimmedCommentary = nil
        }
        let pageKey = page.map(String.init) ?? "whole"
        let recordKey = readingRecordID ?? ""
        let commentaryKey = trimmedCommentary ?? ""
        let key = "user-book-annotation-create:\(id):\(audience.mutationKey)|reaction:\(reaction.rawValue)|page:\(pageKey)|record:\(recordKey)|commentary:\(commentaryKey)"
        let mutationID = try mutationID(for: key)
        let annotation: APIUserBookAnnotation
        do {
            annotation = try await service.createReaction(
                userBookId: id,
                reaction: reaction.rawValue,
                page: page,
                readingRecordID: selectedRecord?.id,
                commentary: trimmedCommentary,
                audience: audience,
                mutationID: mutationID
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

    /// Replaces one saved note's audience without changing its text. The server
    /// revalidates every selected ClubBook at mutation time, so a stale picker
    /// cannot grant access to a Club the reader can no longer write to.
    @discardableResult
    func updateNoteAudience(
        _ audience: UserBookAnnotationAudience,
        sharedWithCommunity: Bool? = nil,
        annotationID: String,
        for id: String
    ) async throws -> LibraryBook? {
        guard audience.isValid,
              let current = book(id: id),
              current.noteAnnotations.contains(where: { $0.annotationId == annotationID }),
              let service else {
            throw BookNoteDeletionError.unavailable
        }
        // Audience and the anonymous flag travel in one PATCH so a failure cannot leave the
        // privacy choice half applied.
        let sharedKey = sharedWithCommunity.map { ":community:\($0)" } ?? ""
        let key = "user-book-annotation-update:\(id):\(annotationID):\(audience.mutationKey)\(sharedKey)"
        let mutationID = try mutationID(for: key)
        let updated: APIUserBookAnnotation
        do {
            updated = try await service.updateAnnotation(
                userBookId: id,
                annotationID: annotationID,
                text: .omit,
                reaction: .omit,
                mutationID: mutationID,
                audience: audience,
                sharedWithCommunity: sharedWithCommunity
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

    /// Turns "Share with community" on or off for one saved note. Only PATCHes the flag, so
    /// text and audience are untouched. The accepted response replaces the snapshot, which
    /// is what keeps every screen showing the same state.
    @discardableResult
    func setNoteSharedWithCommunity(
        _ shared: Bool,
        annotationID: String,
        for id: String
    ) async throws -> LibraryBook? {
        guard let current = book(id: id),
              let annotation = current.noteAnnotations.first(where: { $0.annotationId == annotationID }),
              annotation.canShareWithCommunity || !shared,
              let service else {
            throw BookNoteDeletionError.unavailable
        }
        let key = "user-book-annotation-share:\(id):\(annotationID):\(shared)"
        let mutationID = try mutationID(for: key)
        let updated: APIUserBookAnnotation
        do {
            updated = try await service.updateAnnotation(
                userBookId: id,
                annotationID: annotationID,
                text: .omit,
                reaction: .omit,
                mutationID: mutationID,
                sharedWithCommunity: shared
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

    /// Removes only an annotation's reaction. Commentary is part of the same
    /// audience-scoped annotation and must survive a reaction deletion, so a
    /// reaction-bearing note is PATCHed with `reaction: null`; reaction-only
    /// annotations can be removed by their stable annotation ID.
    @discardableResult
    func deleteReaction(annotationID: String, for id: String) async throws -> LibraryBook? {
        guard let current = book(id: id),
              let annotation = current.noteAnnotations.first(where: { $0.annotationId == annotationID }),
              let service else {
            throw BookNoteDeletionError.unavailable
        }

        let applied: LibraryBook?
        if let text = annotation.text,
           !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            let key = "user-book-annotation-update:\(id):reaction:\(annotationID)"
            let mutationID = try mutationID(for: key)
            let updated: APIUserBookAnnotation
            do {
                updated = try await service.updateAnnotation(
                    userBookId: id,
                    annotationID: annotationID,
                    reaction: .null,
                    mutationID: mutationID
                )
            } catch {
                settleFailedMutation(key, error: error)
                throw error
            }
            completeMutation(key)
            let acceptedGeneration = acceptPersonalMutationBoundary()
            applied = apply(annotation: updated, for: id)
            if let applied {
                await refreshClubProjectionsAfterLibraryMutation(
                    for: applied.book,
                    generation: acceptedGeneration
                )
            }
        } else {
            let key = "user-book-annotation-delete:\(id):\(annotationID)"
            let mutationID = try mutationID(for: key)
            do {
                try await service.deleteAnnotation(
                    userBookId: id,
                    annotationID: annotationID,
                    mutationID: mutationID
                )
            } catch {
                settleFailedMutation(key, error: error)
                throw error
            }
            completeMutation(key)
            let acceptedGeneration = acceptPersonalMutationBoundary()
            applied = apply(
                annotations: current.noteAnnotations.filter { $0.annotationId != annotationID },
                for: id
            )
            if let applied {
                await refreshClubProjectionsAfterLibraryMutation(
                    for: applied.book,
                    generation: acceptedGeneration
                )
            }
        }
        return applied
    }

    /// Computes and applies the contract-safe audience for hiding one annotation
    /// from a ClubBook. The all-clubs audience is converted to explicit selected
    /// Clubs because the API cannot represent "all except this Club". Unknown or
    /// incomplete audiences fail closed rather than guessing.
    @discardableResult
    func hideReactionFromClub(
        annotationID: String,
        clubBookID: String,
        for id: String
    ) async throws -> LibraryBook? {
        guard let current = book(id: id),
              let annotation = current.noteAnnotations.first(where: { $0.annotationId == annotationID }) else {
            throw BookNoteDeletionError.unavailable
        }

        let audience: UserBookAnnotationAudience
        switch annotation.audience.visibility {
        case .club:
            guard annotation.audience.clubBookIDs.contains(clubBookID) else {
                throw BookNoteDeletionError.unavailable
            }
            let remaining = annotation.audience.clubBookIDs.filter { $0 != clubBookID }
            audience = remaining.isEmpty ? .private : .selectedClubs(remaining)
        case .allClubs:
            let options = await annotationAudienceOptions(for: current.book)
            let eligibleIDs = Set(options.map(\.clubBookID))
            guard eligibleIDs.contains(clubBookID) else {
                throw BookNoteDeletionError.unavailable
            }
            let remaining = eligibleIDs.subtracting([clubBookID]).sorted()
            audience = remaining.isEmpty ? .private : .selectedClubs(remaining)
        case .private, .unknown:
            throw BookNoteDeletionError.unavailable
        }

        return try await updateNoteAudience(audience, annotationID: annotationID, for: id)
    }

    /// Compatibility entry point for callers that still provide the visible note array.
    /// New writes create one audience-scoped annotation; a whole-array replacement is never
    /// sent because the annotation API requires stable IDs.
    @discardableResult
    func setNotes(_ notes: [String], for id: String) async throws -> LibraryBook? {
        guard let current = book(id: id), current.notesLoaded else {
            throw BookNoteDeletionError.unavailable
        }
        if notes == current.notes { return current }
        guard notes.count == current.notes.count + 1,
              notes.dropLast() == current.notes else {
            throw BookNoteDeletionError.unavailable
        }
        return try await addNote(notes.last ?? "", for: id)
    }
}
