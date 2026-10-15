import SwiftUI

/// Vector medallion for streak badges, which ship without raster art. A flame grows with
/// the milestone so locked and earned badges stay recognisable; the badge view applies
/// the same saturation and opacity as for the raster coins.
struct StreakBadgeArt: View {
    let id: String

    static let milestones = [3, 5, 7, 14, 21, 30, 50, 100, 200, 365]

    static func days(for id: String) -> Int? {
        guard id.hasPrefix("streak_days_") else { return nil }
        return Int(id.dropFirst("streak_days_".count))
    }

    static func handles(_ id: String) -> Bool { days(for: id) != nil }

    /// The tier colour a milestone belongs to, matching the API's tier thresholds.
    private var tier: FlameTier {
        switch Self.days(for: id) ?? 0 {
        case ..<3: .ember
        case 3...6: .flame
        case 7...29: .blaze
        case 30...99: .inferno
        default: .legend
        }
    }

    var body: some View {
        GeometryReader { proxy in
            let side = min(proxy.size.width, proxy.size.height)
            ZStack {
                Circle().fill(BookclubColor.primaryFixed)
                Circle().strokeBorder(tier.color, lineWidth: max(side * BookclubFlameTierStyle.medallionBorderWidthRatio, BookclubFlameTierStyle.medallionMinBorderWidth))
                VStack(spacing: side * BookclubFlameTierStyle.medallionSpacingRatio) {
                    Image(systemName: "flame.fill")
                        .font(.system(size: side * BookclubFlameTierStyle.medallionFlameSizeRatio, weight: .semibold))
                        .foregroundStyle(tier.color)
                    Text(verbatim: String(Self.days(for: id) ?? 0))
                        .font(.system(size: side * BookclubFlameTierStyle.medallionNumberSizeRatio, weight: .bold, design: .rounded))
                        .foregroundStyle(BookclubColor.onSurface)
                        .minimumScaleFactor(BookclubFlameTierStyle.medallionNumberMinScale)
                        .lineLimit(1)
                }
            }
            .frame(width: side, height: side)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .accessibilityHidden(true)
    }
}
