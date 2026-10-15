import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubMemberActionRow: View {
    let title: String
    let systemImage: String
    let tint: Color
    let titleColor: Color
    let fill: Color
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: BookclubSpace.gutter) {
                Image(systemName: systemImage)
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(tint)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)

                Text(title)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(titleColor)

                Spacer(minLength: 0)

                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.outline)
            }
            .padding(.horizontal, BookclubSpace.cardPaddingLg)
            .frame(minHeight: BookclubSpace.controlHeight)
            .background(fill)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}
