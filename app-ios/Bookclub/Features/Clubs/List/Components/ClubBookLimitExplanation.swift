import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// The in-picker explanation shown when a Club has reached its available-book limit.
/// The artwork is decorative; the localized tag and copy remain native and readable
/// with Dynamic Type and VoiceOver.
struct ClubBookLimitExplanation: View {
    let copy: BookclubCopy

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
            ZStack(alignment: .topTrailing) {
                Image("ClubBookLimitComingSoon")
                    .resizable()
                    .scaledToFit()
                    .frame(maxWidth: .infinity)
                    .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.cover, style: .continuous))
                    .accessibilityHidden(true)

                HStack(spacing: BookclubSpace.micro) {
                    Image(systemName: "sparkles")
                        .bookclubIcon(BookclubIcon.xs)
                        .accessibilityHidden(true)
                    Text(copy.clubLimitSheetTag)
                        .bookclubText(.labelSm)
                }
                .foregroundStyle(BookclubColor.onPrimaryFixedVariant)
                .padding(.horizontal, BookclubSpace.s1)
                .padding(.vertical, BookclubSpace.tightGap)
                .background(BookclubColor.primaryFixed, in: Capsule())
                .padding(BookclubSpace.s1)
                .accessibilityElement(children: .combine)
            }

            Text(copy.clubBookLimitTitle)
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)

            Text(copy.clubBookLimitBody)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            Text(copy.clubBookLimitTiming)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
