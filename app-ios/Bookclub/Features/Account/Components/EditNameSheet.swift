import SwiftUI

struct EditNameSheet: View {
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
