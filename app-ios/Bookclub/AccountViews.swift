import SwiftUI

struct AccountLandingView: View {
    @Bindable var model: AccountViewModel
    let onNavigate: (AccountRoute) -> Void

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        ZStack {
            Color.bookclubParchment
                .ignoresSafeArea()

            ScrollView {
                VStack(alignment: .leading, spacing: 0) {
                    HStack {
                        Text("BOOKCLUB")
                            .font(.bookclubLabel)
                            .tracking(2.4)
                            .foregroundStyle(Color.bookclubInk)

                        Spacer()

                        Text(copy.landingContext)
                            .font(.bookclubLabel)
                            .tracking(1.1)
                            .foregroundStyle(Color.bookclubInkSoft)
                            .multilineTextAlignment(.trailing)
                    }

                    Rectangle()
                        .fill(Color.bookclubInk.opacity(0.18))
                        .frame(height: 1)
                        .padding(.top, 16)

                    VStack(alignment: .center, spacing: 24) {
                        ArchiveMark()
                            .padding(.top, 72)

                        VStack(spacing: 14) {
                            Text(copy.landingTitle)
                                .font(.bookclubDisplay)
                                .foregroundStyle(Color.bookclubInk)
                                .multilineTextAlignment(.center)

                            Text(copy.landingSubtitle)
                                .font(.bookclubBody)
                                .foregroundStyle(Color.bookclubInkSoft)
                                .multilineTextAlignment(.center)
                                .fixedSize(horizontal: false, vertical: true)
                        }
                        .frame(maxWidth: 340)

                        VStack(spacing: 12) {
                            Button(copy.signInAction) {
                                onNavigate(.signIn)
                            }
                            .buttonStyle(ArchivalPrimaryButtonStyle())

                            Button(copy.createAccountAction) {
                                onNavigate(.createAccount)
                            }
                            .buttonStyle(ArchivalSecondaryButtonStyle())
                        }
                        .padding(.top, 16)
                        .frame(maxWidth: 340)
                    }
                    .frame(maxWidth: .infinity)

                    VStack(spacing: 8) {
                        Rectangle()
                            .fill(Color.bookclubBrass.opacity(0.5))
                            .frame(width: 42, height: 1)

                        Text(copy.landingFooterTitle)
                            .font(.bookclubLabel)
                            .tracking(1.7)
                            .foregroundStyle(Color.bookclubBrass)

                        Text(copy.landingFooterSubtitle)
                            .font(.bookclubBodySmall)
                            .foregroundStyle(Color.bookclubInkSoft)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.top, 68)
                    .padding(.bottom, 24)
                }
                .padding(.horizontal, 24)
            }
        }
        .overlay(alignment: .topTrailing) {
            Button {
                onNavigate(.settings)
            } label: {
                Image(systemName: "gearshape")
                    .font(.system(size: 16, weight: .regular))
                    .foregroundStyle(Color.bookclubInkSoft)
                    .frame(width: 40, height: 40)
                    .contentShape(Rectangle())
            }
            .accessibilityLabel(copy.settingsTitle)
            .padding(.top, 54)
            .padding(.trailing, 18)
        }
        .toolbar(.hidden, for: .navigationBar)
    }
}

struct SignInView: View {
    @Bindable var model: AccountViewModel
    let onNavigate: (AccountRoute) -> Void
    let onReturnToLanding: () -> Void

    @Environment(AppSettings.self) private var settings

    @FocusState private var focusedField: Field?

    private enum Field {
        case email
        case password
    }

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        AccountScrollView {
            AccountHeader(
                eyebrow: copy.signInSection,
                title: copy.signInTitle,
                subtitle: copy.signInSubtitle
            )

            VStack(spacing: 24) {
                LedgerField(
                    label: copy.emailLabel,
                    placeholder: copy.emailPlaceholder,
                    text: $model.email,
                    keyboardType: .emailAddress,
                    isFocused: focusedField == .email
                )
                .focused($focusedField, equals: .email)

                LedgerField(
                    label: copy.passwordLabel,
                    placeholder: copy.passwordPlaceholder,
                    text: $model.password,
                    isSecure: true,
                    isRevealed: $model.isPasswordRevealed,
                    showsVisibilityToggle: true,
                    isFocused: focusedField == .password
                )
                .focused($focusedField, equals: .password)
            }
            .padding(.top, 10)

            if let validationMessage = model.validationMessage {
                AccountNotice(text: validationMessage, isError: true)
            }

            if let infoMessage = model.infoMessage {
                AccountNotice(text: infoMessage, isError: false)
            }

            Button {
                focusedField = nil
                Task {
                    await model.signIn(language: settings.language)
                }
            } label: {
                if model.isSubmitting {
                    ProgressView()
                        .tint(Color.bookclubParchment)
                } else {
                    Text(copy.signInAction)
                }
            }
            .buttonStyle(ArchivalPrimaryButtonStyle())
            .disabled(model.isSubmitting)
            .padding(.top, 8)

            Button(copy.signInForgotPassword) {
                onNavigate(.forgotPassword)
            }
            .font(.bookclubBodySmall.weight(.semibold))
            .foregroundStyle(Color.bookclubInk)
            .frame(maxWidth: .infinity)
            .buttonStyle(.plain)

            AccountDivider(title: settings.language == .englishUS ? "OR" : "OU")

            VStack(spacing: 8) {
                Text(copy.newToBookclub)
                    .font(.bookclubLabel)
                    .tracking(1.4)
                    .foregroundStyle(Color.bookclubInkSoft)

                Button(copy.createAccountLink) {
                    onNavigate(.createAccount)
                }
                .font(.bookclubBody.weight(.semibold))
                .foregroundStyle(Color.bookclubInk)
                .buttonStyle(.plain)
            }
            .frame(maxWidth: .infinity)
        }
        .navigationTitle(copy.signInNavigationTitle)
        .toolbar {
            ToolbarItem(placement: .topBarLeading) {
                Button {
                    onReturnToLanding()
                } label: {
                    Image(systemName: "arrow.left")
                }
                .accessibilityLabel(copy.backToWelcome)
            }
        }
    }
}

