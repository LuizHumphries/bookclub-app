import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct BookclubMemberLoadingRows: View {
    var body: some View {
        BookclubCard(padding: 0) {
            ForEach(0..<3, id: \.self) { index in
                HStack(spacing: BookclubSpace.gutter) {
                    Circle().fill(BookclubColor.surfaceContainerHigh)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        BookclubSkeletonLine(.bodyMd)
                        BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    BookclubSkeletonLine(.labelBold, width: BookclubSpace.stackMd)
                }
                .padding(.horizontal, BookclubSpace.cardPaddingLg)
                .padding(.vertical, BookclubSpace.stackSm)
                if index < 2 { BookclubRowDivider() }
            }
        }
    }
}
