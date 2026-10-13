import PhotosUI
import SwiftUI

/// The account tab: who you are, how you get in, how the app looks, and the two ways
/// out.
///
/// Grouped rows rather than a stack of cards — a settings screen is a list of facts and
/// switches, and drawing each one as its own panel makes finding anything harder.
/// Deleting keeps its own group at the bottom, its own colour, and a confirmation that
/// says what disappears before it asks for the password.
struct AccountTabView: View {
    let user: AuthUser?
    var sessionIsMemoryOnly = false
    var onSignOut: () async -> Void = {}
    @Bindable var model: AccountTabViewModel
    var pushSettingsModel: PushSettingsModel?
    let badges: BadgesStore?
    let onOpenBadges: () -> Void
    var legalAccess = LegalAccessConfiguration()

    init(
        user: AuthUser?,
        sessionIsMemoryOnly: Bool = false,
        onSignOut: @escaping () async -> Void = {},
        model: AccountTabViewModel,
        pushSettingsModel: PushSettingsModel? = nil,
        badges: BadgesStore? = nil,
        onOpenBadges: @escaping () -> Void = {},
        legalAccess: LegalAccessConfiguration = LegalAccessConfiguration()
    ) {
        self.user = user
        self.sessionIsMemoryOnly = sessionIsMemoryOnly
        self.onSignOut = onSignOut
        _model = Bindable(wrappedValue: model)
        self.pushSettingsModel = pushSettingsModel
        self.badges = badges
        self.onOpenBadges = onOpenBadges
        self.legalAccess = legalAccess
    }

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubPage(flow: .page, backdrop: .literary) {
            // No "Account" title above this: the tab bar already says where you are,
            // and the answer to "whose account is this" deserves the display slot.
            IdentityHeader(user: user, copy: copy)

            // A session that will not survive the next launch is a fault, not a
            // confirmation — it takes the alert hue rather than the mint one.
            if sessionIsMemoryOnly {
                BookclubNotice(text: copy.sessionNotPersisted, isError: true)
            }

            if let errorMessage = model.errorMessage {
                BookclubNotice(text: errorMessage, isError: true)
            }

            ProfileGroup(user: user, copy: copy, model: model, badges: badges, onOpenBadges: onOpenBadges)

            SecurityGroup(
                copy: copy,
                model: model,
                isEmailVerified: user?.emailVerified == true
            )

            if let pushSettingsModel {
                NotificationsGroup(copy: copy, model: pushSettingsModel)
            }

            PreferencesGroup(copy: copy)

            LegalGroup(copy: copy, legalAccess: legalAccess)

            BookclubSettingsGroup(title: copy.accountSectionDanger) {
                BookclubSettingsRow(
                    title: copy.signOutAction,
                    role: .action,
                    action: {
                        guard !model.isSigningOut else { return }
                        Task { await onSignOut() }
                    },
                    hasTrailingContent: model.isSigningOut
                ) {
                    if model.isSigningOut {
                        ProgressView().tint(BookclubColor.primary)
                    }
                }
                .accessibilityIdentifier("account.sign-out")
                .disabled(model.isSigningOut)

                BookclubRowDivider()

                BookclubSettingsRow(
                    title: copy.deleteAccountAction,
                    note: copy.deleteAccountBody,
                    role: .destructive,
                    action: { model.startDelete() }
                )
                .accessibilityIdentifier("account.delete.open")
            }
        }
        .sheet(isPresented: $model.isConfirmingDelete, onDismiss: { model.cancelDelete() }) {
            DeleteAccountSheet(model: model)
        }
        .sheet(isPresented: $model.isChangingPassword, onDismiss: { model.cancelPasswordChange() }) {
            ChangePasswordSheet(email: user?.email ?? "", model: model)
        }
        .task { if let badges { await badges.loadIfNeeded() } }
    }
}

private struct LegalGroup: View {
    let copy: BookclubCopy
    let legalAccess: LegalAccessConfiguration

    @Environment(\.openURL) private var openURL
    @State private var feedback: String?

