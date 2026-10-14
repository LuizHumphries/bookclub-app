import SwiftUI

/// Collapsible section header with its hairlines.
struct MergedReactionSectionHeader: View {
    let section: ReactionsFeedSection
    let isExpanded: Bool
    let copy: BookclubCopy
    let onToggle: () -> Void

    var body: some View {
        Rectangle()
            .fill(BookclubColor.outlineVariant)
            .frame(height: BookclubRadius.hairline)
        Button(action: onToggle) {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                VStack(alignment: .leading, spacing: BookclubSpace.tightGap) {
                    Text(title)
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
        .accessibilityLabel(title)
        .accessibilityValue(copy.reactionsGroupAccessibility(section.count, isExpanded: isExpanded))
        .accessibilityAddTraits(.isHeader)

        Rectangle()
            .fill(BookclubColor.outlineVariant)
            .frame(height: BookclubRadius.hairline)
    }

    private var title: String {
        if let page = section.page {
            if let end = section.pageEnd { return copy.reactionsPageRange(page, end) }
            return copy.reactionsPage(page)
        }
        return copy.reactionsWholeBook
    }
}
