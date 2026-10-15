import SwiftUI

/// Decorative Home artwork for a reader with no earned badge. It never receives a
/// BadgeDefinition, so the preview cannot imply an award or invent a server state.
struct BadgeDecorativePreview: View {
    let size: CGFloat

    private static let assetIDs = [
        "alpha_tester",
        "first_book_added", "first_club_created", "first_club_joined", "first_book_completed",
        "first_club_book_completed", "first_reaction", "first_annotation", "library_books_2", "library_books_5", "reading_books_2",
        "duration_under_1_day"
    ]

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scenePhase
    @State private var assetIndex = 0
    @State private var turn = 0.0

    var body: some View {
        ZStack {
            Image(Self.assetIDs[assetIndex])
                .resizable()
                .scaledToFit()
            Circle()
                .fill(
                    LinearGradient(
                        colors: [
                            BookclubColor.onGradient.opacity(BookclubMotion.badgeLightOpacity),
                            .clear,
                            BookclubColor.primary.opacity(BookclubMotion.badgeSecondaryLightOpacity)
                        ],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                )
                .blendMode(.screen)
                .allowsHitTesting(false)
        }
        .frame(width: size, height: size)
            .rotation3DEffect(.degrees(turn), axis: (x: 0, y: 1, z: 0), perspective: 0.24)
            .task(id: "\(scenePhase)-\(reduceMotion)") {
                await cycleArtwork()
            }
            .onDisappear {
                var transaction = Transaction()
                transaction.disablesAnimations = true
                withTransaction(transaction) { turn = 0 }
            }
    }

    private func cycleArtwork() async {
        resetTurnWithoutAnimation()
        defer { resetTurnWithoutAnimation() }
        guard !reduceMotion, scenePhase == .active else { return }
        while !Task.isCancelled {
            do {
                try await Task.sleep(for: .seconds(BookclubMotion.badgePreviewPauseDuration))
                guard !Task.isCancelled else { return }
                withAnimation(.easeIn(duration: BookclubMotion.badgeTurnDuration / 2)) {
                    turn = 90
                }
                try await Task.sleep(for: .seconds(BookclubMotion.badgeTurnDuration / 2))
                guard !Task.isCancelled else { return }
                var next = assetIndex
                while next == assetIndex, Self.assetIDs.count > 1 {
                    next = Int.random(in: 0..<Self.assetIDs.count)
                }
                assetIndex = next
                withAnimation(.easeOut(duration: BookclubMotion.badgeTurnDuration / 2)) {
                    turn = 360
                }
                try await Task.sleep(for: .seconds(BookclubMotion.badgeTurnDuration / 2))
                var transaction = Transaction()
                transaction.disablesAnimations = true
                withTransaction(transaction) { turn = 0 }
            } catch {
                return
            }
        }
    }

    private func resetTurnWithoutAnimation() {
        var transaction = Transaction()
        transaction.disablesAnimations = true
        withTransaction(transaction) { turn = 0 }
    }
}

// MARK: - Reading
