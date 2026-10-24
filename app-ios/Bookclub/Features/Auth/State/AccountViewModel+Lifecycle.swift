import Foundation

extension AccountViewModel {
    /// Leaves an auth screen: feedback is screen-scoped, and a password carried over to
    /// the next form must come back masked. Typed values stay.
    func leaveScreen() {
        retainsNoticeAcrossDisappear = false
        abandonScreenRequests()
        termsPolicyRequestGeneration &+= 1
        isLoadingCurrentTermsPolicy = false
        acceptedTermsVersion = nil
        resetFeedback()
        isPasswordRevealed = false
    }

    /// Auth-link screens (for example a completed password reset) hand off to
    /// sign-in without a navigation call; the reveal state and notices must not
    /// follow the reader onto the next screen.
    func finishAuthLinkHandoff() {
        leaveScreen()
    }

    /// Screen `onDisappear` hook. Unlike an explicit navigation it must not erase a
    /// notice an auth link staged for the next screen.
    func screenDidDisappear() {
        guard !retainsNoticeAcrossDisappear else { return }
        leaveScreen()
    }

    /// Keeps `message` on the sign-in screen even though the screens it replaces disappear.
    func stageRetainedNotice(_ message: String) {
        infoMessage = message
        retainsNoticeAcrossDisappear = true
    }

    func abandonScreenRequests() {
        screenGeneration = UUID()
        isResendingEmail = false
        if isRequestingPasswordReset {
            isRequestingPasswordReset = false
            isSubmitting = false
        }
    }

    func resetFeedback() {
        validationMessage = nil
        invalidField = nil
        infoMessage = nil
    }

    /// Clears the error as soon as the reader edits the field it belongs to — the
    /// message has served its purpose the moment they act on it.
    func fieldDidChange(_ field: AccountField) {
        guard invalidField == field else { return }
        validationMessage = nil
        invalidField = nil
    }

    func reset() {
        retainsNoticeAcrossDisappear = false
        abandonScreenRequests()
        passwordResetGeneration = UUID()
        activePasswordResetToken = nil
        emailVerificationGeneration = UUID()
        activeEmailVerificationToken = nil
        resendCooldownTask?.cancel()
        resendCooldownTask = nil
        resendCooldownSeconds = 0
        clearFormState()
    }

    func clearFormState() {
        clearBirthState()
        name = ""
        email = ""
        password = ""
        confirmPassword = ""
        isPasswordRevealed = false
        isSubmitting = false
        isResettingPassword = false
        resetPasswordSucceeded = false
        resetPasswordResultState = .idle
        resetConfirmationState()
        resetFeedback()
    }
}

extension AccountViewModel {
    var hasBirthSelection: Bool { birthMonth != nil && birthYear != nil }

    func completeBirthStep() {
        guard hasBirthSelection else { return }
        birthStepCompleted = true
    }

    func clearBirthState() {
        birthMonth = nil
        birthYear = nil
        birthStepCompleted = false
        underAgeRejected = false
    }
}
