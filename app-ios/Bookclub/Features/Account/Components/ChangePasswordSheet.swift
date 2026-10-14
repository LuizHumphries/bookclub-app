import SwiftUI

struct ChangePasswordSheet: View {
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
