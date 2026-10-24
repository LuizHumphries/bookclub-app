import Foundation

extension LibraryStore {
    @discardableResult
    func createClub(
        name: String,
        description: String?,
        avatarPreset: String? = nil,
        readingMode: ClubReadingMode = .freeChoice,
        sharedReadingDurationDays: Int? = nil,
        lateJoinPolicy: ClubLateJoinPolicy? = nil,
        allowsReadingImport: Bool? = nil
    ) async throws -> ClubSummary? {
        guard let clubService else { return nil }
        let club = try await clubService.createClub(
            name: name,
            description: description,
            avatarPreset: avatarPreset,
            readingMode: readingMode,
            sharedReadingDurationDays: sharedReadingDurationDays,
            lateJoinPolicy: lateJoinPolicy,
            allowsReadingImport: allowsReadingImport
        )
        let summary = ClubSummary(apiClub: club, memberCount: 1, reading: nil)
        clubs.removeAll { $0.id == summary.id }
        clubs.insert(summary, at: 0)
        return summary
    }

    @discardableResult
    func acceptClubInvitation(
        token: String,
        clientMutationID: String? = nil
    ) async throws -> APIClub {
        guard let clubService else { throw ClubServiceError.unavailable }
        let club = try await clubService.acceptInvitation(
            token: token,
            clientMutationID: clientMutationID
        )
        // Transport is deliberately pure with respect to the store. The invitation gate
        // must first prove that this response still belongs to the current intent before
        // publishing it locally.
        return club
    }

    /// Publishes the Club returned by an accepted invitation before any follow-up GET.
    /// List-only fields are preserved when this is a replay of an already visible Club;
    /// a new membership starts with the one member we know exists (the accepting user).
    func upsertAcceptedClub(_ club: APIClub) {
        // A successful explicit rejoin is the one response that is allowed to retire a
        // removal tombstone immediately. Old list responses remain fenced by the
        // accepted overlay until a later generation reconciles them.
        clubRemovalTombstones.removeValue(forKey: club.id)
        clubService?.allowSnapshot(for: club.id)
        clubJoinFeedback = ClubJoinFeedback(clubID: club.id, token: UUID())
        let existing = clubs.first { $0.id == club.id }
        let summary = ClubSummary(
            apiClub: club,
            memberCount: existing?.memberCount ?? 1,
            reading: existing?.reading,
            bookCount: existing?.bookCount ?? 0,
            bookConnections: existing?.bookConnections ?? []
        )

        acceptedClubOverlays[club.id] = AcceptedClubOverlay(
            summary: summary,
            // The next list generation is the first response allowed to retire this
            // acceptance. Any request already in flight began before the acceptance.
            minimumReconcileGeneration: reloadGeneration &+ 1
        )
        acceptedClubOverlayOrder.removeAll { $0 == club.id }
        acceptedClubOverlayOrder.insert(club.id, at: 0)

        if let index = clubs.firstIndex(where: { $0.id == club.id }) {
            clubs[index] = summary
        } else {
            clubs.insert(summary, at: 0)
        }
    }

    /// The Clubs tab card shows the active-member count of the cached roster; a member
    /// action elsewhere changes it without a list reload.
    func updateClubMemberCount(id: String, count: Int) {
        guard let index = clubs.firstIndex(where: { $0.id == id }) else { return }
        clubs[index] = clubs[index].withMemberCount(count)
    }

    func consumeClubJoinFeedback(_ feedback: ClubJoinFeedback) {
        guard clubJoinFeedback == feedback else { return }
        clubJoinFeedback = nil
    }

    /// Applies an authoritative Club response from a nested management screen to the
    /// detail/list projection that is already on screen. The invitation coordinator uses
    /// this callback after a state conflict so a closed Club cannot leave the detail screen
    /// advertising the old open capabilities.
    func updateClubProjection(_ club: APIClub) {
        clubService?.applyUpdatedClub(club)
        let existing = clubs.first { $0.id == club.id }
        let summary = ClubSummary(
            apiClub: club,
            memberCount: existing?.memberCount ?? 0,
            reading: existing?.reading,
            bookCount: existing?.bookCount ?? 0,
            bookConnections: existing?.bookConnections ?? []
        )
        if let index = clubs.firstIndex(where: { $0.id == club.id }) {
            clubs[index] = summary
        }

        authoritativeClubOverlays[club.id] = AuthoritativeClubOverlay(
            club: club,
            summary: summary,
            minimumReconcileGeneration: reloadGeneration &+ 1
        )
        authoritativeClubOverlayOrder.removeAll { $0 == club.id }
        authoritativeClubOverlayOrder.insert(club.id, at: 0)

    }

    /// Applies a mutation response to both the list and the service cache. The current
    /// detail content remains in place until its coordinated refresh completes.
    func applyUpdatedClub(_ club: APIClub) {
        updateClubProjection(club)
    }

    func removeClub(id: String) {
        let removalGeneration = beginReload()
        clubRemovalTombstones[id] = removalGeneration
        // Any reload that was in flight now belongs to an older generation and can no
        // longer publish a terminal loading state. The removal itself is the terminal
        // state for the invalidated request.
        isLoading = false
        acceptedClubOverlays.removeValue(forKey: id)
        acceptedClubOverlayOrder.removeAll { $0 == id }
        authoritativeClubOverlays.removeValue(forKey: id)
        authoritativeClubOverlayOrder.removeAll { $0 == id }
        clubs.removeAll { $0.id == id }
        clubService?.forgetSnapshot(for: id)
    }
}
