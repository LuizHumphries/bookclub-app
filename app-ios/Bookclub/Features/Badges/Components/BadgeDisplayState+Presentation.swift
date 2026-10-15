import SwiftUI

extension BadgeDisplayState {
    var icon: String {
        switch self {
        case .earned: "checkmark.circle.fill"
        case .inProgress: "chart.bar.fill"
        case .locked: "lock.fill"
        }
    }

    var color: Color {
        switch self {
        case .earned: BookclubColor.tertiary
        case .inProgress: BookclubColor.primary
        case .locked: BookclubColor.onSurfaceVariant
        }
    }
}
