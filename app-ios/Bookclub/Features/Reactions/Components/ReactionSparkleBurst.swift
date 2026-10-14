import Foundation
import SwiftUI

struct ReactionSparkleBurst: View {
    let trigger: Int

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scenePhase
    @State private var isVisible = false

    var body: some View {
        Group {
            if !reduceMotion {
                BadgeAwardSparkles(isVisible: isVisible)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .task(id: "\(trigger)-\(reduceMotion)-\(scenePhase)") {
            guard trigger > 0, !reduceMotion, scenePhase == .active else {
                settle()
                return
            }

            settle()
            try? await Task.sleep(
                for: .milliseconds(Int64(BookclubMotion.badgeAwardSparklesDelay * 1_000))
            )
            guard !Task.isCancelled, scenePhase == .active else {
                settle()
                return
            }
            withAnimation(BookclubMotion.badgeAwardSparkles) {
                isVisible = true
            }
            try? await Task.sleep(for: .seconds(BookclubMotion.durationBurst))
            guard !Task.isCancelled, scenePhase == .active else {
                settle()
                return
            }
            settle()
        }
        .onChange(of: reduceMotion) { _, reduced in
            if reduced { settle() }
        }
        .onChange(of: scenePhase) { _, phase in
            if phase != .active { settle() }
        }
    }

    private func settle() {
        var transaction = Transaction()
        transaction.disablesAnimations = true
        withTransaction(transaction) {
            isVisible = false
        }
    }
}
