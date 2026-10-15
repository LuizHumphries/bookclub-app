import Foundation

/// The shell may only put the release note alert on screen when all higher-priority
/// native surfaces have yielded presentation ownership. Keeping this as a pure value
/// makes the gate easy to exercise without constructing a SwiftUI hierarchy.
struct ChangelogPresentationGate: Equatable, Sendable {
    let sceneIsActive: Bool
    let hasPendingPresentation: Bool
    let badgeAwardIsPresented: Bool
    let badgeAwardPresentationIsReady: Bool
    let mutationReconciliationIsRequired: Bool
    let invitationIsPresented: Bool

    var canPresent: Bool {
        sceneIsActive &&
            hasPendingPresentation &&
            !badgeAwardIsPresented &&
            !badgeAwardPresentationIsReady &&
            !mutationReconciliationIsRequired &&
            !invitationIsPresented
    }
}
