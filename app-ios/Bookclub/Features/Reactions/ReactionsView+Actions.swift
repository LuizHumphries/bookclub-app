import Foundation
import SwiftUI

extension ReactionsView {
    func beginAudienceEdit(_ row: ReactionProjection) {
        guard route.userBookID != nil else { return }
        let annotationID = row.annotationID
        audiencePageReaction = nil
        audienceAnnotationID = annotationID
        audienceInitialSelection = row.audience ?? .private
        isShowingAudiencePicker = true
        isLoadingAudienceOptions = true
        Task { @MainActor in
            if let sourceBook = entry?.book ?? book {
                clubOptions = await store.annotationAudienceOptions(for: sourceBook)
            } else {
                clubOptions = []
            }
            isLoadingAudienceOptions = false
        }
    }

    func beginPageReactionAudienceEdit(_ reaction: APIPageReaction) {
        guard route.userBookID != nil else { return }
        audiencePageReaction = reaction
        audienceAnnotationID = nil
        let initialVisibility: UserBookAnnotationVisibility
        switch reaction.visibility {
        case .allClubs: initialVisibility = .allClubs
        case .private: initialVisibility = .private
        case .club: initialVisibility = .club
        }
        audienceInitialSelection = UserBookAnnotationAudience(
            visibility: initialVisibility,
            clubBookIDs: reaction.clubBookIds
        )
        isShowingAudiencePicker = true
        isLoadingAudienceOptions = true
        Task { @MainActor in
            if let sourceBook = entry?.book ?? book {
                clubOptions = await store.annotationAudienceOptions(for: sourceBook)
            } else {
                clubOptions = []
            }
            isLoadingAudienceOptions = false
        }
    }

    func beginDelete(_ row: ReactionProjection) {
        pendingDelete = row
        isConfirmingDelete = true
    }

    func deletePageReaction(_ reaction: APIPageReaction) {
        let ownsClubReaction = scope == .club
            && clubSnapshot?.club.viewerMembership?.id != nil
            && reaction.author?.membershipId == clubSnapshot?.club.viewerMembership?.id
        guard !isWorking, (route.userBookID != nil || ownsClubReaction) else { return }
        pendingPageReactionDelete = reaction
        isConfirmingPageReactionDelete = true
    }

