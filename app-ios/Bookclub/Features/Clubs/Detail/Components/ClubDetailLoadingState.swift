import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubDetailLoadingState: View {
    let label: String

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Circle().fill(BookclubColor.surfaceContainerHigh)
                        .frame(width: ClubMark.Size.lg.side, height: ClubMark.Size.lg.side)
                    BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 4)
                    BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 3)
                    BookclubSkeletonLine(.bodyMd)
                        .padding(.top, BookclubSpace.s1)
                }
                BookclubCard(padding: BookclubSpace.cardPadding) {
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
            }
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 2)
                SharedReadingBooksLoadingCard(label: label)
            }
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 4)
                BookclubMemberLoadingRows()
            }
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 3)
                BookclubMemberLoadingRows()
            }
        }
        .bookclubSkeleton(label: label)
    }
}
