import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct SharedReadingWaitingCard: View {
    let copy: BookclubCopy
    var allowsMotion = true

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var isTurning = false

    private var motionIsDisabled: Bool {
        reduceMotion || !allowsMotion
    }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            HStack(spacing: BookclubSpace.gutter) {
                Image(systemName: "hourglass")
                    .bookclubIcon(BookclubIcon.xl)
                    .foregroundStyle(BookclubColor.primary)
                    .frame(
                        width: BookclubSpace.controlHeight,
                        height: BookclubSpace.controlHeight
                    )
                    .background(BookclubColor.primaryTint10)
                    .clipShape(Circle())
                    .rotationEffect(.degrees(isTurning && !motionIsDisabled ? 180 : 0))
                    .animation(motionIsDisabled ? nil : BookclubMotion.waiting, value: isTurning)
                    .accessibilityHidden(true)

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(copy.sharedReadingWaitingTitle)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(copy.sharedReadingWaitingBody)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .onAppear { isTurning = !motionIsDisabled }
        .onChange(of: reduceMotion) { _, reduced in
            isTurning = !reduced && allowsMotion
        }
        .accessibilityElement(children: .combine)
    }
}
