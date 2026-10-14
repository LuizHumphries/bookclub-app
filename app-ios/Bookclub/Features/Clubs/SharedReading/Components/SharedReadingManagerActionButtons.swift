import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct SharedReadingManagerActionButtons: View {
    let copy: BookclubCopy
    let canChoose: Bool
    let canStartPoll: Bool
    let isSubmitting: Bool
    let onChooseManual: () -> Void
    let onChooseRandom: () -> Void
    let onStartPoll: () -> Void

    var body: some View {
        VStack(spacing: BookclubSpace.s1) {
            action(copy.sharedReadingChooseManual, detail: copy.sharedReadingManualHint,
                   icon: "book.closed", accent: .cobalt, enabled: canChoose, onTap: onChooseManual)
            action(copy.sharedReadingChooseRandom, detail: copy.sharedReadingRandomHint,
                   icon: "shuffle", accent: .amber, enabled: canChoose, onTap: onChooseRandom)
            action(copy.sharedReadingStartPoll, detail: copy.sharedReadingPollHint,
                   icon: "person.2", accent: .moss, enabled: canStartPoll, onTap: onStartPoll)
        }
    }

    private func action(
        _ title: String,
        detail: String,
        icon: String,
        accent: BookclubAccent,
        enabled: Bool,
        onTap: @escaping () -> Void
    ) -> some View {
        Button(action: onTap) {
            HStack(spacing: BookclubSpace.stackSm) {
                Image(systemName: icon)
                    .font(.system(size: BookclubIcon.xl, weight: BookclubSelection.iconWeight))
                    .foregroundStyle(accent.ink)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .background(accent.fill, in: Circle())
                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    Text(title).bookclubText(.labelBold).foregroundStyle(BookclubColor.onSurface)
                    Text(detail).bookclubText(.labelSm).foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .fixedSize(horizontal: false, vertical: true)
                Image(systemName: "arrow.up.right")
                    .font(.system(size: BookclubIcon.sm, weight: BookclubSelection.iconWeight))
                    .foregroundStyle(accent.ink)
                    .frame(width: BookclubSpace.s4, height: BookclubSpace.s4)
                    .background(accent.fill, in: Circle())
            }
            .multilineTextAlignment(.leading)
            .padding(.horizontal, BookclubSpace.stackSm)
            .padding(.vertical, BookclubSpace.stackSm)
            .frame(maxWidth: .infinity, minHeight: BookclubSelection.rowHeight)
            .background(BookclubColor.surfaceContainerLow)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
            .contentShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        }
        .buttonStyle(BookclubPressStyle())
        .disabled(!enabled || isSubmitting)
    }
}
