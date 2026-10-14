import SwiftUI

/// Capsule label shared by the "add image" and "add GIF" tools.
struct PageReactionComposerMediaPill: View {
    let title: String
    let icon: String
    let accent: BookclubAccent

    var body: some View {
        Label {
            Text(title).lineLimit(1)
        } icon: {
            Image(systemName: icon)
                .font(.system(size: BookclubIcon.md, weight: .medium))
        }
        .frame(minHeight: BookclubSpace.tapTarget)
        .padding(.horizontal, BookclubSpace.s2)
        .foregroundStyle(accent.ink)
        .background(accent.fill, in: Capsule())
        .contentShape(Capsule())
    }
}
