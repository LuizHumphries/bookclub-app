import SwiftUI

/// A neutral progress ring. It only ever fills in the primary colour: how far along a
/// goal is never signalled by colour, so there is no "behind" or "done" tint.
struct ReadingGoalRing<Center: View>: View {
    let fraction: Double
    var isCompact = false
    @ViewBuilder let center: () -> Center

    private var diameter: CGFloat {
        isCompact ? BookclubReadingGoalRingMetric.diameterCompact : BookclubReadingGoalRingMetric.diameter
    }

    private var stroke: CGFloat {
        isCompact ? BookclubReadingGoalRingMetric.strokeCompact : BookclubReadingGoalRingMetric.stroke
    }

    var body: some View {
        ZStack {
            Circle()
                .stroke(BookclubColor.surfaceContainerHigh, lineWidth: stroke)
            Circle()
                .trim(from: 0, to: min(1, max(0, fraction)))
                .stroke(BookclubColor.primary, style: StrokeStyle(lineWidth: stroke, lineCap: .round))
                .rotationEffect(.degrees(-90))
            center()
        }
        .frame(width: diameter, height: diameter)
        .accessibilityElement(children: .ignore)
    }
}