    var body: some View {
        BookclubSettingsGroup(title: copy.accountSectionLegal) {
            legalRow(copy.privacyPolicy, url: legalAccess.privacyPolicyURL)
            BookclubRowDivider()
            legalRow(copy.termsAndCommunityStandards, url: legalAccess.termsURL)
            BookclubRowDivider()
            legalRow(copy.support, url: legalAccess.supportURL)

            if let feedback {
                BookclubNotice(text: feedback, isError: true)
                    .padding(.horizontal, BookclubSpace.cardPadding)
                    .padding(.bottom, BookclubSpace.stackSm)
            }
        }
    }

    private func legalRow(_ title: String, url: URL?) -> some View {
        BookclubSettingsRow(
            title: title,
            role: .action,
            action: {
                guard let url else {
                    feedback = title == copy.support ? copy.supportUnavailable : copy.legalLinkUnavailable
                    return
                }
                openURL(url) { accepted in
                    feedback = accepted ? nil : copy.legalLinkOpenFailed
                }
            }
        )
        .accessibilityAddTraits(.isLink)
    }
}

// MARK: - Identity

/// Avatar, name, email, and whether the address is confirmed. This is the screen's
/// heading, so the name is set in display type and the avatar carries the reader's
/// accent colour rather than one shared pale blue.
private struct IdentityHeader: View {
    let user: AuthUser?
    let copy: BookclubCopy

    @Environment(AppSettings.self) private var settings

