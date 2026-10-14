import SwiftUI
import UIKit

enum SharedReadingSetupEntryMode: String, Identifiable, Sendable {
    case manual
    case random

    var id: String { rawValue }
}
