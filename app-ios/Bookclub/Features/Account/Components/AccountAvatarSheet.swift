import SwiftUI

/// Sheet with the preset grid for the signed-in account. Choosing a preset (or initials)
/// saves immediately and closes the sheet.
/// Android counterpart: `AccountAvatarSheet`.
struct AccountAvatarSheet: View {
    let user: AuthUser?
    @Bindable var model: AccountTabViewModel

    @Environment(AppSettings.self) private var settings
    @Environment(BookclubToastCenter.self) private var toasts
    @Environment(\.dismiss) private var dismiss
    @State private var selected: String?

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                Text(copy.avatarSheetTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .accessibilityAddTraits(.isHeader)

                HStack {
                    Spacer()
                    BookclubAvatar(
                        name: user?.displayName ?? "",
                        id: user?.id ?? "",
                        preset: selected,
                        size: BookclubSpace.avatarProfile
                    )
                    Spacer()
                }

                AvatarPresetPicker(
                    copy: copy,
                    name: user?.displayName ?? "",
                    id: user?.id ?? "",
                    selected: selected,
                    isDisabled: model.isUpdatingProfile,
                    onSelect: { preset in Task { await choose(preset) } }
                )

                if let message = model.profileErrorMessage {
                    BookclubNotice(text: message, isError: true)
                }

                Button(copy.cancelAction) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .lg))
            }
            .padding(.horizontal, BookclubSpace.containerMargin)
            .padding(.vertical, BookclubSpace.stackMd)
        }
        .background(BookclubColor.surface)
        .bookclubSheet([.large])
        .onAppear { selected = AvatarPreset.resolved(user?.avatarPreset) }
    }

    private func choose(_ preset: String?) async {
        let previous = selected
        selected = preset
        guard await model.saveAvatarPreset(preset, language: settings.language) else {
            selected = previous
            return
        }
        toasts.show(copy.savedToast)
        dismiss()
    }
}
