import SwiftUI

struct SharedReadingManagerAction: View {
    let title: String
    let detail: String
    let icon: String
    let accent: BookclubAccent
    let enabled: Bool
    let onTap: () -> Void

    var body: some View {
        Button(action: onTap) {
            HStack(spacing: BookclubSpace.stackSm) {
                Image(systemName: icon)
                    .font(.system(size: BookclubIcon.xl, weight: BookclubSelection.iconWeight))
                    .foregroundStyle(accent.ink)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .background(accent.fill, in: Circle())
                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    Text(title).bookclubText(.labelBold).foregroundStyle(BookclubColor.onSurface)
                    Text(detail).bookclubText(.labelSm).foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .fixedSize(horizontal: false, vertical: true)
                Image(systemName: "arrow.up.right")
                    .font(.system(size: BookclubIcon.sm, weight: BookclubSelection.iconWeight))
                    .foregroundStyle(accent.ink)
                    .frame(width: BookclubSpace.s4, height: BookclubSpace.s4)
                    .background(accent.fill, in: Circle())
            }
            .multilineTextAlignment(.leading)
            .padding(.horizontal, BookclubSpace.stackSm)
            .padding(.vertical, BookclubSpace.stackSm)
            .frame(maxWidth: .infinity, minHeight: BookclubSelection.rowHeight)
            .background(BookclubColor.surfaceContainerLow)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
            .contentShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        }
        .buttonStyle(BookclubPressStyle())
        .disabled(!enabled)
    }
}
