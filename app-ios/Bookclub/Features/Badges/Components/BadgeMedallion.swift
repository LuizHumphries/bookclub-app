import SwiftUI

struct BookclubAchievementMedallion: View {
    let item: BadgeDefinition
    let copy: BookclubCopy
    let size: CGFloat
    var familyProgress: BadgeFamilyProgress? = nil
    var animatesOnAppear = false
    var continuouslyRotates = false
    var isInteractive = false

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scenePhase
    @State private var turn = 0.0
    @State private var dragTurn = 0.0
    @State private var spinTrigger = 0

    private var displayState: BadgeDisplayState {
        item.displayState(familyProgress: familyProgress)
    }

    private var artSaturation: Double {
        switch displayState {
        case .earned: 1
        case .inProgress: BookclubMotion.badgeInProgressSaturation
        case .locked: 0
        }
    }

    private var artOpacity: Double {
        switch displayState {
        case .earned: 1
        case .inProgress: BookclubMotion.badgeInProgressOpacity
        case .locked: BookclubMotion.badgeLockedOpacity
        }
    }

    var body: some View {
        Group {
            if isInteractive {
                coinArt
                    .gesture(dragGesture)
                    .onTapGesture {
                        spinOnce()
                    }
            } else {
                coinArt
            }
        }
        .onChange(of: item.id) { _, _ in
            guard animatesOnAppear else { return }
            replayTurn()
        }
        .onAppear {
            if continuouslyRotates {
                startContinuousTurn()
            } else if animatesOnAppear {
                replayTurn()
            }
        }
        .onDisappear {
            stopAnimations()
        }
        .onChange(of: scenePhase) { _, phase in
            guard continuouslyRotates else { return }
            if phase == .active {
                startContinuousTurn()
            } else {
                stopAnimations()
            }
        }
        .onChange(of: reduceMotion) { _, reduced in
            if reduced {
                stopAnimations()
            } else if continuouslyRotates {
                startContinuousTurn()
            }
        }
        .sensoryFeedback(.selection, trigger: spinTrigger)
        .accessibilityHidden(!isInteractive)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.badgeAccessibilityLabel(
            id: item.id,
            fallbackTitle: item.title,
            description: item.description,
            earned: displayState == .earned,
            threshold: item.threshold,
            earnedAt: item.earnedAt,
            displayState: displayState
        ))
        .accessibilityAddTraits(isInteractive ? .isButton : [])
        .accessibilityAction {
            guard isInteractive else { return }
            spinOnce()
        }
        .accessibilityAction(named: Text(copy.badgeSpin)) {
            guard isInteractive else { return }
            spinOnce()
        }
    }

    private var coinArt: some View {
        ZStack {
            if BadgeAssetCatalog.ids.contains(item.id) {
                Image(item.id)
                    .resizable()
                    .scaledToFit()
                    .saturation(artSaturation)
                    .opacity(artOpacity)
            } else if StreakBadgeArt.handles(item.id) {
                StreakBadgeArt(id: item.id)
                    .saturation(artSaturation)
                    .opacity(artOpacity)
            } else {
                Circle()
                    .fill(BookclubColor.primaryFixed)
                    .opacity(artOpacity)
            }

            if displayState == .earned {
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
                    .opacity(artOpacity)
                    .allowsHitTesting(false)
            }
        }
        .frame(width: size, height: size)
        .rotation3DEffect(.degrees(turn + dragTurn), axis: (x: 0, y: 1, z: 0), perspective: BookclubMotion.badgePerspective)
    }

    private var dragGesture: some Gesture {
        DragGesture(minimumDistance: BookclubSpace.micro)
            .onChanged { value in
                guard isInteractive, !reduceMotion else { return }
                dragTurn = value.translation.width / BookclubMotion.badgeDragSensitivity
            }
            .onEnded { value in
                guard isInteractive, !reduceMotion else { return }
                let predictedDelta = value.predictedEndTranslation.width / BookclubMotion.badgeDragSensitivity
                let currentTurn = turn + dragTurn
                let projectedTurn = currentTurn + predictedDelta
                let direction = predictedDelta == 0 ? (dragTurn >= 0 ? 1.0 : -1.0) : (predictedDelta > 0 ? 1.0 : -1.0)
                let turns = direction > 0
                    ? ceil(projectedTurn / 360)
                    : floor(projectedTurn / 360)
                let targetTurn = turns * 360
                let settledTarget = targetTurn == currentTurn ? currentTurn + direction * 360 : targetTurn
                withAnimation(BookclubMotion.badgeTurn) {
                    turn = settledTarget
                    dragTurn = 0
                }
                if abs(settledTarget - currentTurn) > BookclubMotion.badgeHapticThreshold {
                    spinTrigger += 1
                }
            }
    }

    private func spinOnce() {
        guard isInteractive else { return }
        spinTrigger += 1
        withAnimation(reduceMotion ? nil : BookclubMotion.badgeTurn) { turn += 360 }
    }

    private func replayTurn() {
        turn = 0
        guard !reduceMotion else { return }
        withAnimation(BookclubMotion.badgeTurn) { turn = 360 }
    }

    private func startContinuousTurn() {
        stopAnimations()
        guard !reduceMotion, scenePhase == .active else { return }
        withAnimation(BookclubMotion.badgeContinuousTurn.repeatForever(autoreverses: false)) { turn = 360 }
    }

    private func stopAnimations() {
        var transaction = Transaction()
        transaction.disablesAnimations = true
        withTransaction(transaction) {
            turn = 0
            dragTurn = 0
        }
    }
}
