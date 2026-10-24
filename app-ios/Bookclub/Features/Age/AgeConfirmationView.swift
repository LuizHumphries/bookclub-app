import SwiftUI

/// Blocking cover for accounts that have no birth month yet. It cannot be dismissed;
/// the only exits are confirming a date or logging out.
struct AgeConfirmationView: View {
    @Bindable var model: AgeConfirmationModel
    let onSignOut: () -> Void

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, decoration: .none, topPadding: BookclubSpace.s2) {
            if model.isUnderMinimum {
                BookclubAuthHeader(title: copy.ageUnderTitle, subtitle: copy.ageUnderBody)
                    .accessibilityIdentifier("account.age-confirm.under-minimum")
            } else {
                BookclubAuthHeader(title: copy.ageConfirmTitle, subtitle: copy.ageConfirmBody)

                BirthDatePicker(
                    copy: copy,
                    language: settings.language,
                    month: $model.birthMonth,
                    year: $model.birthYear,
                    idPrefix: "account.age-confirm"
                )

                if let code = model.errorCode {
                    BookclubNotice(text: copy.apiErrorMessage(code: code), isError: true)
                        .accessibilityIdentifier("account.age-confirm.error")
                }

                Button {
                    Task { await model.submit() }
                } label: {
                    Text(copy.ageConfirmAction)
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, isLoading: model.isSubmitting))
                .disabled(!model.canSubmit)
                .accessibilityIdentifier("account.age-confirm.submit")
            }

            Button(action: onSignOut) {
                Text(copy.signOutAction)
            }
            .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .lg))
            .accessibilityIdentifier("account.age-confirm.sign-out")
        }
        .accessibilityIdentifier("account.age-confirm")
        .interactiveDismissDisabled()
    }
}
