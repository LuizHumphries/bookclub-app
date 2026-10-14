import Foundation
import SwiftUI

struct ReactionsFeedView: View {
    let sections: [ReactionsFeedSection]
    let copy: BookclubCopy
    let scope: ReactionsScope
    let expandedGroups: Set<String>
    let loadMedia: ((APIPageReaction) async throws -> Data)?
    let onToggleSection: (ReactionsFeedSection) -> Void
    let onAudienceLegacy: (ReactionProjection) -> Void
    let onDeleteLegacy: (ReactionProjection) -> Void
    let onHideLegacy: (ReactionProjection) -> Void
    let onReportLegacy: (ReactionProjection) -> Void
    let onDeletePageReaction: (APIPageReaction) -> Void
    let onAudiencePageReaction: (APIPageReaction) -> Void
    let onHidePageReaction: (APIPageReaction) -> Void
    let onReportPageReaction: (APIPageReaction) -> Void
    let viewerMembershipID: String?
    let viewerName: String?
    let viewerImage: String?
    let canMutateViewer: Bool
    let canMutatePageReaction: Bool

    var body: some View {
        LazyVStack(alignment: .leading, spacing: BookclubSpace.zero) {
            ForEach(sections) { section in
                let isExpanded = expandedGroups.contains(section.id)
                let visibleRows = reactionFeedSectionRows(section, isExpanded: isExpanded)
                VStack(alignment: .leading, spacing: BookclubSpace.zero) {
                    Rectangle()
                        .fill(BookclubColor.outlineVariant)
                        .frame(height: BookclubRadius.hairline)
                    Button { onToggleSection(section) } label: {
                        HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                            VStack(alignment: .leading, spacing: BookclubSpace.tightGap) {
                                Text(sectionTitle(section))
                                    .bookclubText(.headlineLg)
                                    .foregroundStyle(BookclubColor.onSurface)
                                    .fixedSize(horizontal: false, vertical: true)
                                Text(copy.reactionsCount(section.count))
                                    .bookclubText(.bodyMd)
                                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            Image(systemName: isExpanded ? "chevron.up" : "chevron.down")
                                .bookclubIcon(BookclubIcon.md)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .frame(width: BookclubReactionsPageMetric.rowActionBox, height: BookclubReactionsPageMetric.rowActionBox)
                        }
                        .padding(.vertical, BookclubSpace.stackSm)
                    }
                    .buttonStyle(BookclubPressStyle())
                    .frame(minHeight: BookclubReactionsPageMetric.groupHeaderMinHeight)
                    .accessibilityLabel(sectionTitle(section))
                    .accessibilityValue(copy.reactionsGroupAccessibility(section.count, isExpanded: isExpanded))
                    .accessibilityAddTraits(.isHeader)

                    Rectangle()
                        .fill(BookclubColor.outlineVariant)
                        .frame(height: BookclubRadius.hairline)

                    if isExpanded {
                        ForEach(visibleRows.legacyRows) { row in
                            ReactionsRowView(
                                row: row,
                                scope: scope,
                                copy: copy,
                                onAudience: { onAudienceLegacy(row) },
                                onDelete: { onDeleteLegacy(row) },
                                onHide: { onHideLegacy(row) },
                                onReport: { onReportLegacy(row) },
                                canMutateViewer: canMutateViewer,
                                viewerName: viewerName,
                                viewerImage: viewerImage
                            )
                        }
                        ForEach(visibleRows.pageRows, id: \.reactionId) { reaction in
                            let isViewer = scope == .club &&
                                viewerMembershipID != nil &&
                                reaction.author?.membershipId == viewerMembershipID
                            PageReactionRowView(
                                reaction: reaction,
                                copy: copy,
                                scope: scope,
                                isViewer: isViewer,
                                viewerName: viewerName,
                                viewerImage: viewerImage,
                                canMutateViewer: scope == .yours ? canMutateViewer : canMutatePageReaction,
                                loadMedia: loadMedia,
                                onDelete: { onDeletePageReaction(reaction) },
                                onAudience: scope == .yours && canMutateViewer ? { onAudiencePageReaction(reaction) } : nil,
                                onHide: scope == .club && isViewer ? { onHidePageReaction(reaction) } : nil,
                                onReport: scope == .club &&
                                    viewerMembershipID != nil &&
                                    reaction.author?.membershipId != nil &&
                                    !reaction.profileRestricted &&
                                    !reaction.contentRestricted &&
                                    reaction.content != nil &&
                                    !isViewer ? { onReportPageReaction(reaction) } : nil
                            )
                        }
                    }
                }
            }
        }
    }

