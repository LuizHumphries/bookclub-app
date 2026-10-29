import SwiftUI

struct ProfileGroup: View {
    let user: AuthUser?
    let copy: BookclubCopy
    @Bindable var model: AccountTabViewModel
    let badges: BadgesStore?
    let onOpenBadges: () -> Void

    @Environment(AppSettings.self) private var settings
    @Environment(BookclubToastCenter.self) private var toasts
    @State private var isChoosingAvatar = false

    var body: some View {
        BookclubSettingsGroup(title: copy.accountSectionProfile) {
            BookclubSettingsRow(
                title: copy.avatarLabel,
                action: { isChoosingAvatar = true }
            ) {
                BookclubAvatar(
                    name: user?.displayName ?? "",
                    id: user?.id ?? "",
                    preset: user?.avatarPreset,
                    size: BookclubSpace.s6
                )
            }
            .accessibilityIdentifier("account.avatar.change")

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
                .accessibilityIdentifier("account.badges.open")
            }
        }
        .sheet(isPresented: $isChoosingAvatar) {
            AccountAvatarSheet(user: user, model: model)
        }
        .sheet(isPresented: $model.isEditingName, onDismiss: { model.cancelNameEdit() }) {
            EditNameSheet(model: model)
        }
    }
}
