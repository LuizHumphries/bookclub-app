import SwiftUI

/// One anonymous note. No author, avatar or club: the API sends none and a note must stay
/// anonymous. A review in a list is a short, faded preview that opens its whole text;
/// `isFull` shows it uncut and without the report button.
struct CommunityNoteRow: View {
    let note: CommunityNote
    var isFull = false
    let copy: BookclubCopy
    let onOpenReview: (CommunityNote) -> Void
    let onReport: (CommunityNote) -> Void

    var body: some View {
        // Colour comes from the note itself (stable per id), never from who wrote it.
        let isRestricted = note.restricted || note.text == nil
        let accent = BookclubAccent.forKey(note.noteID)
        // A review in a list is a short, blurred-out preview that opens the whole text.
        let previews = !isFull && note.kind == .review
        let scalars = note.text?.unicodeScalars.count ?? 0
        let isCut = previews && scalars > BookclubReviewMetric.clubPreviewCharacters
        return HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
            // A reader's voice: a quote mark gives the note life without naming anyone.
            if !isRestricted {
                Image(systemName: "quote.opening")
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(accent.ink)
                    .accessibilityHidden(true)
            }
            if isRestricted {
                Text(copy.communityNotesRestricted)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .accessibilityIdentifier("community-note.restricted.\(note.noteID)")
            } else if let text = note.text {
                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    if note.kind == .review {
                        Text(copy.bookKindReview)
                            .bookclubText(.labelSm)
                            .foregroundStyle(accent.ink)
                    }
                    Text(isCut ? String(String.UnicodeScalarView(text.unicodeScalars.prefix(BookclubReviewMetric.clubPreviewCharacters))).trimmingCharacters(in: .whitespacesAndNewlines) : text)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)
                        .mask {
                            if isCut {
                                VStack(spacing: 0) {
                                    Color.black
                                    LinearGradient(colors: [.black, .clear], startPoint: .top, endPoint: .bottom)
                                        .frame(height: BookclubReviewMetric.previewFadeHeight)
                                }
                            } else {
                                Color.black
                            }
                        }
                        .textSelection(.enabled)
                        .accessibilityIdentifier("community-note.\(note.noteID)")
                    if isCut {
                        Button(copy.bookViewMore) { onOpenReview(note) }
                            .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
                            .accessibilityIdentifier("community-note.view-more.\(note.noteID)")
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .contentShape(Rectangle())
                .onTapGesture {
                    if isCut { onOpenReview(note) }
                }

                if !isFull {
                    Button {
                        onReport(note)
                    } label: {
                        Image(systemName: "flag")
                            .bookclubIcon(BookclubIcon.md)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                            .contentShape(Rectangle())
                    }
                    .buttonStyle(BookclubPressStyle())
                    .accessibilityLabel(copy.safetyReportAction)
                    .accessibilityHint(copy.communityNotesReportHint)
                    .accessibilityIdentifier("community-note.report.\(note.noteID)")
                }
            }
        }
        .padding(BookclubSpace.s2)
        .background(isRestricted ? BookclubColor.surfaceContainerLow : accent.messageFill)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
    }
}
