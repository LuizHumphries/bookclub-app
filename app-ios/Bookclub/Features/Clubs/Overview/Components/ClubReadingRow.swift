import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubReadingRow: View {
    let reading: APIClubReading
    let book: APIClubBook?
    let memberName: String?
    let copy: BookclubCopy

    /// Reader and page count on one line rather than stacked. Four lines of which
    /// three were `label-sm` in the same colour is a form, not a row, and the status
    /// word repeated "Reading" down the whole list — it now lives in the trailing
    /// glyph, which is absent for an open reading. A cobalt icon on every single row
    /// is what `CLAUDE.md` means by an all-cobalt screen being a bank.
    private var detail: String {
        var parts: [String] = []
        if let memberName, !memberName.isEmpty { parts.append(memberName) }
        if let pages = reading.trackedPages { parts.append(copy.clubPages(pages)) }
        return parts.joined(separator: " · ")
    }

    var body: some View {
        HStack(spacing: BookclubSpace.stackSm) {
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                if let title = book?.book.title {
                    Text(title)
                        .bookclubText(.bodyMd)
                        .fontWeight(.medium)
                        .foregroundStyle(BookclubColor.onSurface)
                }

                if !detail.isEmpty {
                    Text(detail)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            if reading.outcome != nil {
                Image(systemName: "checkmark.circle.fill")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.tertiary)
                    .accessibilityLabel(copy.clubReadingOutcome(reading.outcome))
            }
        }
        .padding(BookclubSpace.cardPadding)
    }
}
