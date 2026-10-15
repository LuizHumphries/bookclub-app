import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubRulesInfoBlock: View {
    let icon: String
    let title: String
    let description: String
    let details: [ClubRuleInfoDetail]

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                HStack(spacing: BookclubSpace.stackSm) {
                    Image(systemName: icon)
                        .bookclubIcon(BookclubIcon.md)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                        .background(BookclubColor.surfaceContainerHigh)
                        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))

                    Text(title)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                }

                Text(description)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    ForEach(details) { detail in
                        let strongStyle = BookclubTextStyle.bodyMdStrong
                        let detailText = Text(detail.label)
                            .font(Font(strongStyle.resolved(for: dynamicTypeSize)))
                            .foregroundColor(BookclubColor.onSurface)
                            + Text(": ")
                            .foregroundColor(BookclubColor.onSurface)
                            + Text(detail.explanation)
                            .foregroundColor(BookclubColor.onSurfaceVariant)

                        detailText
                            .bookclubText(.bodyMd)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

// MARK: - Detail