    var body: some View {
        Group {
            if dynamicTypeSize.isBookclubAccessibilitySize {
                VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
                    avatar
                    identityDetails
                }
            } else {
                HStack(alignment: .top, spacing: BookclubSpace.relatedSiblings) {
                    avatar
                    identityDetails
                    Spacer(minLength: 0)
                }
            }
        }
    }

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private var avatar: some View {
        BookclubAvatar(
            image: settings.profileImage,
            remoteImage: user?.image?.bookclubImage,
            remoteURL: user?.image?.bookclubImageURL,
            name: user?.displayName ?? "",
            size: BookclubSpace.avatarProfile
        )
    }

    private var identityDetails: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.inlineIconLabel) {
            BookclubIdentityName(
                name: user?.displayName ?? "",
                standardStyle: .headlineLg
            )

            if let email = user?.email, !email.isEmpty, email != user?.displayName {
                Text(email)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }

            VerificationBadge(isVerified: user?.emailVerified == true, copy: copy)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// A verified address is a confirmed permission boundary, so it carries the
/// cobalt role tone and seal instead of receding as a neutral metadata chip.
private struct VerificationBadge: View {
    let isVerified: Bool
    let copy: BookclubCopy

    var body: some View {
        BookclubStatusBadge(
            label: isVerified ? copy.accountEmailVerified : copy.accountEmailUnverified,
            tone: isVerified ? .primary : .neutral,
            systemImage: isVerified ? "checkmark.seal.fill" : "envelope.badge"
        )
    }
}

// MARK: - Profile

private struct ProfileGroup: View {
    let user: AuthUser?
    let copy: BookclubCopy
    @Bindable var model: AccountTabViewModel
    let badges: BadgesStore?
    let onOpenBadges: () -> Void

    @Environment(AppSettings.self) private var settings
    @Environment(BookclubToastCenter.self) private var toasts
    @State private var pickedPhoto: PhotosPickerItem?
    @State private var photoErrorMessage: String?
    @State private var isRemovingPhoto = false

    var body: some View {
        // Resolved out here on purpose: the picker's label closure is Sendable, so it
        // cannot read `settings` itself.
        let hasPhoto = settings.profileImage != nil || !(user?.image ?? "").isEmpty
        let pickerTitle = hasPhoto ? copy.photoChange : copy.photoAdd
        let isUpdatingProfile = model.isUpdatingProfile

        return BookclubSettingsGroup(title: copy.accountSectionProfile) {
            BookclubSettingsRow(title: copy.photoLabel, note: photoErrorMessage) {
                HStack(spacing: BookclubSpace.stackSm) {
                    // Removing is the quieter of the two: cobalt is spent on the
                    // action people actually came for.
                    if hasPhoto {
                        Button {
                            Task { await removePhoto() }
                        } label: {
                            Text(isRemovingPhoto ? copy.photoRemoving : copy.photoRemove)
                                .bookclubText(.labelBold)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .frame(minHeight: BookclubSpace.tapTarget)
                                .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                        .disabled(model.isUpdatingProfile)
                    }

                    PhotosPicker(selection: $pickedPhoto, matching: .images, photoLibrary: .shared()) {
                        if isUpdatingProfile {
                            ProgressView().tint(BookclubColor.primary)
                                .frame(minHeight: BookclubSpace.tapTarget)
                        } else {
                            PhotoPickerLabel(title: pickerTitle)
                        }
                    }
                    .disabled(model.isUpdatingProfile)
                }
            }

            BookclubRowDivider()

            BookclubSettingsRow(
                title: copy.accountNameRow,
                action: { model.startNameEdit(currentName: user?.displayName ?? "") }
            ) {
                BookclubSettingsValue(text: user?.displayName ?? "")
            }

            BookclubRowDivider()

            BookclubSettingsRow(title: copy.accountEmailRow) {
                BookclubSettingsValue(text: user?.email ?? "")
            }

            // Unconfirmed addresses get the one action that fixes them, next to the
            // address itself. Confirmed ones get no row at all.
            if user?.emailVerified != true {
                BookclubRowDivider()

                BookclubSettingsRow(
                    title: copy.verifyEmailRow,
                    note: model.verificationMessage,
                    role: .action,
                    action: model.isSendingVerification
                        ? nil
                        : { model.sendVerificationEmail(language: settings.language) },
                    hasTrailingContent: model.isSendingVerification
                ) {
                    if model.isSendingVerification {
                        BookclubSettingsValue(text: copy.sendingValue)
                    }
                }
                .accessibilityIdentifier("account.verify-email.submit")
            }

            if badges != nil {
                BookclubRowDivider()

                BookclubSettingsRow(
                    title: copy.badgeRow,
                    note: copy.badgeRowNote,
                    role: .action,
                    action: onOpenBadges
                ) {
                    Image(systemName: "chevron.right")
                        .bookclubIcon(BookclubIcon.sm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .accessibilityHidden(true)
                }
            }
        }
        .onChange(of: pickedPhoto) { _, item in
            guard let item else { return }
            Task { await store(item) }
        }
        .sheet(isPresented: $model.isEditingName, onDismiss: { model.cancelNameEdit() }) {
            EditNameSheet(model: model)
        }
    }

    private func store(_ item: PhotosPickerItem) async {
        defer { pickedPhoto = nil }
        do {
            guard let data = try await item.loadTransferable(type: Data.self) else {
                photoErrorMessage = copy.photoFailed
                return
            }
            let reference = try settings.profileImageReference(data)
            guard await model.saveImage(reference: reference, language: settings.language) else {
                photoErrorMessage = model.profileErrorMessage ?? copy.profileUpdateFailed
                return
            }
            try settings.setProfileImage(data)
            photoErrorMessage = nil
            toasts.show(copy.savedToast)
        } catch let error as ProfileImageError {
            switch error {
            case .tooLarge:
                photoErrorMessage = copy.photoTooLarge
            case .unreadable:
                photoErrorMessage = copy.photoFailed
            }
        } catch {
            photoErrorMessage = copy.photoFailed
        }
    }

    private func removePhoto() async {
        isRemovingPhoto = true
        photoErrorMessage = nil
        defer { isRemovingPhoto = false }

        guard await model.saveImage(reference: nil, language: settings.language) else {
            photoErrorMessage = model.profileErrorMessage ?? copy.profileUpdateFailed
            return
        }
        settings.clearProfileImage()
        toasts.show(copy.savedToast)
    }
}

/// The picker's label closure is not main-actor isolated, so the styling lives in a
/// view of its own.
private struct PhotoPickerLabel: View {
    let title: String

    var body: some View {
        Text(title)
            .bookclubText(.labelBold)
            .foregroundStyle(BookclubColor.primary)
            .frame(minHeight: BookclubSpace.tapTarget)
            .contentShape(Rectangle())
    }
}

private struct EditNameSheet: View {
    @Bindable var model: AccountTabViewModel

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @FocusState private var isFocused: Bool

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                Text(copy.editName)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)

                BookclubField(
                    label: copy.nameLabel,
                    placeholder: copy.namePlaceholder,
                    text: $model.draftName,
                    isFocused: isFocused,
                    errorMessage: model.profileErrorMessage,
                    textContentType: .name,
                    submitLabel: .done,
                    inputAutocapitalization: .words,
                    onSubmit: submit
                )
                .focused($isFocused)
            }

            VStack(spacing: BookclubSpace.stackSm) {
                Button {
                    submit()
                } label: {
                    Text(copy.saveChanges)
                }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .solid,
                        size: .lg,
                        isLoading: model.isUpdatingProfile
                    )
                )
                .disabled(model.isUpdatingProfile)

                Button(copy.cancelAction) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .lg))
            }
        }
        .padding(.horizontal, BookclubSpace.containerMargin)
        .padding(.top, BookclubSpace.stackMd)
        .padding(.bottom, BookclubSpace.stackMd)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(BookclubColor.surface)
        .bookclubSheet([.medium])
    }

    private func submit() {
        isFocused = false
        Task {
            if await model.saveName(language: settings.language) {
                dismiss()
            }
        }
    }
}

