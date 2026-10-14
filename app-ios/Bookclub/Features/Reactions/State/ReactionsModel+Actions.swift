import Foundation
import SwiftUI

extension ReactionsModel {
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
                toasts?.show(copy.reactionsDeleted)
            } catch {
                isWorking = false
                loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsDeleteFailed)
                toasts?.show(copy.reactionsDeleteFailed, isError: true)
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
            toasts?.show(copy.reactionsDeleted)
        } catch {
            isWorking = false
            loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsDeleteFailed)
            toasts?.show(copy.reactionsDeleteFailed)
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
                toasts?.show(copy.reactionsHidden)
            } catch {
                isWorking = false
                loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsHideFailed)
                toasts?.show(copy.reactionsHideFailed)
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
                toasts?.show(copy.reactionsHidden)
            } catch {
                isWorking = false
                loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsHideFailed)
                toasts?.show(copy.reactionsHideFailed, isError: true)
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

    func selectClub(_ option: ClubBookAudienceOption) {
        selectedClub = option
        clubSnapshot = nil
        clubAnnotations = []
        clubPageReactions = []
        isShowingClubPicker = false
        scope = .club
        expandedGroups.removeAll()
        Task { await loadClub(option: option) }
    }

    func applyAudience(_ selection: UserBookAnnotationAudience) {
        if let reaction = audiencePageReaction, let userBookID = route.userBookID {
            let visibility: PageReactionVisibility
            switch selection.visibility {
            case .allClubs: visibility = .allClubs
            case .private: visibility = .private
            case .club: visibility = .club
            case .unknown: return
            }
            isWorking = true
            Task { @MainActor in
                do {
                    let updated = try await store.updatePageReaction(
                        reaction,
                        visibility: visibility,
                        clubBookIDs: selection.clubBookIDs,
                        for: userBookID
                    )
                    ownerLoadGeneration += 1
                    pageReactions = pageReactions.map {
                        $0.reactionId == reaction.reactionId ? updated : $0
                    }
                    invalidateClubPageReactionFeed(after: updated)
                    isWorking = false
                    isShowingAudiencePicker = false
                    audiencePageReaction = nil
                    toasts?.show(copy.reactionsPrivacySaved)
                } catch {
                    isWorking = false
                    loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsPrivacySaveFailed)
                    toasts?.show(copy.reactionsPrivacySaveFailed)
                }
            }
            return
        }
        guard let annotationID = audienceAnnotationID, let userBookID = route.userBookID else { return }
        isWorking = true
        Task { @MainActor in
            do {
                try await store.updateNoteAudience(selection, annotationID: annotationID, for: userBookID)
                isWorking = false
                isShowingAudiencePicker = false
                audienceAnnotationID = nil
                toasts?.show(copy.reactionsPrivacySaved)
            } catch {
                isWorking = false
                loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsPrivacySaveFailed)
                toasts?.show(copy.reactionsPrivacySaveFailed)
            }
        }
    }

    func saveReaction(
        page: Int,
        content: PageReactionContent,
        visibility: PageReactionVisibility,
        clubBookIDs: [String]
    ) {
        let celebrateFirstReaction = shouldCelebrateFirstOwnerReaction
        pageReactionSaveError = nil
        isWorking = true
        Task { @MainActor in
            do {
                let reaction: APIPageReaction
                if let userBookID = route.userBookID {
                    reaction = try await store.addPageReaction(
                        content: content,
                        page: page,
                        visibility: visibility,
                        clubBookIDs: clubBookIDs,
                        for: userBookID
                    )
                    // An in-flight owner feed must not overwrite the
                    // accepted mutation when it resumes after this point.
                    ownerLoadGeneration += 1
                    pageReactions.append(reaction)
                    invalidateClubPageReactionFeed(after: reaction)
                } else if let clubID = activeClubID, let clubBookID = activeClubBookID {
                    reaction = try await store.addClubPageReaction(
                        content: content,
                        page: page,
                        visibility: visibility,
                        clubBookIDs: clubBookIDs,
                        clubID: clubID,
                        clubBookID: clubBookID
                    )
                    // A Club create can be private or personalized. The Club
                    // response is not a visibility projection for this viewer,
                    // so refresh the authoritative shared feed instead of
                    // appending the mutation response into it.
                    _ = reaction
                    // The server ensures the owner UserBook for a Club-only
                    // create. Refresh the shared library projection so the
                    // private result is discoverable from Yours later; a
                    // refresh failure must not turn an accepted create into
                    // a failed publish.
                    _ = await store.reload()
                    await loadClub()
                } else {
                    throw BookNoteDeletionError.unavailable
                }
                isWorking = false
                isShowingReactionComposer = false
                if route.userBookID != nil { scope = .yours }
                privacyFilter = .all
                exactPage = nil
                expandedGroups.removeAll()
                if celebrateFirstReaction && !firstReactionCelebrated {
                    firstReactionCelebrated = true
                    firstReactionSparkleTrigger += 1
                    toasts?.show(copy.reactionsFirstSaved)
                } else {
                    toasts?.show(copy.reactionsSaved)
                }
            } catch {
                isWorking = false
                pageReactionSaveError = localizedAPIErrorMessage(
                    for: error,
                    copy: copy,
                    fallback: copy.reactionsSaveFailed
                )
                toasts?.show(copy.reactionsSaveFailed, isError: true)
            }
        }
    }
}
