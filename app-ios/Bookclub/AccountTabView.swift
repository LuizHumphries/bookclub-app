import PhotosUI
import SwiftUI

/// The account tab: who you are, how the app looks, the way out, and the way to
/// leave for good.
///
/// Deleting is separated from everything else — its own card, its own colour, and a
/// confirmation step that states what disappears before it asks for the password.
struct AccountTabView: View {
    let user: AuthUser?
    var sessionIsMemoryOnly = false
    @Bindable var model: AccountTabViewModel

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubAuthScrollView {
            Text(copy.accountTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)

            ProfileCard(user: user, copy: copy)

            // A session that will not survive the next launch is a fault, not a
            // confirmation — it takes the alert hue rather than the mint one.
            if sessionIsMemoryOnly {
                BookclubNotice(text: copy.sessionNotPersisted, isError: true)
            }

            if let errorMessage = model.errorMessage {
                BookclubNotice(text: errorMessage, isError: true)
            }

            PreferencesCard(copy: copy)

            Button {
                Task { await model.signOut(language: settings.language) }
            } label: {
                if model.isSigningOut {
                    ProgressView().tint(BookclubColor.primary)
                } else {
                    Text(copy.signOutAction)
                }
            }
            .buttonStyle(
                BookclubButtonStyle(variant: .ghost, size: .lg, isEnabled: !model.isSigningOut)
            )
            .disabled(model.isSigningOut)

            BookclubCard(padding: BookclubSpace.cardPaddingLg) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.deleteAccountTitle)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)

                    Text(copy.deleteAccountBody)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)

                    Button(copy.deleteAccountAction) {
                        model.startDelete()
                    }
                    .buttonStyle(
                        BookclubButtonStyle(variant: .danger, size: .md, fullWidth: false)
                    )
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .padding(.top, BookclubSpace.s1)
        }
        .sheet(isPresented: $model.isConfirmingDelete, onDismiss: { model.cancelDelete() }) {
            DeleteAccountSheet(model: model)
        }
    }
}

// MARK: - Profile

private struct ProfileCard: View {
    let user: AuthUser?
    let copy: BookclubCopy

    @Environment(AppSettings.self) private var settings
    @State private var pickedPhoto: PhotosPickerItem?
    @State private var photoErrorMessage: String?

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.gutter) {
                HStack(spacing: BookclubSpace.gutter) {
                    BookclubAvatar(
                        image: settings.profileImage,
                        name: user?.displayName ?? "",
                        size: 72
                    )

                    VStack(alignment: .leading, spacing: 2) {
                        Text(copy.accountSubtitle)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)

                        Text(user?.displayName ?? "")
                            .bookclubText(.headlineMd)
                            .foregroundStyle(BookclubColor.onSurface)

                        if let email = user?.email, email != user?.displayName {
                            Text(email)
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                        }
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                HStack(spacing: BookclubSpace.stackSm) {
                    PhotosPicker(selection: $pickedPhoto, matching: .images, photoLibrary: .shared()) {
                        PhotoPickerLabel(
                            title: settings.profileImage == nil ? copy.photoAdd : copy.photoChange
                        )
                    }

                    if settings.profileImage != nil {
                        Button(copy.photoRemove) {
                            photoErrorMessage = nil
                            settings.clearProfileImage()
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
                    }

                    Spacer(minLength: 0)
                }

                Text(photoErrorMessage ?? copy.photoLocalNote)
                    .bookclubText(.labelSm)
                    .foregroundStyle(
                        photoErrorMessage == nil ? BookclubColor.onSurfaceVariant : BookclubColor.error
                    )
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .onChange(of: pickedPhoto) { _, item in
            guard let item else { return }
            Task { await store(item) }
        }
    }

    private func store(_ item: PhotosPickerItem) async {
        defer { pickedPhoto = nil }
        do {
            guard let data = try await item.loadTransferable(type: Data.self) else {
                photoErrorMessage = copy.photoFailed
                return
            }
            try settings.setProfileImage(data)
            photoErrorMessage = nil
        } catch {
            photoErrorMessage = copy.photoFailed
        }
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

// MARK: - Preferences

private struct PreferencesCard: View {
    let copy: BookclubCopy

    @Environment(AppSettings.self) private var settings

    private var themeLabels: [(AppTheme, String)] {
        [(.system, copy.themeSystem), (.light, copy.themeLight), (.dark, copy.themeDark)]
    }

    private var iconLabels: [(AppIcon, String)] {
        [(.reader, copy.appIconReader), (.room, copy.appIconRoom)]
    }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                Text(copy.preferencesTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)

                SettingRow(title: copy.languageLabel, note: copy.languageNote) {
                    ForEach(AppLanguage.allCases) { language in
                        BookclubChip(
                            label: language.displayName,
                            isSelected: settings.language == language
                        ) {
                            settings.setLanguage(language)
                        }
                    }
                }

                SettingRow(title: copy.themeLabel) {
                    ForEach(themeLabels, id: \.0) { theme, label in
                        BookclubChip(label: label, isSelected: settings.theme == theme) {
                            settings.theme = theme
                        }
                    }
                }

                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.appIconLabel)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurface)

                    if UIApplication.shared.supportsAlternateIcons {
                        HStack(spacing: BookclubSpace.gutter) {
                            ForEach(iconLabels, id: \.0) { icon, label in
                                IconOption(
                                    icon: icon,
                                    label: label,
                                    isSelected: settings.icon == icon
                                ) {
                                    Task { await settings.setIcon(icon) }
                                }
                            }
                            Spacer(minLength: 0)
                        }
                    } else {
                        Text(copy.appIconUnavailable)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                    }
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

private struct SettingRow<Options: View>: View {
    let title: String
    var note: String?
    @ViewBuilder let options: () -> Options

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurface)

            if let note {
                Text(note)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.bottom, 4)
            }

            HStack(spacing: BookclubSpace.s1) {
                options()
                Spacer(minLength: 0)
            }
        }
    }
}

