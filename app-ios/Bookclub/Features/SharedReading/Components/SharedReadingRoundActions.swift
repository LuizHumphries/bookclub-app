import Foundation
import SwiftUI

/// Manager controls for the current round: schedule edits for a scheduled round,
/// extend and finalize for an active one.
struct SharedReadingRoundActions: View {
    let state: SharedReadingRoundState
    let canStart: Bool
    let isSubmitting: Bool
    let copy: BookclubCopy
    let onEditSchedule: () -> Void
    let onStart: () -> Void
    let onCancel: () -> Void
    let onExtend: (Int) -> Void
    let onFinalize: () -> Void

    @ViewBuilder
    var body: some View {
        if state == .scheduled {
            ViewThatFits(in: .horizontal) {
                HStack(spacing: BookclubSpace.stackSm) {
                    scheduledActions
                }
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    scheduledActions
                }
            }
        } else if state == .active {
            HStack(spacing: BookclubSpace.stackSm) {
                Menu {
                    ForEach([7, 14, 30], id: \.self) { days in
                        Button(copy.sharedReadingExtendDays(days)) {
                            onExtend(days)
                        }
                    }
                } label: {
                    Label(copy.sharedReadingExtend, systemImage: "calendar.badge.plus")
                }
                .buttonStyle(.bordered)
                .disabled(isSubmitting)

                Button(copy.sharedReadingFinalize, action: onFinalize)
                .buttonStyle(.bordered)
                .disabled(isSubmitting)
            }
        }
    }

    @ViewBuilder
    private var scheduledActions: some View {
        Button(copy.sharedReadingEditSchedule, action: onEditSchedule)
        .buttonStyle(.bordered)
        .disabled(isSubmitting)

        if canStart {
            Button(copy.sharedReadingStartNow, action: onStart)
            .buttonStyle(.bordered)
            .disabled(isSubmitting)
        }

        Button(copy.sharedReadingCancelRound, role: .destructive, action: onCancel)
        .buttonStyle(.bordered)
        .disabled(isSubmitting)
    }
}
