import SwiftUI

/// Loading, empty and sectioned feed content below the controls.
struct ReactionsFeedItems: View {
    let model: ReactionsModel
    let copy: BookclubCopy

    var body: some View {
        if model.isLoading && model.rows.isEmpty && model.visiblePageReactions.isEmpty {
            ReactionsLoadingState(copy: copy, isClub: model.scope == .club)
        } else if !model.feedSections.isEmpty {
            VStack(alignment: .leading, spacing: BookclubSpace.zero) {
                LazyVStack(alignment: .leading, spacing: BookclubSpace.zero) {
                    ForEach(model.feedSections) { section in
                        sectionView(section)
                    }
                }
                if model.exactPage != nil {
                    ReactionsShowAllAction(copy: copy) {
                        model.exactPage = nil
                    }
                    .padding(.top, BookclubSpace.stackSm)
                }
            }
        } else if let exactPage = model.exactPage {
            ReactionsExactPageEmptyState(copy: copy, page: exactPage) { model.exactPage = nil }
        } else {
            ReactionsEmptyState(scope: model.scope, copy: copy)
        }
    }

    private func sectionView(_ section: ReactionsFeedSection) -> some View {
        let isExpanded = model.expandedGroups.contains(section.id)
        let visibleRows = reactionFeedSectionRows(section, isExpanded: isExpanded)
        let viewerMembershipID = model.clubSnapshot?.club.viewerMembership?.id
        return VStack(alignment: .leading, spacing: BookclubSpace.zero) {
            MergedReactionSectionHeader(
                section: section,
                isExpanded: isExpanded,
                copy: copy,
                onToggle: { model.toggle(section) }
            )
            if isExpanded {
                ReactionRowItems(
                    rows: visibleRows.legacyRows,
                    scope: model.scope,
                    copy: copy,
                    canMutateViewer: model.route.userBookID != nil,
                    viewerName: model.viewerName,
                    viewerImage: model.viewerImage,
                    onAudience: model.beginAudienceEdit,
                    onDelete: model.beginDelete,
                    onHide: model.hide,
                    onReport: model.report
                )
                PageReactionRowItems(
                    reactions: visibleRows.pageRows,
                    scope: model.scope,
                    copy: copy,
                    viewerMembershipID: viewerMembershipID,
                    viewerName: model.viewerName,
                    viewerImage: model.viewerImage,
                    canMutateViewer: model.route.userBookID != nil,
                    canMutatePageReaction: model.scope == .club && model.clubSnapshot?.club.viewerMembership != nil,
                    loadMedia: model.loadMedia,
                    onDelete: model.deletePageReaction,
                    onAudience: model.beginPageReactionAudienceEdit,
                    onHide: model.hidePageReaction,
                    onReport: model.beginPageReactionReport
                )
            }
        }
    }
}