private struct IconOption: View {
    let icon: AppIcon
    let label: String
    let isSelected: Bool
    let action: () -> Void

    private let side: CGFloat = 64

    var body: some View {
        Button(action: action) {
            VStack(spacing: 6) {
                Image(icon.previewAsset)
                    .resizable()
                    .scaledToFill()
                    .frame(width: side, height: side)
                    .clipShape(RoundedRectangle(cornerRadius: side * 0.25, style: .continuous))
                    // The ring is an overlay, so selecting never resizes the tile.
                    .overlay {
                        RoundedRectangle(cornerRadius: side * 0.25, style: .continuous)
                            .stroke(
                                isSelected ? BookclubColor.primary : BookclubColor.outlineVariant,
                                lineWidth: isSelected ? 3 : BookclubRadius.hairline
                            )
                    }

                Label {
                    Text(label)
                } icon: {
                    Image(systemName: isSelected ? "checkmark.circle.fill" : "circle")
                }
                .bookclubText(.labelSm)
                .foregroundStyle(isSelected ? BookclubColor.primary : BookclubColor.onSurfaceVariant)
            }
            .frame(minHeight: BookclubSpace.tapTarget)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .animation(BookclubMotion.press, value: isSelected)
        .accessibilityAddTraits(isSelected ? [.isButton, .isSelected] : .isButton)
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
                VStack(alignment: .leading, spacing: 6) {
                    Text(copy.deleteConfirmTitle)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)

                    Text(copy.deleteConfirmBody)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }

                BookclubCard {
                    BookclubField(
                        label: copy.currentPasswordLabel,
                        placeholder: "",
                        text: $model.deletePassword,
                        isFocused: isPasswordFocused,
                        errorMessage: model.deleteErrorMessage,
                        isSecure: true,
                        isRevealed: $model.isDeletePasswordRevealed,
                        showsVisibilityToggle: true,
                        showsSeparator: false,
                        textContentType: .password,
                        submitLabel: .go,
                        revealLabel: copy.showPassword,
                        hideLabel: copy.hidePassword,
                        onSubmit: submit
                    )
                    .focused($isPasswordFocused)
                    .onChange(of: model.deletePassword) { model.deletePasswordDidChange() }
                }

                VStack(spacing: BookclubSpace.stackSm) {
                    Button(action: submit) {
                        if model.isDeleting {
                            ProgressView().tint(BookclubColor.onErrorContainer)
                        } else {
                            Text(copy.deleteConfirmAction)
                        }
                    }
                    .buttonStyle(
                        BookclubButtonStyle(
                            variant: .danger,
                            size: .lg,
                            isEnabled: !model.isDeleting
                        )
                    )
                    .disabled(model.isDeleting)

                    Button(copy.cancelAction) {
                        model.cancelDelete()
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .lg))
                }
            }
            .padding(.horizontal, BookclubSpace.containerMargin)
            .padding(.top, BookclubSpace.stackMd)
            .padding(.bottom, BookclubSpace.stackLg)
        }
        .scrollDismissesKeyboard(.interactively)
        .background(BookclubColor.surface)
        .presentationDetents([.medium, .large])
        .presentationDragIndicator(.visible)
    }

    private func submit() {
        isPasswordFocused = false
        Task { await model.deleteAccount(language: settings.language) }
    }
}
