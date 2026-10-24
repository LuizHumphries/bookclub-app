import SwiftUI
import UIKit

struct CreateAccountView: View {
    @Bindable var model: AccountViewModel
    let onNavigate: (AccountRoute) -> Void
    var legalAccess = LegalAccessConfiguration()

    @Environment(AppSettings.self) private var settings
    @Environment(\.openURL) private var openURL

    @FocusState private var focusedField: AccountField?
    @State private var termsLinkFeedback: String?

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    private func message(for field: AccountField) -> String? {
        model.invalidField == field ? model.validationMessage : nil
    }

    private func submit() {
        focusedField = nil
        Task {
            if await model.createAccount(language: settings.language) {
                onNavigate(.verifyEmail)
            } else if model.underAgeRejected {
                onNavigate(.underAge)
            }
        }
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            decoration: .authPattern,
            topPadding: BookclubSpace.s2
        ) {
            if !model.birthStepCompleted {
                birthStep
            } else {
            BookclubAuthHeader(
                title: copy.createTitle,
                subtitle: copy.createSubtitle
            )

            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                BookclubField(
                    label: copy.nameLabel,
                    placeholder: copy.namePlaceholder,
                    text: $model.name,
                    inputAccessibilityIdentifier: "auth.create-account.name",
                    isFocused: focusedField == .name,
                    errorMessage: message(for: .name),
                    textContentType: .name,
                    submitLabel: .next,
                    inputAutocapitalization: .words,
                    onSubmit: { focusedField = .email }
                )
                .focused($focusedField, equals: .name)
                .onChange(of: model.name) { model.fieldDidChange(.name) }

                BookclubField(
                    label: copy.emailLabel,
                    placeholder: copy.emailPlaceholder,
                    text: $model.email,
                    inputAccessibilityIdentifier: "auth.create-account.email",
                    isFocused: focusedField == .email,
                    errorMessage: message(for: .email),
                    keyboardType: .emailAddress,
                    textContentType: .username,
                    submitLabel: .next,
                    onSubmit: { focusedField = .password }
                )
                .focused($focusedField, equals: .email)
                .onChange(of: model.email) { model.fieldDidChange(.email) }

                BookclubField(
                    label: copy.passwordLabel,
                    placeholder: copy.passwordMinimumPlaceholder,
                    text: $model.password,
                    inputAccessibilityIdentifier: "auth.create-account.password",
                    isFocused: focusedField == .password,
                    errorMessage: message(for: .password),
                    isSecure: true,
                    isRevealed: $model.isPasswordRevealed,
                    showsVisibilityToggle: true,
                    textContentType: .newPassword,
                    submitLabel: .next,
                    revealLabel: copy.showPassword,
                    hideLabel: copy.hidePassword,
                    onSubmit: { focusedField = .confirmPassword }
                )
                .focused($focusedField, equals: .password)
                .onChange(of: model.password) { model.fieldDidChange(.password) }

                BookclubField(
                    label: copy.confirmPasswordLabel,
                    placeholder: copy.confirmPasswordPlaceholder,
                    text: $model.confirmPassword,
                    inputAccessibilityIdentifier: "auth.create-account.confirm-password",
                    isFocused: focusedField == .confirmPassword,
                    errorMessage: message(for: .confirmPassword),
                    isSecure: true,
                    isRevealed: $model.isPasswordRevealed,
                    showsVisibilityToggle: true,
                    textContentType: .newPassword,
                    submitLabel: .go,
                    revealLabel: copy.showPassword,
                    hideLabel: copy.hidePassword,
                    onSubmit: submit
                )
                .focused($focusedField, equals: .confirmPassword)
                .onChange(of: model.confirmPassword) { model.fieldDidChange(.confirmPassword) }
            }

            Text(copy.createTerms)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
            termsAcceptance

            LegalAccessLinks(
                legalAccess: legalAccess,
                copy: copy,
                showsTerms: false
            )

            if model.invalidField == nil, let validationMessage = model.validationMessage {
                BookclubNotice(text: validationMessage, isError: true)
            }

            Button(action: submit) {
                Text(copy.createAccountAction)
            }
            .buttonStyle(
                BookclubButtonStyle(variant: .solid, size: .lg, isLoading: model.isSubmitting)
            )
            .accessibilityIdentifier("auth.create-account.submit")
            .disabled(!model.canCreateAccount(language: settings.language))

            AccountFooterLink(
                prompt: copy.alreadyHaveAccount,
                action: copy.signInInstead
            ) {
                onNavigate(.signIn)
            }
            }
        }
        .accessibilityIdentifier("auth.create-account")
        .navigationBarTitleDisplayMode(.inline)
        .task(id: settings.language) {
            await model.loadCurrentTermsPolicy(language: settings.language)
        }
        // The native back button pops without any closure; re-mask the inherited password.
        .onDisappear { model.screenDidDisappear() }
    }

    @ViewBuilder
    private var birthStep: some View {
        BookclubAuthHeader(title: copy.ageStepTitle, subtitle: copy.ageStepSubtitle)

        BirthDatePicker(
            copy: copy,
            language: settings.language,
            month: $model.birthMonth,
            year: $model.birthYear,
            idPrefix: "auth.create-account"
        )

        Text(copy.ageStepPrivacyNote)
            .bookclubText(.labelSm)
            .foregroundStyle(BookclubColor.onSurfaceVariant)

        Button(action: model.completeBirthStep) {
            Text(copy.ageContinueAction)
        }
        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
        .accessibilityIdentifier("auth.create-account.birth-continue")
        .disabled(!model.hasBirthSelection)

        AccountFooterLink(prompt: copy.alreadyHaveAccount, action: copy.signInInstead) {
            onNavigate(.signIn)
        }
    }

    @ViewBuilder
    private var termsAcceptance: some View {
        if model.isLoadingCurrentTermsPolicy {
            Text(copy.termsLoading)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .accessibilityIdentifier("auth.create-account.terms-loading")
        } else if model.termsPolicyRequestFailed || model.currentTermsPolicy == nil {
            VStack(alignment: .leading, spacing: BookclubSpace.tightGap) {
                Text(copy.termsUnavailable)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                Button(copy.retryAction) {
                    Task { await model.loadCurrentTermsPolicy(language: settings.language, force: true) }
                }
                .buttonStyle(.plain)
                .bookclubText(.labelSm)
                .fontWeight(.bold)
                .foregroundStyle(BookclubColor.primary)
                .accessibilityIdentifier("auth.create-account.terms-retry")
            }
        } else if let policy = model.currentTermsPolicy {
            VStack(alignment: .leading, spacing: BookclubSpace.tightGap) {
                Toggle(
                    copy.termsAcceptanceStatement(
                        effectiveDate: model.formattedTermsEffectiveDate(language: settings.language)
                            ?? policy.effectiveDate
                    ),
                    isOn: $model.acceptsCurrentTerms
                )
                .tint(BookclubColor.primary)
                .accessibilityIdentifier("auth.create-account.terms-acceptance")

                Button(copy.readCurrentTerms) {
                    openURL(policy.url) { accepted in
                        let feedback = accepted ? nil : copy.legalLinkOpenFailed
                        termsLinkFeedback = feedback
                        if let feedback {
                            UIAccessibility.post(notification: .announcement, argument: feedback)
                        }
                    }
                }
                    .buttonStyle(.plain)
                    .bookclubText(.labelSm)
                    .fontWeight(.bold)
                    .foregroundStyle(BookclubColor.primary)
                    .frame(minHeight: BookclubSpace.tapTarget, alignment: .leading)
                    .accessibilityAddTraits(.isLink)
                    .accessibilityIdentifier("auth.create-account.terms-link")

                if let termsLinkFeedback {
                    Text(termsLinkFeedback)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                        .accessibilityLabel(termsLinkFeedback)
                        .accessibilityIdentifier("auth.create-account.terms-link-feedback")
                }
            }
        }
    }
}