struct CreateAccountView: View {
    @Bindable var model: AccountViewModel
    let onNavigate: (AccountRoute) -> Void

    @Environment(AppSettings.self) private var settings

    @FocusState private var focusedField: Field?

    private enum Field {
        case name
        case email
        case password
        case confirmPassword
    }

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        AccountScrollView {
            AccountHeader(
                eyebrow: copy.createSection,
                title: copy.createTitle,
                subtitle: copy.createSubtitle
            )

            VStack(spacing: 24) {
                LedgerField(
                    label: copy.nameLabel,
                    placeholder: copy.namePlaceholder,
                    text: $model.name,
                    isFocused: focusedField == .name
                )
                .focused($focusedField, equals: .name)

                LedgerField(
                    label: copy.emailLabel,
                    placeholder: copy.emailPlaceholder,
                    text: $model.email,
                    keyboardType: .emailAddress,
                    isFocused: focusedField == .email
                )
                .focused($focusedField, equals: .email)

                LedgerField(
                    label: copy.passwordLabel,
                    placeholder: copy.passwordMinimumPlaceholder,
                    text: $model.password,
                    isSecure: true,
                    isRevealed: $model.isPasswordRevealed,
                    showsVisibilityToggle: true,
                    isFocused: focusedField == .password
                )
                .focused($focusedField, equals: .password)

                LedgerField(
                    label: copy.confirmPasswordLabel,
                    placeholder: copy.confirmPasswordPlaceholder,
                    text: $model.confirmPassword,
                    isSecure: true,
                    isRevealed: $model.isPasswordRevealed,
                    isFocused: focusedField == .confirmPassword
                )
                .focused($focusedField, equals: .confirmPassword)
            }
            .padding(.top, 10)

            if let validationMessage = model.validationMessage {
                AccountNotice(text: validationMessage, isError: true)
            }

            Button {
                focusedField = nil
                Task {
                    if await model.createAccount(language: settings.language) {
                        onNavigate(.verifyEmail)
                    }
                }
            } label: {
                if model.isSubmitting {
                    ProgressView()
                        .tint(Color.bookclubParchment)
                } else {
                    Text(copy.createAccountAction)
                }
            }
            .buttonStyle(ArchivalPrimaryButtonStyle())
            .disabled(model.isSubmitting)
            .padding(.top, 8)

            Text(copy.createTerms)
                .font(.bookclubBodySmall)
                .foregroundStyle(Color.bookclubInkSoft)
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity)
                .padding(.top, 4)

            AccountDivider(title: copy.alreadyHaveAccount)

            Button(copy.signInInstead) {
                onNavigate(.signIn)
            }
            .font(.bookclubBody.weight(.semibold))
            .foregroundStyle(Color.bookclubInk)
            .frame(maxWidth: .infinity)
            .buttonStyle(.plain)
        }
        .navigationTitle(copy.createNavigationTitle)
    }
}

struct PasswordResetView: View {
    @Bindable var model: AccountViewModel

    @Environment(AppSettings.self) private var settings

    @FocusState private var isFocused: Bool

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        AccountScrollView {
            AccountHeader(
                eyebrow: copy.resetSection,
                title: copy.resetTitle,
                subtitle: copy.resetSubtitle
            )

            LedgerField(
                label: copy.emailLabel,
                placeholder: copy.emailPlaceholder,
                text: $model.email,
                keyboardType: .emailAddress,
                isFocused: isFocused
            )
            .focused($isFocused)
            .padding(.top, 16)

            if let validationMessage = model.validationMessage {
                AccountNotice(text: validationMessage, isError: true)
            }

            if let infoMessage = model.infoMessage {
                AccountNotice(text: infoMessage, isError: false)
            }

            Button("SEND RESET LINK") {
                isFocused = false
                _ = model.validatePasswordReset(language: settings.language)
            }
            .buttonStyle(ArchivalPrimaryButtonStyle())
            .padding(.top, 8)

            Text(copy.resetSecurityNote)
                .font(.bookclubBodySmall)
                .foregroundStyle(Color.bookclubInkSoft)
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity)
                .padding(.top, 4)
        }
        .navigationTitle(copy.resetNavigationTitle)
    }
}

