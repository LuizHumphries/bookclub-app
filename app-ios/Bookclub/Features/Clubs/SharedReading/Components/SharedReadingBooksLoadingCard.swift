import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct SharedReadingBooksLoadingCard: View {
    let label: String
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    var body: some View {
        BookclubCard(padding: 0) {
            if dynamicTypeSize.isAccessibilitySize {
                details
                    .padding(.horizontal, BookclubSpace.cardPaddingLg)
                    .padding(.vertical, BookclubSpace.cardPadding)
                artwork.frame(height: BookclubSelectedBook.accessibleCoverHeight)
            } else {
                details
                    .padding(.leading, BookclubSpace.cardPaddingLg)
                    .padding(.trailing, BookclubSelectedBook.textTrailingInset)
                    .padding(.vertical, BookclubSpace.cardPadding)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background { artwork }
            }
            BookclubRowDivider()
            ViewThatFits(in: .horizontal) {
                HStack(spacing: BookclubSpace.stackSm) {
                    BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6)
                    Spacer(minLength: BookclubSpace.stackSm)
                    BookclubSkeletonLine(.labelBold, width: BookclubSpace.s6 * 3)
                }
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6)
                    BookclubSkeletonLine(.labelBold, width: BookclubSpace.s6 * 3)
                }
            }
            .padding(.horizontal, BookclubSpace.cardPaddingLg)
            .padding(.vertical, BookclubSpace.s1)
            .frame(minHeight: BookclubSpace.tapTarget)
        }
        .bookclubSkeleton(label: label)
    }

    private var details: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            VStack(spacing: 0) {
                BookclubSkeletonLine(.headlineLg)
                BookclubSkeletonLine(.headlineLg)
            }
            BookclubSkeletonLine(.bodyMd, width: BookclubSpace.s6 * 2)
            BookclubSkeletonLine(.labelSm)
        }
    }

    private var artwork: some View {
        GeometryReader { proxy in
            BookclubColor.surfaceContainerHigh
                .frame(width: proxy.size.width * BookclubSelectedBook.coverWidthFraction)
                .mask(BookclubSelectedBook.leadingFade)
                .mask(BookclubSelectedBook.bottomFade)
                .frame(maxWidth: .infinity, alignment: .trailing)
        }
    }
}