// MARK: - Security

private struct SecurityGroup: View {
    let copy: BookclubCopy
    let model: AccountTabViewModel
    let isEmailVerified: Bool

    var body: some View {
        BookclubSettingsGroup(title: copy.accountSectionSecurity) {
            // A new password arrives as an emailed link, so an unconfirmed address has
            // nowhere to send it. The row says that instead of failing after the tap.
            BookclubSettingsRow(
                title: copy.changePasswordRow,
                note: isEmailVerified ? nil : copy.changePasswordNeedsEmail,
                action: isEmailVerified ? { model.startPasswordChange() } : nil
            )
            .accessibilityIdentifier("account.change-password.open")
        }
    }
}

private struct ChangePasswordSheet: View {
    let email: String
    @Bindable var model: AccountTabViewModel

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                Text(copy.changePasswordTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(copy.changePasswordBody(email))
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }

            if let message = model.resetLinkMessage {
                BookclubNotice(text: message, isError: model.resetLinkFailed)
            }

            VStack(spacing: BookclubSpace.stackSm) {
                Button {
                    Task { await model.sendPasswordResetLink(email: email, language: settings.language) }
                } label: {
                    Text(copy.changePasswordSend)
                }
                .buttonStyle(
                    BookclubButtonStyle(variant: .solid, size: .lg, isLoading: model.isSendingResetLink)
                )
                .disabled(model.isSendingResetLink)
                .accessibilityIdentifier("account.change-password.submit")

                Button(copy.cancelAction) { model.cancelPasswordChange() }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .lg))
                    .accessibilityIdentifier("account.change-password.cancel")
            }
        }
        .padding(.horizontal, BookclubSpace.containerMargin)
        .padding(.top, BookclubSpace.stackMd)
        .padding(.bottom, BookclubSpace.stackMd)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(BookclubColor.surface)
        .bookclubSheet([.medium])
        .accessibilityIdentifier("account.change-password.sheet")
    }
}

// MARK: - Notifications

private struct NotificationsGroup: View {
    let copy: BookclubCopy
    @Bindable var model: PushSettingsModel

    @Environment(AppSettings.self) private var settings

