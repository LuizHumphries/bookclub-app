import PhotosUI
import SwiftUI

/// What the field focus can rest on.
enum ClubSettingsField {
    case description
}

/// Artwork, name and description. A restricted club shows placeholders until the member
/// types, so masked values are never presented as the club's own.
struct ClubSettingsFields: View {
    let copy: BookclubCopy
    let isRestricted: Bool
    let remoteImage: String?
    let localImage: UIImage?
    let imageErrorMessage: String?
    @Binding var pickedPhoto: PhotosPickerItem?
    let name: Binding<String>
    let description: Binding<String>
    let nameWasEdited: Bool
    let descriptionWasEdited: Bool
    let nameError: String?
    let focus: FocusState<ClubSettingsField?>.Binding
    let onRemoveImage: () -> Void

    var body: some View {
        ClubImagePicker(
            copy: copy,
            selectedItem: $pickedPhoto,
            localImage: localImage,
            remoteImage: remoteImage,
            errorMessage: imageErrorMessage,
            onRemove: onRemoveImage
        )

        BookclubField(
            label: copy.clubSettingsNameLabel,
            placeholder: isRestricted && !nameWasEdited
                ? copy.clubRestrictedFallback
                : copy.clubNamePlaceholder,
            text: name,
            isFocused: false,
            errorMessage: nameError,
            inputAutocapitalization: .sentences
        )
        .accessibilityIdentifier("club.settings.name")

        BookclubField(
            label: copy.clubSettingsDescriptionLabel,
            placeholder: isRestricted && !descriptionWasEdited
                ? copy.clubRestrictedNotice
                : copy.clubSettingsDescriptionPlaceholder,
            text: description,
            isFocused: focus.wrappedValue == .description,
            submitLabel: .return,
            inputAutocapitalization: .sentences,
            axis: .vertical,
            lineLimit: 4...6,
            minHeight: BookclubSpace.controlHeight * 2,
            fieldAlignment: .topLeading
        )
        .focused(focus, equals: .description)
    }
}
