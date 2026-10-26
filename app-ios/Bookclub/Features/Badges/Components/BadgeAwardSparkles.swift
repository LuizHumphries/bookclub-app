import SwiftUI

struct BadgeAwardSparkles: View {
    let isVisible: Bool

    var body: some View {
        ForEach(0..<BookclubSelection.sparkCount, id: \.self) { index in
            let angle = Double(index) * .pi * 2 / Double(BookclubSelection.sparkCount)
            Image(systemName: index.isMultiple(of: 2) ? "sparkle" : "diamond.fill")
                .font(.system(size: BookclubSelection.sparkSize, weight: .semibold))
                .foregroundStyle([BookclubColor.primary, BookclubColor.secondary, BookclubColor.tertiary][index % 3])
                .rotationEffect(.degrees(isVisible ? Double(index) * BookclubSelection.sparkRotation : 0))
                .offset(
                    x: isVisible ? cos(angle) * BookclubSelection.sparkRadius : 0,
                    y: isVisible ? sin(angle) * BookclubSelection.sparkRadius : 0
                )
                .opacity(isVisible ? 1 : 0)
                .scaleEffect(isVisible ? 1 : BookclubSelection.sparkInitialScale)
                .accessibilityHidden(true)
                .allowsHitTesting(false)
        }
    }
}
