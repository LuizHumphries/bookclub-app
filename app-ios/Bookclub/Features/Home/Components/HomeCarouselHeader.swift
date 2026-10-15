import SwiftUI

/// The compact Home page marker stays beside a section title and disappears when the
/// section has no meaningful paging choice. The title remains the accessibility heading.
struct HomeCarouselHeader: View {
    let title: String
    let count: Int?
    let pageIndex: Int?
    let pageCount: Int?
    let pageAccessibility: String?
    let onAdjust: ((AccessibilityAdjustmentDirection) -> Void)?

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.stackSm) {
            HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.s1) {
                Text(title)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)
                    .accessibilityAddTraits(.isHeader)

                if pageCount == nil, let count {
                    Text(verbatim: String(count))
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurface.opacity(BookclubEmphasis.sectionHeaderCountOpacity))
                        .monospacedDigit()
                }
            }

            Spacer(minLength: 0)

            if let pageIndex, let pageCount, pageCount > 1 {
                HStack(spacing: BookclubSpace.micro) {
                    ForEach(0..<pageCount, id: \.self) { index in
                        Circle()
                            .fill(
                                index == pageIndex
                                    ? BookclubColor.onSurface
                                    : BookclubColor.onSurfaceVariant.opacity(
                                        BookclubEmphasis.homeCarouselInactiveDotOpacity
                                    )
                            )
                            .frame(
                                width: BookclubCoverMetric.compactTitleInset,
                                height: BookclubCoverMetric.compactTitleInset
                            )
                    }
                }
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(pageAccessibility ?? "")
                .accessibilityAdjustableAction { direction in
                    onAdjust?(direction)
                }
            }
        }
    }
}
