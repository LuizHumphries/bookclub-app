import SwiftUI

/// Capsule label shared by the privacy, sort and jump controls.
struct ReactionsUtilityControl: View {
    let icon: String
    let title: String
    var showsDisclosure: Bool = true

    var body: some View {
        HStack(spacing: BookclubSpace.zero) {
            Image(systemName: icon)
                .bookclubIcon(BookclubIcon.md)
                .padding(.trailing, BookclubSpace.stackSm)
            Text(title)
                .bookclubText(.labelSm)
                .lineLimit(2)
                .fixedSize(horizontal: false, vertical: true)
            Spacer(minLength: BookclubSpace.zero)
            if showsDisclosure {
                Image(systemName: "chevron.down").bookclubIcon(BookclubIcon.sm)
            }
        }
        .foregroundStyle(BookclubColor.onSurface)
        .padding(.horizontal, BookclubSpace.s2)
        .frame(minHeight: BookclubSpace.tapTarget)
        .background(BookclubColor.surfaceContainerLowest)
        .overlay {
            Capsule()
                .stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
        }
        .clipShape(Capsule())
    }
}