    private func sectionTitle(_ section: ReactionsFeedSection) -> String {
        if let page = section.page {
            if let end = section.pageEnd { return copy.reactionsPageRange(page, end) }
            return copy.reactionsPage(page)
        }
        return copy.reactionsWholeBook
    }
}

/// Chooses the two-column utility row from the actual proposed content width. A regular
/// `ViewThatFits` measures Menu labels at their unconstrained intrinsic width and can therefore
/// incorrectly stack a 393pt phone; this layout keeps the 120pt minimum-column threshold while
/// allowing the same controls to reflow at narrow and accessibility sizes.
struct ReactionsUtilityLayout: Layout {
    let forceStack: Bool
    let layoutDirection: LayoutDirection

    private var minimumRowWidth: CGFloat {
        BookclubReactionsPageMetric.minimumTextColumn * 2 + BookclubSpace.s6
    }

    func sizeThatFits(
        proposal: ProposedViewSize,
        subviews: Subviews,
        cache: inout ()
    ) -> CGSize {
        guard !subviews.isEmpty else { return .zero }
        let availableWidth = proposal.width ?? minimumRowWidth
        let stack = forceStack || availableWidth < minimumRowWidth

        if stack {
            let heights = subviews.map { $0.sizeThatFits(.init(width: availableWidth, height: nil)).height }
            return CGSize(
                width: availableWidth,
                height: heights.reduce(.zero, +) + BookclubSpace.stackSm * CGFloat(max(0, heights.count - 1))
            )
        }

        let columnWidth = max(.zero, (availableWidth - BookclubSpace.stackSm * CGFloat(subviews.count - 1)) / CGFloat(subviews.count))
        let heights = subviews.map { $0.sizeThatFits(.init(width: columnWidth, height: nil)).height }
        return CGSize(width: availableWidth, height: heights.max() ?? .zero)
    }

    func placeSubviews(
        in bounds: CGRect,
        proposal: ProposedViewSize,
        subviews: Subviews,
        cache: inout ()
    ) {
        guard !subviews.isEmpty else { return }
        let stack = forceStack || bounds.width < minimumRowWidth

        if stack {
            var y = bounds.minY
            for subview in subviews {
                let height = subview.sizeThatFits(.init(width: bounds.width, height: nil)).height
                subview.place(
                    at: CGPoint(x: bounds.minX, y: y),
                    anchor: .topLeading,
                    proposal: .init(width: bounds.width, height: height)
                )
                y += height + BookclubSpace.stackSm
            }
            return
        }

        let columnWidth = max(.zero, (bounds.width - BookclubSpace.stackSm * CGFloat(subviews.count - 1)) / CGFloat(subviews.count))
        let heights = subviews.map { $0.sizeThatFits(.init(width: columnWidth, height: nil)).height }
        for index in subviews.indices {
            let visualIndex = layoutDirection == .rightToLeft ? subviews.count - index - 1 : index
            let x = bounds.minX + CGFloat(visualIndex) * (columnWidth + BookclubSpace.stackSm)
            subviews[index].place(
                at: CGPoint(x: x, y: bounds.minY),
                anchor: .topLeading,
                proposal: .init(width: columnWidth, height: heights[index])
            )
        }
    }
}
