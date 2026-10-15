import PhotosUI
import SwiftUI

struct ProfileGroup: View {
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
