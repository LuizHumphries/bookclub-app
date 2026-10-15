import Foundation
import SwiftUI

extension ReactionsModel {
    func openComposer() {
        guard book != nil else { return }
        pageReactionSaveError = nil
        reactionComposerDetent = .large
        isShowingReactionComposer = true
        loadAudienceOptions()
    }

    func loadAudienceOptions() {
        guard let sourceBook = book else { return }
        isLoadingAudienceOptions = true
        isAudienceOptionsLoaded = false
        audienceOptionsError = nil
        Task { @MainActor in
            defer { isLoadingAudienceOptions = false }
            do {
                clubOptions = try await store.pageReactionAudienceOptions(for: sourceBook)
                isAudienceOptionsLoaded = true
            } catch is CancellationError {
                return
            } catch {
                audienceOptionsError = localizedAPIErrorMessage(
                    for: error,
                    copy: copy,
                    fallback: copy.reactionsAudienceLoadFailed
                )
            }
        }
    }

    func loadMedia(_ reaction: APIPageReaction) async throws -> Data {
        if scope == .yours, let userBookID = route.userBookID {
            return try await store.pageReactionMedia(reaction, for: userBookID).value
        }
        if scope == .club,
           let clubID = activeClubID,
           let clubBookID = activeClubBookID {
            return try await service.getClubBookPageReactionMedia(
                clubID: clubID,
                clubBookID: clubBookID,
                page: reaction.bookPage,
                reactionID: reaction.reactionId
            ).value
        }
        throw BookNoteDeletionError.unavailable
    }

    func selectScope(_ value: ReactionsScope) {
        guard value != scope else { return }
        if value == .club, !route.hasClubScope {
            switch clubOptions.count {
            case 0: return
            case 1:
                selectedClub = clubOptions[0]
                clubSnapshot = nil
                clubAnnotations = []
                clubPageReactions = []
                scope = .club
                expandedGroups.removeAll()
                Task { await loadClub(option: clubOptions[0]) }
            default:
                isShowingClubPicker = true
            }
        } else {
            scope = value
            exactPage = nil
            expandedGroups.removeAll()
        }
    }

    func toggle(_ section: ReactionsFeedSection) {
        if expandedGroups.contains(section.id) {
            expandedGroups.remove(section.id)
        } else {
            expandedGroups.insert(section.id)
        }
    }

    func beginPageReactionReport(_ reaction: APIPageReaction) {
        reportPageReaction = reaction
        isShowingPageReactionReport = true
    }

    func resetScopeIfClubUnavailable(_ isAvailable: Bool) {
        guard !isAvailable, scope == .club, hasPersonalScope else { return }
        scope = .yours
        exactPage = nil
        expandedGroups.removeAll()
    }

    var noteReportTarget: SafetyReportTarget? {
        guard let annotation = reportAnnotation,
              let clubID = activeClubID,
              let clubBookID = activeClubBookID else { return nil }
        return .sharedNote(
            clubID: clubID,
            clubBookID: clubBookID,
            membershipID: annotation.membershipId,
            annotationID: annotation.annotationId
        )
    }

    var pageReactionReportTarget: SafetyReportTarget? {
        guard let reaction = reportPageReaction,
              let clubID = activeClubID,
              let clubBookID = activeClubBookID,
              let membershipID = reaction.author?.membershipId else { return nil }
        return .pageReaction(
            clubID: clubID,
            clubBookID: clubBookID,
            membershipID: membershipID,
            reactionID: reaction.reactionId
        )
    }
}
