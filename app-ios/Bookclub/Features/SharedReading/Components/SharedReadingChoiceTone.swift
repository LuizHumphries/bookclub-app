import SwiftUI
import UIKit

enum SharedReadingChoiceTone {
    case existing
    case new

    var fill: Color {
        switch self {
        case .existing: BookclubColor.primaryFixed
        case .new: BookclubColor.surfaceContainerLow
        }
    }

    var title: Color {
        switch self {
        case .existing: BookclubColor.onPrimaryFixedVariant
        case .new: BookclubColor.primary
        }
    }

    var detail: Color {
        switch self {
        case .existing: BookclubColor.onPrimaryFixedVariant
        case .new: BookclubColor.onSurfaceVariant
        }
    }

    var hasOutline: Bool {
        switch self {
        case .existing: false
        case .new: true
        }
    }
}