    var body: some View {
        BookclubSettingsGroup(title: copy.accountSectionNotifications) {
            BookclubSettingsRow(
                title: copy.notificationsRow,
                role: .action,
                action: {
                    model.setNotificationsEnabled(
                        !model.notificationsEnabled,
                        language: settings.language
                    )
                }
            ) {
                Toggle(
                    copy.notificationsRow,
                    isOn: Binding(
                        get: { model.notificationsEnabled },
                        set: { model.setNotificationsEnabled($0, language: settings.language) }
                    )
                )
                .labelsHidden()
                .tint(BookclubColor.primary)
                // The settings-row Button owns the whole-row interaction. Keep the
                // switch as visual state only so a tap cannot fire both controls.
                .allowsHitTesting(false)
                .accessibilityHidden(true)
                .disabled(
                    model.isUpdating ||
                        model.isLoading ||
                        model.isSignOutInProgress ||
                        model.engagementSettings == nil
                )
                .accessibilityValue(model.notificationsEnabled ? copy.notificationsOnValue : copy.notificationsOffValue)
            }
            .background(BookclubColor.primaryTint08)
            .accessibilityValue(model.notificationsEnabled ? copy.notificationsOnValue : copy.notificationsOffValue)
            .disabled(
                model.isUpdating ||
                    model.isLoading ||
                    model.isSignOutInProgress ||
                    model.engagementSettings == nil
            )

            BookclubRowDivider()

            BookclubSettingsRow(
                title: copy.streakReminderRow,
                role: .normal
            ) {
                Toggle(
                    copy.streakReminderRow,
                    isOn: Binding(
                        get: {
                            model.engagementSettings?.streakReminderEnabled ?? false
                        },
                        set: { enabled in
                            guard model.notificationsEnabled,
                                  model.engagementSettings != nil else { return }
                            model.setStreakReminder(enabled, language: settings.language)
                        }
                    )
                )
                .labelsHidden()
                .tint(BookclubColor.primary)
                .allowsHitTesting(model.notificationsEnabled && categoryInteractionReady)
                .accessibilityRespondsToUserInteraction(model.notificationsEnabled && categoryInteractionReady)
                .disabled(!categoryInteractionReady)
                .accessibilityValue(
                    (model.engagementSettings?.streakReminderEnabled ?? false)
                        ? copy.notificationsOnValue
                        : copy.notificationsOffValue
                )
            }
            .opacity(categoryOpacity)

            BookclubRowDivider()

            BookclubSettingsRow(
                title: copy.newClubBookNotificationsRow,
                role: .normal
            ) {
                Toggle(
                    copy.newClubBookNotificationsRow,
                    isOn: Binding(
                        get: {
                            model.engagementSettings?.newClubBookNotificationsEnabled ?? false
                        },
                        set: { enabled in
                            guard model.notificationsEnabled,
                                  model.engagementSettings != nil else { return }
                            model.setNewClubBookNotifications(enabled, language: settings.language)
                        }
                    )
                )
                .labelsHidden()
                .tint(BookclubColor.primary)
                .allowsHitTesting(model.notificationsEnabled && categoryInteractionReady)
                .accessibilityRespondsToUserInteraction(model.notificationsEnabled && categoryInteractionReady)
                .disabled(!categoryInteractionReady)
                .accessibilityValue(
                    (model.engagementSettings?.newClubBookNotificationsEnabled ?? false)
                        ? copy.notificationsOnValue
                        : copy.notificationsOffValue
                )
            }
            .opacity(categoryOpacity)

            BookclubRowDivider()

            BookclubSettingsRow(
                title: copy.milestoneNotificationsRow,
                role: .normal
            ) {
                Toggle(
                    copy.milestoneNotificationsRow,
                    isOn: Binding(
                        get: {
                            model.engagementSettings?.milestoneNotificationEnabled ?? false
                        },
                        set: { enabled in
                            guard model.notificationsEnabled,
                                  model.engagementSettings != nil else { return }
                            model.setMilestoneNotifications(enabled, language: settings.language)
                        }
                    )
                )
                .labelsHidden()
                .tint(BookclubColor.primary)
                .allowsHitTesting(model.notificationsEnabled && categoryInteractionReady)
                .accessibilityRespondsToUserInteraction(model.notificationsEnabled && categoryInteractionReady)
                .disabled(!categoryInteractionReady)
                .accessibilityValue(
                    (model.engagementSettings?.milestoneNotificationEnabled ?? false)
                        ? copy.notificationsOnValue
                        : copy.notificationsOffValue
                )
            }
            .opacity(categoryOpacity)
        }
    }

    private var categoryInteractionReady: Bool {
        model.engagementSettings != nil &&
            !model.isUpdating &&
            !model.isLoading &&
            !model.isSignOutInProgress
    }

    private var categoryOpacity: Double {
        model.notificationsEnabled ? 1 : BookclubEmphasis.notificationCategoriesDisabledOpacity
    }
}

// MARK: - Preferences

private struct PreferencesGroup: View {
    let copy: BookclubCopy

    @Environment(AppSettings.self) private var settings

    private var themeLabels: [(AppTheme, String)] {
        [(.light, copy.themeLight), (.dark, copy.themeDark)]
    }

    private var iconItems: [BookclubAppIconPickerItem] {
        return AppIcon.allCases.map { icon in
            BookclubAppIconPickerItem(
                id: icon.id,
                label: label(for: icon),
                previewAsset: icon.previewAsset
            )
        }
    }

