import SwiftUI

/// What the create form's focus can rest on.
enum ClubCreateField {
    case name, description
}

/// Name and description inputs; submitting the name moves focus to the description.
struct ClubCreateFields: View {
    let copy: BookclubCopy
    @Binding var name: String
    @Binding var description: String
    let nameError: String?
    let focus: FocusState<ClubCreateField?>.Binding

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            BookclubField(
                label: copy.clubNameLabel,
                placeholder: copy.clubNamePlaceholder,
                text: $name,
                isFocused: focus.wrappedValue == .name,
                errorMessage: nameError,
                textContentType: .name,
                submitLabel: .next,
                inputAutocapitalization: .sentences,
                onSubmit: { focus.wrappedValue = .description }
            )
            .focused(focus, equals: .name)
            .accessibilityIdentifier("club.create.name")

            BookclubField(
                label: copy.clubDescriptionLabel,
                placeholder: copy.clubDescriptionPlaceholder,
                text: $description,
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
}