struct EmailVerificationView: View {
    @Bindable var model: AccountViewModel
    let onReturnToSignIn: () -> Void

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        AccountScrollView {
            VStack(alignment: .center, spacing: 24) {
                Image(systemName: "envelope.open")
                    .font(.system(size: 42, weight: .light))
                    .foregroundStyle(Color.bookclubInk)
                    .accessibilityHidden(true)

                AccountHeader(
                    eyebrow: copy.verificationSection,
                    title: copy.verificationTitle,
                    subtitle: copy.verificationSubtitle
                )
                .frame(maxWidth: .infinity, alignment: .leading)

                if !model.email.isEmpty {
                    Text(model.email)
                        .font(.bookclubBody.weight(.semibold))
                        .foregroundStyle(Color.bookclubInk)
                        .padding(.horizontal, 16)
                        .padding(.vertical, 12)
                        .background(Color.bookclubParchmentHigh.opacity(0.7))
                        .clipShape(RoundedRectangle(cornerRadius: 8))
                }

                Text(copy.verificationNote)
                    .font(.bookclubBodySmall)
                    .foregroundStyle(Color.bookclubInkSoft)
                    .multilineTextAlignment(.center)

                Button(copy.returnToSignIn) {
                    onReturnToSignIn()
                }
                .buttonStyle(ArchivalPrimaryButtonStyle())
                .padding(.top, 8)
            }
            .frame(maxWidth: .infinity)
        }
        .navigationTitle(copy.verificationNavigationTitle)
    }
}

struct SettingsView: View {
    @Bindable var settings: AppSettings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        AccountScrollView {
            AccountHeader(
                eyebrow: copy.settingsSection,
                title: copy.settingsTitle,
                subtitle: copy.settingsSubtitle
            )

            VStack(alignment: .leading, spacing: 14) {
                Text(copy.languageLabel)
                    .font(.bookclubLabel)
                    .tracking(1.2)
                    .foregroundStyle(Color.bookclubInkSoft)

                ForEach(AppLanguage.allCases) { language in
                    Button {
                        settings.language = language
                    } label: {
                        HStack(spacing: 14) {
                            VStack(alignment: .leading, spacing: 4) {
                                Text(language.displayName)
                                    .font(.bookclubBody.weight(.semibold))
                                    .foregroundStyle(Color.bookclubInk)

                                Text(language == .englishUS ? "English" : "Português")
                                    .font(.bookclubBodySmall)
                                    .foregroundStyle(Color.bookclubInkSoft)
                            }

                            Spacer()

                            Image(systemName: settings.language == language ? "checkmark.circle.fill" : "circle")
                                .font(.system(size: 21, weight: .regular))
                                .foregroundStyle(settings.language == language ? Color.bookclubBrass : Color.bookclubOutline)
                        }
                        .padding(16)
                        .background(settings.language == language ? Color.bookclubParchmentHigh : Color.bookclubParchmentBright)
                        .overlay {
                            RoundedRectangle(cornerRadius: 10)
                                .stroke(
                                    settings.language == language ? Color.bookclubInk : Color.bookclubOutlineSoft,
                                    lineWidth: 1
                                )
                        }
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                    }
                    .buttonStyle(.plain)
                }

                Text(copy.languageDescription)
                    .font(.bookclubBodySmall)
                    .foregroundStyle(Color.bookclubInkSoft)
                    .padding(.top, 4)
            }
            .padding(.top, 8)
        }
        .navigationTitle(copy.settingsTitle)
    }
}

struct AccountScrollView<Content: View>: View {
    @ViewBuilder let content: () -> Content

    var body: some View {
        ZStack {
            Color.bookclubParchment
                .ignoresSafeArea()

            ScrollView {
                VStack(alignment: .leading, spacing: 24, content: content)
                    .padding(.horizontal, 24)
                    .padding(.top, 24)
                    .padding(.bottom, 32)
            }
            .scrollDismissesKeyboard(.interactively)
        }
    }
}

struct AccountDivider: View {
    let title: String

    var body: some View {
        HStack(spacing: 12) {
            Rectangle()
                .fill(Color.bookclubOutlineSoft)
                .frame(height: 1)

            Text(title)
                .font(.bookclubLabel)
                .tracking(1.2)
                .foregroundStyle(Color.bookclubInkSoft)
                .fixedSize()

            Rectangle()
                .fill(Color.bookclubOutlineSoft)
                .frame(height: 1)
        }
        .padding(.vertical, 8)
    }
}
