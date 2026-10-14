import SwiftUI

struct DeleteAccountSheet: View {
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