    func confirmPageReactionDelete(_ reaction: APIPageReaction) {
        let ownsClubReaction = scope == .club
            && clubSnapshot?.club.viewerMembership?.id != nil
            && reaction.author?.membershipId == clubSnapshot?.club.viewerMembership?.id
        guard !isWorking, (route.userBookID != nil || ownsClubReaction) else { return }
        isWorking = true
        Task { @MainActor in
            do {
                let owner: (userBookID: String, reaction: APIPageReaction)?
                if let userBookID = route.userBookID {
                    owner = (userBookID, reaction)
                } else {
                    owner = try await resolveOwnedPageReaction(reaction)
                }
                guard let owner else { throw BookNoteDeletionError.unavailable }
                try await store.deletePageReaction(owner.reaction, for: owner.userBookID)
                ownerLoadGeneration += 1
                pageReactions.removeAll { $0.reactionId == owner.reaction.reactionId }
                clubLoadGeneration += 1
                clubPageReactions.removeAll { $0.reactionId == owner.reaction.reactionId }
                if scope == .club || route.hasClubScope {
                    Task { await loadClub() }
                }
                isWorking = false
                toasts.show(copy.reactionsDeleted)
            } catch {
                isWorking = false
                loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsDeleteFailed)
                toasts.show(copy.reactionsDeleteFailed, isError: true)
            }
        }
    }

    func delete(_ row: ReactionProjection) async {
        guard let userBookID = route.userBookID else { return }
        isWorking = true
        do {
            _ = try await store.deleteReaction(annotationID: row.annotationID, for: userBookID)
            suppressedAnnotationIDs.insert(row.annotationID)
            isWorking = false
            toasts.show(copy.reactionsDeleted)
        } catch {
            isWorking = false
            loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsDeleteFailed)
            toasts.show(copy.reactionsDeleteFailed)
        }
    }

    func hide(_ row: ReactionProjection) {
        guard let userBookID = route.userBookID,
              let clubBookID = activeClubBookID else { return }
        isWorking = true
        Task { @MainActor in
            do {
                _ = try await store.hideReactionFromClub(
                    annotationID: row.annotationID,
                    clubBookID: clubBookID,
                    for: userBookID
                )
                suppressedClubReactionIDs.insert(clubReactionSuppressionKey(for: row.annotationID, clubBookID: clubBookID))
                isWorking = false
                toasts.show(copy.reactionsHidden)
            } catch {
                isWorking = false
                loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsHideFailed)
                toasts.show(copy.reactionsHideFailed)
            }
        }
    }

    func hidePageReaction(_ reaction: APIPageReaction) {
        guard scope == .club,
              activeClubID != nil,
              let clubBookID = activeClubBookID,
              let viewerMembershipID = clubSnapshot?.club.viewerMembership?.id,
              reaction.author?.membershipId == viewerMembershipID,
              !isWorking else { return }
        isWorking = true
        Task { @MainActor in
            do {
                // Club projections intentionally omit owner audience IDs. Resolve the
                // viewer's private UserBook projection first so a public `club` row can
                // never be used as the source for a destructive audience mutation.
                guard let (ownerUserBookID, ownedReaction) = try await resolveOwnedPageReaction(reaction) else {
                    throw BookNoteDeletionError.unavailable
                }
                let eligibleIDs: [String]
                if ownedReaction.visibility == .allClubs {
                    guard let sourceBook = book else { throw BookNoteDeletionError.unavailable }
                    // all_clubs needs a fresh eligibility projection to preserve every
                    // other ClubBook. Never fall back to stale/partial picker options
                    // and accidentally privatize a reaction.
                    eligibleIDs = try await store.pageReactionAudienceOptions(for: sourceBook).map(\.clubBookID)
                    guard !eligibleIDs.isEmpty else { throw BookNoteDeletionError.unavailable }
                } else {
                    eligibleIDs = []
                }
                guard let audience = pageReactionAudienceAfterHidingFromClub(
                    ownedReaction,
                    clubBookID: clubBookID,
                    eligibleClubBookIDs: eligibleIDs
                ) else {
                    throw BookNoteDeletionError.unavailable
                }
                let updated = try await store.updatePageReaction(
                    ownedReaction,
                    visibility: audience.visibility,
                    clubBookIDs: audience.clubBookIDs,
                    for: ownerUserBookID
                )
                ownerLoadGeneration += 1
                if ownerUserBookID == route.userBookID {
                    pageReactions = pageReactions.map {
                        $0.reactionId == ownedReaction.reactionId ? updated : $0
                    }
                } else {
                    pageReactions.append(updated)
                }
                // Invalidate any feed request that began before the accepted audience
                // mutation, then remove the current projection immediately. The
                // authoritative reload below reconciles the server's final projection.
                invalidateClubPageReactionFeed(after: updated)
                isWorking = false
                toasts.show(copy.reactionsHidden)
            } catch {
                isWorking = false
                loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsHideFailed)
                toasts.show(copy.reactionsHideFailed, isError: true)
            }
        }
    }

    private func resolveOwnedPageReaction(
        _ publicReaction: APIPageReaction
    ) async throws -> (userBookID: String, reaction: APIPageReaction)? {
        var ownerUserBookID = route.userBookID
        if ownerUserBookID == nil, let sourceBook = book {
            ownerUserBookID = store.books.first {
                $0.book.id == sourceBook.id || (
                    $0.book.externalId != nil && $0.book.externalId == sourceBook.externalId
                )
            }?.id
        }
        if ownerUserBookID == nil {
            _ = await store.reload()
            if let sourceBook = book {
                ownerUserBookID = store.books.first {
                    $0.book.id == sourceBook.id || (
                        $0.book.externalId != nil && $0.book.externalId == sourceBook.externalId
                    )
                }?.id
            }
        }
        guard let ownerUserBookID else { return nil }
        let ownerReactions = try await store.listPageReactions(for: ownerUserBookID)
        guard let ownedReaction = ownerReactions.first(where: {
            $0.reactionId == publicReaction.reactionId
                && $0.bookPage == publicReaction.bookPage
        }) else {
            return nil
        }
        return (ownerUserBookID, ownedReaction)
    }

    func invalidateClubPageReactionFeed(after reaction: APIPageReaction) {
        // A personal-only route can still switch into a selected ClubBook from
        // the scope picker. Invalidate that active projection as well as routes
        // that arrived with an embedded club context.
        guard activeClubID != nil, activeClubBookID != nil else { return }
        clubLoadGeneration += 1
        if let clubBookID = activeClubBookID {
            let remainsVisible: Bool
            switch reaction.visibility {
            case .allClubs: remainsVisible = true
            case .club: remainsVisible = reaction.clubBookIds.contains(clubBookID)
            case .private: remainsVisible = false
            }
            if !remainsVisible {
                clubPageReactions.removeAll { $0.reactionId == reaction.reactionId }
            }
        }
        Task { await loadClub() }
    }

    func clubReactionSuppressionKey(for annotationID: String, clubBookID: String? = nil) -> String {
        "\(clubBookID ?? activeClubBookID ?? ""):\(annotationID)"
    }

    func report(_ row: ReactionProjection) {
        guard row.viewerIdentityKnown,
              let annotation = clubAnnotations.first(where: { $0.annotationId == row.annotationID }),
              !row.isViewer else { return }
        reportAnnotation = annotation
        isShowingReport = true
    }
}
