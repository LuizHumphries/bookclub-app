import SwiftUI

/// A cold entry — a deep link rather than a tap from the club — has no book to draw yet.
struct ClubVaultLoadingState: View {
    let label: String

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
            HStack(alignment: .top, spacing: BookclubSpace.stackMd) {
                BookclubSkeletonCover(size: .hero)
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    BookclubSkeletonLine(.headlineMd)
                    BookclubSkeletonLine(.headlineMd)
                    BookclubSkeletonLine(.bodyMd, width: BookclubSpace.s6 * 2)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 3)
                ClubVaultVerdictLoading()
            }
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 4)
                ClubVaultLoadingRows(label: label)
            }
        }
        .bookclubSkeleton(label: label)
    }
}

struct ClubVaultVerdictLoading: View {
    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                HStack(alignment: .bottom, spacing: BookclubSpace.stackSm) {
                    BookclubSkeletonLine(.displayLg, width: BookclubSpace.s6)
                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6)
                        BookclubSkeletonLine(.labelBold, width: BookclubSpace.s6 * 2)
                    }
                    Spacer(minLength: 0)
                }
                BookclubSkeletonLine(.headlineSm)
            }
        }
    }
}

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
