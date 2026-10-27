package com.bookclub.app.feature.whatsnew.state

/** Same priority policy as the iOS shell's pure presentation gate. */
data class ChangelogPresentationGate(
    val sceneIsActive: Boolean,
    val hasPendingPresentation: Boolean,
    val badgeAwardIsPresented: Boolean,
    val badgeAwardPresentationIsReady: Boolean,
    val mutationReconciliationIsRequired: Boolean,
    val invitationIsPresented: Boolean,
) {
    val canPresent: Boolean get() = sceneIsActive && hasPendingPresentation && !badgeAwardIsPresented &&
        !badgeAwardPresentationIsReady && !mutationReconciliationIsRequired && !invitationIsPresented
}
