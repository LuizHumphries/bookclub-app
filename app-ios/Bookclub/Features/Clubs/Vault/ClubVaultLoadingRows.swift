import SwiftUI

struct ClubVaultLoadingRows: View {
    let label: String

    var body: some View {
        VStack(spacing: BookclubSpace.gutter) {
            ForEach(0..<2, id: \.self) { _ in
                BookclubCard(padding: BookclubSpace.cardPadding) {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                        HStack(spacing: BookclubSpace.stackSm) {
                            Circle().fill(BookclubColor.surfaceContainerHigh)
                                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                                BookclubSkeletonLine(.bodyMd)
                                BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            BookclubSkeletonLine(.headlineSm, width: BookclubSpace.stackMd)
                        }
                        VStack(alignment: .leading, spacing: 0) {
                            BookclubSkeletonLine(.bodyLg)
                            BookclubSkeletonLine(.bodyLg)
                        }
                        .padding(BookclubSpace.stackSm)
                    }
                }
            }
        }
        .bookclubSkeleton(label: label)
    }
}
