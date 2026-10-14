import Foundation
import SwiftUI

struct ReactionsLoadingState: View {
    let copy: BookclubCopy
    let isClub: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.zero) {
            ForEach(0..<2, id: \.self) { _ in
                Rectangle().fill(BookclubColor.outlineVariant).frame(height: BookclubRadius.hairline)
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    BookclubSkeletonLine(.headlineLg)
                    BookclubSkeletonLine(.bodyMd, width: BookclubSpace.s6 * 2)
                }
                .frame(minHeight: BookclubReactionsPageMetric.groupHeaderMinHeight)
                loadingRow(isClub: isClub)
                loadingRow(isClub: isClub)
            }
        }
        .bookclubSkeleton(label: copy.reactionsLoading)
    }

    private func loadingRow(isClub: Bool) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            if isClub {
                HStack(spacing: BookclubSpace.stackSm) {
                    Circle()
                        .fill(BookclubColor.surfaceContainerHigh)
                        .frame(width: BookclubSpace.avatarDefault, height: BookclubSpace.avatarDefault)
                    BookclubSkeletonLine(.bodyMd, width: BookclubSpace.s6 * 2)
                }
            }
            HStack(spacing: BookclubSpace.stackSm) {
                Circle().fill(BookclubColor.surfaceContainerHigh).frame(width: BookclubReactionsPageMetric.reactionGlyphBox, height: BookclubReactionsPageMetric.reactionGlyphBox)
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    BookclubSkeletonLine(.headlineSm)
                    BookclubSkeletonLine(.bodyMd, width: BookclubSpace.s6 * 2)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .frame(minHeight: isClub ? BookclubReactionsPageMetric.clubRowMinHeight : BookclubReactionsPageMetric.yoursRowMinHeight)
    }
}
