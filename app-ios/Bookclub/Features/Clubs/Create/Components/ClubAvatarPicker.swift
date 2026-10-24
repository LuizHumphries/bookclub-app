import SwiftUI

/// The club form's avatar card: the current choice at the top, the preset grid underneath.
struct ClubAvatarPicker: View {
    let copy: BookclubCopy
    let clubName: String
    let clubID: String
    @Binding var preset: String?

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                HStack(spacing: BookclubSpace.gutter) {
                    BookclubAvatar(
                        name: clubName,
                        id: clubID,
                        preset: preset,
                        size: BookclubAvatar.clubSize
                    )
                    Text(copy.clubAvatarLabel)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .frame(maxWidth: .infinity, alignment: .leading)
                }

                AvatarPresetPicker(
                    copy: copy,
                    name: clubName,
                    id: clubID,
                    selected: preset,
                    onSelect: { preset = $0 }
                )
            }
        }
    }
}