    private func label(for icon: AppIcon) -> String {
        switch icon {
        case .nooklingA1: copy.appIconOriginal
        case .nooklingA2: copy.appIconSpark
        case .nooklingA3: copy.appIconTide
        case .nooklingA4: copy.appIconGarden
        case .nooklingA5: copy.appIconCozy
        case .nooklingA6: copy.appIconNight
        }
    }

    var body: some View {
        BookclubSettingsGroup(title: copy.accountSectionPreferences) {
            ChoiceRow(title: copy.languageLabel) {
                ForEach(AppLanguage.allCases) { language in
                    BookclubChip(
                        label: language.displayName,
                        isSelected: settings.language == language
                    ) {
                        settings.setLanguage(language)
                    }
                }
            }

            BookclubRowDivider()

            ChoiceRow(title: copy.themeLabel) {
                ForEach(themeLabels, id: \.0) { theme, label in
                    BookclubChip(label: label, isSelected: settings.theme == theme) {
                        settings.theme = theme
                    }
                }
            }

            BookclubRowDivider()

            BookclubAppIconPicker(
                title: copy.appIconLabel,
                items: iconItems,
                selectedID: settings.icon.id
            ) { selectedID in
                guard let icon = AppIcon(rawValue: selectedID) else { return }
                Task { await settings.setIcon(icon) }
            }
        }
    }
}

/// A settings row whose value is a choice rather than a fact, so the options sit under
/// the title instead of squeezing onto the trailing edge.
private struct ChoiceRow<Options: View>: View {
    let title: String
    var note: String?
    @ViewBuilder let options: () -> Options

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            VStack(alignment: .leading, spacing: BookclubSpace.tightGap) {
                Text(title)
                    .bookclubText(.bodyMd)
                    .fontWeight(.medium)
                    .foregroundStyle(BookclubColor.onSurface)

                if let note {
                    Text(note)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }

            HStack(alignment: .top, spacing: BookclubSpace.s1) {
                options()
                Spacer(minLength: 0)
            }
        }
        .padding(.horizontal, BookclubSpace.cardPadding)
        .padding(.vertical, BookclubSpace.stackSm)
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

// MARK: - Deletion

private struct DeleteAccountSheet: View {
    @Bindable var model: AccountTabViewModel

    @Environment(AppSettings.self) private var settings
    @FocusState private var isPasswordFocused: Bool

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(copy.deleteConfirmTitle)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)

                    Text(copy.deleteConfirmBody)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }

                BookclubField(
                    label: copy.currentPasswordLabel,
                    placeholder: "",
                    text: $model.deletePassword,
                    inputAccessibilityIdentifier: "account.delete.password",
                    isFocused: isPasswordFocused,
                    errorMessage: model.deleteErrorMessage,
                    isSecure: true,
                    isRevealed: $model.isDeletePasswordRevealed,
                    showsVisibilityToggle: true,
                    textContentType: .password,
                    submitLabel: .go,
                    revealLabel: copy.showPassword,
                    hideLabel: copy.hidePassword,
                    onSubmit: submit
                )
                .focused($isPasswordFocused)
                .onChange(of: model.deletePassword) { model.deletePasswordDidChange() }

                VStack(spacing: BookclubSpace.stackSm) {
                    Button(action: submit) {
                        Text(copy.deleteConfirmAction)
                    }
                    .buttonStyle(
                        BookclubButtonStyle(
                            variant: .danger,
                            size: .lg,
                            isLoading: model.isDeleting
                        )
                    )
                    .disabled(model.isDeleting)
                    .accessibilityIdentifier("account.delete.confirm")

                    Button(copy.cancelAction) {
                        model.cancelDelete()
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .lg))
                    .accessibilityIdentifier("account.delete.cancel")
                }
            }
            .padding(.horizontal, BookclubSpace.containerMargin)
            .padding(.top, BookclubSpace.stackMd)
            .padding(.bottom, BookclubSpace.stackLg)
        }
        .scrollDismissesKeyboard(.interactively)
        .background(BookclubColor.surface)
        .bookclubSheet([.medium, .large])
        .accessibilityIdentifier("account.delete.sheet")
    }

    private func submit() {
        isPasswordFocused = false
        Task { await model.deleteAccount(language: settings.language) }
    }
}
