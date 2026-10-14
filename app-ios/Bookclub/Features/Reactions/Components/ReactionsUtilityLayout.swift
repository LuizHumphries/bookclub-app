import SwiftUI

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
