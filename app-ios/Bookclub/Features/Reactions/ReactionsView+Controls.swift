import Foundation
import SwiftUI

extension ReactionsView {
    @ViewBuilder
    var heroStage: some View {
        ReactionsHeroStage(
            title: copy.reactionsTitle,
            bookTitle: book?.title ?? copy.reactionsBookLoading,
            clubName: hasClubScope ? (clubName ?? copy.reactionsClub) : nil,
            backLabel: copy.backAction,
            onBack: { dismiss() }
        ) {
            if hasBothScopes {
                ReactionsScopeSelector(
                    scope: scope,
                    yoursLabel: copy.reactionsYours,
                    clubLabel: copy.reactionsClub,
                    onSelect: selectScope
                )
                .padding(.top, BookclubSpace.stackSm)
            }
        }
    }

    @ViewBuilder
    var utilityControls: some View {
        VStack(spacing: BookclubSpace.s1) {
            ReactionsPrivacyControl(
                // Club projections are inherently shared. Keep the filter slot in the stable
                // header geometry, but do not show a stale Yours selection while Club is active.
                selection: scope == .club ? .shared : privacyFilter,
                copy: copy,
                isEnabled: hasPersonalScope && scope == .yours,
                showsDisclosure: scope == .yours,
                onSelect: { filter in
                    privacyFilter = filter
                    exactPage = nil
                }
            )
            ReactionsUtilityLayout(
                forceStack: dynamicTypeSize.isAccessibilitySize,
                layoutDirection: layoutDirection
            ) {
                ReactionsSortControl(sort: sort, copy: copy) { value in
                    sort = value
                    expandedGroups.removeAll()
                }
                ReactionsJumpControl(
                    label: copy.reactionsJumpToPage,
                    isDisabled: isLoading,
                    onTap: { isShowingJump = true }
                )
            }
        }
    }

    @ViewBuilder
    var reactionAddControl: some View {
        if route.userBookID != nil || route.hasClubScope {
            ReactionAddButton(
                label: copy.reactionsAdd,
                isDisabled: isWorking || book == nil,
                sparkleTrigger: firstReactionSparkleTrigger,
                onAdd: {
                    guard book != nil else { return }
                    pageReactionSaveError = nil
                    reactionComposerDetent = .large
                    isShowingReactionComposer = true
                    loadAudienceOptions()
                }
            )
        }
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

    @ViewBuilder
    var content: some View {
        if isLoading && rows.isEmpty && visiblePageReactions.isEmpty {
            ReactionsLoadingState(copy: copy, isClub: scope == .club)
        } else if !feedSections.isEmpty {
            VStack(alignment: .leading, spacing: BookclubSpace.zero) {
                ReactionsFeedView(
                    sections: feedSections,
                    copy: copy,
                    scope: scope,
                    expandedGroups: expandedGroups,
                    loadMedia: { reaction in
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
                    },
                    onToggleSection: toggle,
                    onAudienceLegacy: beginAudienceEdit,
                    onDeleteLegacy: beginDelete,
                    onHideLegacy: hide,
                    onReportLegacy: report,
                    onDeletePageReaction: deletePageReaction,
                    onAudiencePageReaction: { reaction in
                        beginPageReactionAudienceEdit(reaction)
                    },
                    onHidePageReaction: { reaction in
                        hidePageReaction(reaction)
                    },
                    onReportPageReaction: { reaction in
                        reportPageReaction = reaction
                        isShowingPageReactionReport = true
                    },
                    viewerMembershipID: clubSnapshot?.club.viewerMembership?.id,
                    viewerName: viewerName,
                    viewerImage: viewerImage,
                    canMutateViewer: route.userBookID != nil,
                    canMutatePageReaction: scope == .club && clubSnapshot?.club.viewerMembership != nil
                )
                if exactPage != nil {
                    ReactionsShowAllAction(copy: copy) {
                        exactPage = nil
                    }
                    .padding(.top, BookclubSpace.stackSm)
                }
            }
        } else if let exactPage {
            ReactionsExactPageEmpty(copy: copy, page: exactPage) { self.exactPage = nil }
        } else {
            // intentionally no CTA: Add reaction is already the primary action above the feed when this route permits it.
            BookclubEmptyState(
                title: copy.reactionsEmptyTitle,
                message: scope == .club ? copy.reactionsClubEmptyBody : copy.reactionsYoursEmptyBody,
                glyph: "face.smiling",
                accent: .amber
            ) { EmptyView() }
        }
    }

    private func selectScope(_ value: ReactionsScope) {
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

    private func toggle(_ section: ReactionsFeedSection) {
        if expandedGroups.contains(section.id) {
            expandedGroups.remove(section.id)
        } else {
            expandedGroups.insert(section.id)
        }
    }
}
