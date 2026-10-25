import SwiftUI

/// The 24 preset avatars plus "Use initials". Shared by the account sheet and the club forms, so
/// both platforms offer the same choices in the same order.
///
/// `name` and `id` only feed the initials preview: the same owner keeps the same colour whether the
/// picker or a row is drawing it.
struct AvatarPresetPicker: View {
    let copy: BookclubCopy
    let name: String
    let id: String
    let selected: String?
    var isDisabled = false
    let onSelect: (String?) -> Void

    private let columns = [GridItem(.adaptive(minimum: BookclubSpace.tapTarget + BookclubSpace.s2), spacing: BookclubSpace.s2)]

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            LazyVGrid(columns: columns, alignment: .leading, spacing: BookclubSpace.s2) {
                ForEach(Array(AvatarPreset.keys.enumerated()), id: \.element) { index, key in
                    cell(isSelected: selected == key, label: copy.avatarPresetName(index + 1)) {
                        BookclubAvatar(name: "", id: key, preset: key, size: BookclubSpace.tapTarget)
                    } action: {
                        onSelect(key)
                    }
                    .accessibilityIdentifier("avatar-preset.\(key)")
                }
            }

            Button {
                onSelect(nil)
            } label: {
                HStack(spacing: BookclubSpace.stackSm) {
                    BookclubAvatar(name: name, id: id, preset: nil, size: BookclubSpace.tapTarget)
                    Text(copy.avatarUseInitials)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                    Spacer(minLength: 0)
                    if selected == nil {
                        Image(systemName: "checkmark.circle.fill")
                            .bookclubIcon(BookclubIcon.sm)
                            .foregroundStyle(BookclubColor.primary)
                            .accessibilityHidden(true)
                    }
                }
                .frame(minHeight: BookclubSpace.tapTarget)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .disabled(isDisabled)
            .accessibilityAddTraits(selected == nil ? .isSelected : [])
            .accessibilityIdentifier("avatar-preset.initials")
        }
        .accessibilityIdentifier("avatar-preset.picker")
    }

    private func cell<Content: View>(
        isSelected: Bool,
        label: String,
        @ViewBuilder content: () -> Content,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            content()
                .overlay(
                    Circle()
                        .stroke(BookclubColor.primary, lineWidth: isSelected ? BookclubSpace.s1 / 2 : 0)
                        .padding(-BookclubSpace.s1 / 2)
                )
                .frame(minWidth: BookclubSpace.tapTarget, minHeight: BookclubSpace.tapTarget)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(isDisabled)
        .accessibilityLabel(label)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}
