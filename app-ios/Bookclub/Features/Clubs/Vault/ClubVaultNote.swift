import SwiftUI

/// A note, as its writer's own block of colour. Viewer notes use the same row and accent
/// treatment as every other Club-visible annotation; only the display-only rating/progress
/// override differs because shared metadata omits those fields.
///
/// `body-lg` — the largest body size in the system — because what someone wrote about a
/// book is the reason this screen exists, and it should not be typeset smaller than the
/// author's name above it. Ink on its own fill, never a role colour at low opacity.
struct ClubVaultNote: View {
    let text: String
    let accent: BookclubAccent?
    let reviewLabel: String?
    let reportLabel: String?
    let onReport: (() -> Void)?

    init(
        text: String,
        accent: BookclubAccent?,
        reviewLabel: String? = nil,
        reportLabel: String? = nil,
        onReport: (() -> Void)? = nil
    ) {
        self.text = text
        self.accent = accent
        self.reviewLabel = reviewLabel
        self.reportLabel = reportLabel
        self.onReport = onReport
    }

    var body: some View {
        HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                if let reviewLabel {
                    Text(reviewLabel)
                        .bookclubText(.labelBold)
                        .foregroundStyle(accent?.ink ?? BookclubColor.onSurfaceVariant)
                }
                Text(text)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(accent?.ink ?? BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            if let onReport, let reportLabel {
                Menu {
                    Button(reportLabel, systemImage: "flag", action: onReport)
                } label: {
                    Image(systemName: "ellipsis")
                        .bookclubIcon(BookclubIcon.sm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                }
                .accessibilityLabel(reportLabel)
            }
        }
        .padding(BookclubSpace.stackSm)
        .background(accent?.messageFill ?? BookclubColor.surfaceContainerHigh)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
    }
}
