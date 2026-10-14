import SwiftUI

/// The calendar's frame: a constant-width gradient stroke for the tier.
/// Width and layout never change between tiers.
struct StreakFrame: ViewModifier {
    let tier: FlameTier
    let cornerRadius: CGFloat

    func body(content: Content) -> some View {
        let style = BookclubStreakFrameStyle.style(for: tier)
        content
            .overlay {
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .strokeBorder(
                        LinearGradient(
                            colors: [style.gradientStart, style.gradientEnd],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        ),
                        lineWidth: BookclubStreakFrameStyle.borderWidth
                    )
                    .allowsHitTesting(false)
                    .accessibilityHidden(true)
            }
            .accessibilityIdentifier("home.streak.frame.\(tier.rawValue)")
    }
}
