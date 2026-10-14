import SwiftUI

struct PersonalBookLoadingState: View {
    let label: String

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
            HStack(alignment: .top, spacing: BookclubSpace.stackMd) {
                BookclubSkeletonCover(size: .lg)
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    BookclubSkeletonLine(.headlineMd)
                    BookclubSkeletonLine(.headlineMd)
                    BookclubSkeletonLine(.bodyMd)
                    BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                    Capsule().fill(BookclubColor.surfaceContainerHigh)
                        .frame(width: BookclubSpace.s6 * 2, height: BookclubSpace.badgeHeight)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            BookclubCard(padding: BookclubSpace.cardPadding) {
                HStack(spacing: BookclubSpace.gutter) {
                    Circle().fill(BookclubColor.surfaceContainerHigh)
                        .frame(width: BookclubSpace.readingDial, height: BookclubSpace.readingDial)
                    VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                        BookclubSkeletonLine(.headlineSm)
                        BookclubSkeletonLine(.bodyMd, width: BookclubSpace.s6 * 2)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
            }
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 3)
                HStack(spacing: BookclubSpace.s1) {
                    ForEach(0..<5, id: \.self) { _ in
                        RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                            .fill(BookclubColor.surfaceContainerHigh)
                            .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    }
                }
            }
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 2)
                BookclubCard(padding: BookclubSpace.cardPadding) {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                        BookclubSkeletonLine(.bodyMd)
                        HStack(spacing: BookclubSpace.stackSm) {
                            BookclubSkeletonLine(.bodyMd)
                            Circle().fill(BookclubColor.surfaceContainerHigh)
                                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                        }
                    }
                }
            }
        }
        .bookclubSkeleton(label: label)
    }
}
