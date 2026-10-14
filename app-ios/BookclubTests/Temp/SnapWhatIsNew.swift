import SwiftUI
import XCTest
@testable import Bookclub

private struct WINHost: View {
    @State var step: Int
    let acknowledging: Bool
    let error: String?
    @Environment(AppSettings.self) private var settings
    var body: some View {
        WhatIsNewModalView(
            copy: BookclubCopy(language: settings.language), language: settings.language,
            step: $step, isAcknowledging: acknowledging, errorMessage: error, onAcknowledge: {})
    }
}

@MainActor
final class SnapWhatIsNewTemp: XCTestCase {
    func testSnapshots() {
        for s in 0...5 {
            Snap.capture("win-step\(s)", size: CGSize(width: 390, height: 844), navigation: false, settle: 1.5) { _, _ in
                WINHost(step: s, acknowledging: false, error: nil)
            }
        }
        Snap.capture("win-ack-first", size: CGSize(width: 390, height: 844), navigation: false, settle: 1.5) { _, _ in
            WINHost(step: 0, acknowledging: true, error: nil)
        }
        Snap.capture("win-err-last", size: CGSize(width: 390, height: 844), navigation: false, settle: 1.5) { _, _ in
            WINHost(step: 5, acknowledging: false, error: "Could not save. Try again.")
        }
        Snap.capture("win-small", size: CGSize(width: 320, height: 568), navigation: false, settle: 1.5) { _, _ in
            WINHost(step: 3, acknowledging: false, error: nil)
        }
    }
}
