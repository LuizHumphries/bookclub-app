import SwiftUI

extension FlameTier {
    /// Border and flame colour for the tier, from `components.streakCalendar.tier`.
    var color: Color {
        switch self {
        case .none: BookclubColor.outlineVariant
        case .ember: BookclubFlameTierStyle.emberColor
        case .flame: BookclubFlameTierStyle.flameColor
        case .blaze: BookclubFlameTierStyle.blazeColor
        case .inferno: BookclubFlameTierStyle.infernoColor
        case .legend: BookclubFlameTierStyle.legendColor
        }
    }
}
