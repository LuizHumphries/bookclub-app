import SwiftUI

/// What Home looks like before the first load lands: the shape of the answer, in grey.
///
/// It mirrors the real layout — a four-number strip, the reading card, the club card —
/// because a skeleton that does not match what replaces it is just a different wrong
/// screen. `.redacted(.placeholder)` is the platform's own treatment for exactly this.
struct HomeLoadingState: View {
    let label: String

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
            BookclubCard(padding: BookclubSpace.cardPaddingLg) {
                HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                    ForEach(0..<4, id: \.self) { _ in
                        VStack(spacing: 0) {
                            BookclubSkeletonLine(.headlineMd, width: BookclubSpace.stackMd)
                            BookclubSkeletonLine(.labelSm)
                        }
                        .frame(maxWidth: .infinity)
                    }
                }
            }

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 3)
                BookclubCard(padding: 0) {
                    VStack(spacing: 0) {
                        HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                            BookclubSkeletonCover(size: .hero)
                            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                                BookclubSkeletonLine(.headlineSm)
                                BookclubSkeletonLine(.headlineSm, width: BookclubSpace.s6 * 2)
                                BookclubSkeletonLine(.bodyMd)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                        }
                        .padding(BookclubSpace.cardPaddingLg)
                        BookclubRowDivider()
                        HStack(spacing: BookclubSpace.gutter) {
                            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                                BookclubSkeletonLine(.headlineSm)
                                BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                            }
                            Circle().fill(BookclubColor.surfaceContainerHigh)
                                .frame(width: BookclubSpace.readingDial, height: BookclubSpace.readingDial)
                        }
                        .padding(.horizontal, BookclubSpace.cardPaddingLg)
                        .padding(.vertical, BookclubSpace.stackSm)
                    }
                }
            }

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 2)
                BookclubCard(padding: BookclubSpace.cardPaddingLg) {
                    HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                        Circle().fill(BookclubColor.surfaceContainerHigh)
                            .frame(width: ClubMark.Size.md.side, height: ClubMark.Size.md.side)
                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            BookclubSkeletonLine(.headlineSm)
                            BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                        }
                    }
                    .padding(.bottom, BookclubSpace.stackMd)
                    HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                        BookclubSkeletonCover(size: .md)
                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            BookclubSkeletonLine(.bodyMd)
                            BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                            Spacer(minLength: BookclubSpace.s1)
                            BookclubSkeletonLine(.labelSm)
                            Capsule().fill(BookclubColor.surfaceContainerHigh)
                                .frame(height: BookclubSpace.s1)
                        }
                        .frame(height: BookclubCover.Size.md.height)
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .bookclubSkeleton(label: label)
    }
}

// MARK: - Club
