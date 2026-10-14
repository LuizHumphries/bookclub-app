import SwiftUI

/// Reusable, cancellable entrance for the 200pt badge coin. It owns the outer
/// rise/scale/turn so the medallion can keep its own touch-spin state without
/// replaying a second entrance turn.
struct BadgeEntrance<Content: View>: View {
    let itemID: String
    let animatesEntrance: Bool
    let onSparklesChanged: (Bool) -> Void
    let content: () -> Content

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scenePhase
    @State private var entranceProgress = 1.0
    @State private var badgeScale = 1.0

    init(
        itemID: String,
        animatesEntrance: Bool = true,
        onSparklesChanged: @escaping (Bool) -> Void = { _ in },
        @ViewBuilder content: @escaping () -> Content
    ) {
        self.itemID = itemID
        self.animatesEntrance = animatesEntrance
        self.onSparklesChanged = onSparklesChanged
        self.content = content
    }

    var body: some View {
        content()
            .offset(
                y: reduceMotion
                    ? 0
                    : BookclubMotion.badgeAwardRiseDistance * (1 - entranceProgress)
            )
            .scaleEffect(reduceMotion ? 1 : badgeScale)
            .rotation3DEffect(
                .degrees(reduceMotion ? 0 : 360 * entranceProgress),
                axis: (x: 0, y: 1, z: 0),
                perspective: BookclubMotion.badgePerspective
            )
            .task(id: "\(itemID)-\(animatesEntrance)-\(reduceMotion)-\(scenePhase)") {
                guard animatesEntrance else {
                    settle()
                    return
                }
                guard scenePhase == .active else {
                    settle()
                    return
                }

                entranceProgress = reduceMotion ? 1 : 0
                badgeScale = reduceMotion ? 1 : BookclubMotion.badgeAwardInitialScale
                onSparklesChanged(false)
                guard !reduceMotion else { return }

                withAnimation(BookclubMotion.badgeAwardEntrance) {
                    entranceProgress = 1
                    badgeScale = 1 + BookclubMotion.badgeAwardZoomOvershoot
                }

                try? await Task.sleep(
                    for: .milliseconds(Int64(BookclubMotion.badgeAwardSparklesDelay * 1_000))
                )
                guard !Task.isCancelled, scenePhase == .active else {
                    settle()
                    return
                }
                withAnimation(BookclubMotion.badgeAwardSparkles) {
                    onSparklesChanged(true)
                }

                let remainingEntrance = max(
                    0,
                    BookclubMotion.durationBurst - BookclubMotion.badgeAwardSparklesDelay
                )
                try? await Task.sleep(for: .seconds(remainingEntrance))
                guard !Task.isCancelled, scenePhase == .active else {
                    settle()
                    return
                }
                withAnimation(BookclubMotion.standard) {
                    badgeScale = 1
                }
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
            entranceProgress = 1
            badgeScale = 1
        }
        onSparklesChanged(false)
    }
}
