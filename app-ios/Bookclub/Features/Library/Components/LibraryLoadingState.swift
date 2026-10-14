import SwiftUI

struct LibraryLoadingState: View {
    let label: String
    var viewMode: BookclubViewMode = .grid

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: BookclubSpace.s1) {
                    ForEach(0..<5, id: \.self) { index in
                        Capsule()
                            .fill(BookclubColor.surfaceContainerHigh)
                            .frame(
                                width: BookclubSpace.s6 + BookclubSpace.s1 * CGFloat(index + 1),
                                height: BookclubSpace.badgeHeight
                            )
                    }
                }
            }

            Group {
                if dynamicTypeSize.isBookclubAccessibilitySize {
                    VStack(spacing: BookclubSpace.s1) {
                        queryPlaceholder
                        queryPlaceholder
                    }
                } else {
                    HStack(spacing: BookclubSpace.s1) {
                        queryPlaceholder
                        queryPlaceholder
                    }
                }
            }

            if viewMode == .grid {
                LazyVGrid(
                    columns: libraryGridColumns,
                    alignment: .leading,
                    spacing: BookclubLibraryCardMetric.gridGap
                ) {
                    ForEach(0..<4, id: \.self) { _ in
                        VStack(alignment: .leading, spacing: BookclubLibraryCardMetric.contentGap) {
                            RoundedRectangle(cornerRadius: BookclubRadius.cover, style: .continuous)
                                .fill(BookclubColor.surfaceContainerHigh)
                                .aspectRatio(BookclubCoverMetric.widthToHeightRatio, contentMode: .fit)
                                .padding(.horizontal, BookclubLibraryCardMetric.coverInlineInset)
                            LibraryMetadataSlot {
                                VStack(spacing: 0) {
                                    ForEach(0..<BookclubLibraryCardMetric.titleLineCount, id: \.self) { _ in
                                        BookclubSkeletonLine(.labelBold)
                                    }
                                }
                            } author: {
                                BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                            }
                            LibraryStatusSlot {
                                BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6)
                            }
                        }
                        .padding(BookclubLibraryCardMetric.cardInset)
                        .background(BookclubColor.surfaceContainerLowest)
                        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
                    }
                }
            } else {
                BookclubCard(padding: 0) {
                    ForEach(0..<4, id: \.self) { index in
                        HStack(spacing: BookclubSpace.gutter) {
                            BookclubSkeletonCover()
                            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                                BookclubSkeletonLine(.bodyMd)
                                BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                                BookclubSkeletonLine(.labelSm, width: BookclubLibraryCardMetric.compactStatusMaxWidth)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            BookclubSkeletonLine(.labelSm, width: BookclubIcon.sm)
                        }
                        .padding(.horizontal, BookclubSpace.cardPaddingLg)
                        .padding(.vertical, BookclubSpace.stackSm)
                        if index < 3 { BookclubRowDivider() }
                    }
                }
            }
        }
        .bookclubSkeleton(label: label)
    }

    private var queryPlaceholder: some View {
        RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
            .fill(BookclubColor.surfaceContainerHigh)
            .frame(maxWidth: .infinity, minHeight: BookclubSpace.controlHeightSm)
    }
}
