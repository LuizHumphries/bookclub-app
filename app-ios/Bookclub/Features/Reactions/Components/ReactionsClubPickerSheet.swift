import Foundation
import SwiftUI

struct ReactionsClubPickerSheet: View {
    let copy: BookclubCopy
    let options: [ClubBookAudienceOption]
    let onSelect: (ClubBookAudienceOption) -> Void
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.stackMd) {
            Text(copy.reactionsChooseClub)
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
            ForEach(options) { option in
                Button { onSelect(option) } label: {
                    HStack {
                        Text(option.clubName).bookclubText(.bodyMd)
                        Spacer()
                        Image(systemName: "chevron.right").bookclubIcon(BookclubIcon.sm)
                    }
                    .foregroundStyle(BookclubColor.onSurface)
                    .frame(minHeight: BookclubSpace.controlHeight)
                }
                .buttonStyle(BookclubPressStyle())
            }
            Button(copy.bookCancel) { dismiss() }
                .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
        }
    }
}
