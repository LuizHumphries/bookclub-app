import SwiftUI

/// "See more notes" row under the inline preview; opens the full sheet.
struct CommunityNotesSeeMoreButton: View {
    let copy: BookclubCopy
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack {
                Text(copy.communityNotesSeeMore)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurface)
                Spacer(minLength: 0)
                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }
            .frame(minHeight: BookclubSpace.tapTarget)
            .contentShape(Rectangle())
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityIdentifier("community-notes.see-more")
    }
}
