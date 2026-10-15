import Foundation

extension LibraryStore {
    /// Loads the complete UserBook-owned PageReaction feed. It is independent of legacy
    /// annotations and reading passes.
    @discardableResult
    func listPageReactions(for id: String) async throws -> [APIPageReaction] {
        guard let service else { throw BookNoteDeletionError.unavailable }
        return try await service.listUserBookReactions(userBookId: id)
    }

    /// Creates one owned PageReaction. The mutation key includes every submitted field so a
    /// retry can reuse the same UUID and an edited draft receives a fresh identity.
    @discardableResult
    func addPageReaction(
        content: PageReactionContent,
        page: Int,
        pageEnd: Int? = nil,
        visibility: PageReactionVisibility,
        clubBookIDs: [String] = [],
        for id: String
    ) async throws -> APIPageReaction {
        guard let service else { throw BookNoteDeletionError.unavailable }
        let key = "user-book-page-reaction-create:\(id):\(page):\(pageEnd.map(String.init) ?? ""):\(visibility.rawValue):\(clubBookIDs.sorted().joined(separator: ",")):\(pageReactionFingerprint(content))"
        let mutationID = try mutationID(for: key)
        do {
            let reaction = try await service.createUserBookPageReaction(
                userBookId: id,
                page: page,
                pageEnd: pageEnd,
                content: content,
                visibility: visibility,
                clubBookIDs: clubBookIDs,
                mutationID: mutationID
            )
            completeMutation(key)
            return reaction
        } catch {
            settleFailedMutation(key, error: error)
            throw error
        }
    }

    @discardableResult
    func addClubPageReaction(
        content: PageReactionContent,
        page: Int,
        pageEnd: Int? = nil,
        visibility: PageReactionVisibility,
        clubBookIDs: [String] = [],
        clubID: String,
        clubBookID: String
    ) async throws -> APIPageReaction {
        guard let clubService else { throw BookNoteDeletionError.unavailable }
        let key = "club-page-reaction-create:\(clubID):\(clubBookID):\(page):\(pageEnd.map(String.init) ?? ""):\(visibility.rawValue):\(clubBookIDs.sorted().joined(separator: ",")):\(pageReactionFingerprint(content))"
        let mutationID = try mutationID(for: key)
        do {
            let reaction = try await clubService.createClubBookPageReaction(
                clubID: clubID,
                clubBookID: clubBookID,
                page: page,
                pageEnd: pageEnd,
                content: content,
                visibility: visibility,
                clubBookIDs: clubBookIDs,
                mutationID: mutationID
            )
            completeMutation(key)
            return reaction
        } catch {
            settleFailedMutation(key, error: error)
            throw error
        }
    }

    /// Updates a Club-scoped PageReaction while retaining the same durable mutation
    /// identity semantics as owner mutations. This is used for the viewer's own Club
    /// row when they hide it from the current Club.
    @discardableResult
    func updateClubPageReaction(
        _ reaction: APIPageReaction,
        content: PageReactionContent? = nil,
        visibility: PageReactionVisibility? = nil,
        clubBookIDs: [String]? = nil,
        clubID: String,
        clubBookID: String
    ) async throws -> APIPageReaction {
        guard let clubService else { throw BookNoteDeletionError.unavailable }
        let key = "club-page-reaction-update:\(clubID):\(clubBookID):\(reaction.reactionId):\(pageReactionFingerprint(content)):\(visibility?.rawValue ?? ""):\(clubBookIDs?.sorted().joined(separator: ",") ?? "")"
        let mutationID = try mutationID(for: key)
        do {
            let updated = try await clubService.updateClubBookPageReaction(
                clubID: clubID,
                clubBookID: clubBookID,
                page: reaction.bookPage,
                reactionID: reaction.reactionId,
                content: content,
                visibility: visibility,
                clubBookIDs: clubBookIDs,
                mutationID: mutationID
            )
            completeMutation(key)
            return updated
        } catch {
            settleFailedMutation(key, error: error)
            throw error
        }
    }

    @discardableResult
    func updatePageReaction(
        _ reaction: APIPageReaction,
        content: PageReactionContent? = nil,
        visibility: PageReactionVisibility? = nil,
        clubBookIDs: [String]? = nil,
        for id: String
    ) async throws -> APIPageReaction {
        guard let service else { throw BookNoteDeletionError.unavailable }
        let key = "user-book-page-reaction-update:\(id):\(reaction.reactionId):\(pageReactionFingerprint(content)):\(visibility?.rawValue ?? ""):\(clubBookIDs?.sorted().joined(separator: ",") ?? "")"
        let mutationID = try mutationID(for: key)
        do {
            let updated = try await service.updateUserBookPageReaction(
                userBookId: id,
                page: reaction.bookPage,
                reactionID: reaction.reactionId,
                content: content,
                visibility: visibility,
                clubBookIDs: clubBookIDs,
                mutationID: mutationID
            )
            completeMutation(key)
            return updated
        } catch {
            settleFailedMutation(key, error: error)
            throw error
        }
    }

    func deletePageReaction(_ reaction: APIPageReaction, for id: String) async throws {
        guard let service else { throw BookNoteDeletionError.unavailable }
        let key = "user-book-page-reaction-delete:\(id):\(reaction.reactionId)"
        let mutationID = try mutationID(for: key)
        do {
            try await service.deleteUserBookPageReaction(
                userBookId: id,
                page: reaction.bookPage,
                reactionID: reaction.reactionId,
                mutationID: mutationID
            )
            completeMutation(key)
        } catch {
            settleFailedMutation(key, error: error)
            throw error
        }
    }

    /// A PageReaction media request is authenticated and starts at the immutable range start.
    func pageReactionMedia(_ reaction: APIPageReaction, for id: String) async throws -> APIResponse<Data> {
        guard let service else { throw BookNoteDeletionError.unavailable }
        return try await service.getUserBookPageReactionMedia(
            userBookId: id,
            page: reaction.bookPage,
            reactionID: reaction.reactionId
        )
    }
}
