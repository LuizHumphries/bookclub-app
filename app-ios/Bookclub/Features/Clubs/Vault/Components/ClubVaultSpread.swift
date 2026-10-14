import SwiftUI

/// Five bars, one per rung, in the rung's own gold. A club's taste has a shape, and this
/// is the only place in the app that draws it.
struct ClubVaultSpread: View {
    let histogram: [Int]
    let copy: BookclubCopy

    private var tallest: Int { max(1, histogram.max() ?? 1) }

    var body: some View {
        HStack(alignment: .bottom, spacing: BookclubSpace.s1) {
            ForEach(Array(histogram.enumerated()), id: \.offset) { index, count in
                let star = index + 1

                VStack(spacing: BookclubSpace.s1) {
                    // Bottom-aligned inside a fixed track, so the bars share a floor and
                    // the tallest is always the full height rather than a fraction of a
                    // number the reader cannot see.
                    ZStack(alignment: .bottom) {
                        Color.clear

                        RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                            .fill(
                                count > 0
                                    ? BookclubGrade.style(forStar: star)
                                    : AnyShapeStyle(BookclubColor.surfaceContainerHigh)
                            )
                            .frame(
                                height: count > 0
                                    ? BookclubSpace.s6 * CGFloat(count) / CGFloat(tallest)
                                    : BookclubRadius.ghostBorder
                            )
                    }
                    .frame(height: BookclubSpace.s6)

                    Text(star.formatted())
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .monospacedDigit()
                }
                .frame(maxWidth: .infinity)
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(copy.clubVaultStarCount(star, count))
            }
        }
    }
}
