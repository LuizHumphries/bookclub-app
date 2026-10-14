import SwiftUI

struct SecurityGroup: View {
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
