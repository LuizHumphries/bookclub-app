import SwiftUI

/// One member's verdict: who, how far, what they gave it, what they wrote.
struct ClubVaultEntry: View {
    let entry: APIClubBookShared
    let kind: UserBookAnnotationKind
    let copy: BookclubCopy
    let isViewer: Bool
    let viewerRating: Double?
    let viewerTrackedPages: Int?
    var reviewDisplay: ClubReviewDisplay = .inline
    let onReport: (APIClubBookAnnotation) -> Void

    private var name: String {
        entry.user.isRestricted
            ? copy.clubMemberRestrictedFallback
            : (entry.user.name ?? copy.clubMemberFallback)
    }

    /// Hashed from the name, so a member's notes are the same colour as the initials in
    /// their avatar and the same colour on every launch.
    private var accent: BookclubAccent { BookclubAccent.forKey(name) }
    private var displayedRating: Double? { isViewer ? viewerRating : entry.rating }
    private var reviewAnnotations: [APIClubBookAnnotation] {
        entry.annotations.filter { annotation in
            guard annotation.isReview, !annotation.notesRestricted, annotation.text != nil else { return false }
            if case .full(let id) = reviewDisplay { return annotation.id == id }
            return true
        }
    }
    private var displayedTrackedPages: Int? { isViewer ? viewerTrackedPages : entry.trackedPages }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                HStack(spacing: BookclubSpace.stackSm) {
                    BookclubAvatar(
                        image: nil,
                        remoteImage: entry.user.isRestricted ? nil : entry.user.image?.bookclubImage,
                        remoteURL: entry.user.isRestricted ? nil : entry.user.image?.bookclubImageURL,
                        name: name,
                        size: BookclubSpace.tapTarget
                    )

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(name)
                            .bookclubText(.bodyMd)
                            .fontWeight(.medium)
                            .foregroundStyle(BookclubColor.onSurface)
                            .lineLimit(1)

                        if let trackedPages = displayedTrackedPages {
                            Text(copy.clubPages(trackedPages))
                                .bookclubText(.labelSm)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)

                    // A rating is the loudest thing here, so it takes the trailing slot
                    // when there is one. Without one the slot says which kind of entry
                    // this is instead of leaving the row looking unfinished.
                    if let rating = displayedRating {
                        BookclubRatingMark(
                            rating: rating,
                            accessibilityLabel: copy.clubVaultRatingValue(name, rating)
                        )
                    } else if entry.notes.isEmpty {
                        BookclubStatusBadge(label: copy.clubVaultStillReading, tone: .progress)
                    } else {
                        Image(systemName: "star.slash")
                            .bookclubIcon(BookclubIcon.md)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .accessibilityElement(children: .ignore)
                            .accessibilityLabel(copy.clubVaultNotesOnly)
                    }

                }

                if entry.notesRestricted {
                    BookclubNotice(text: copy.clubVaultNotesRestrictedNotice, tone: .info)
                }

                if kind == .review {
                    ForEach(reviewAnnotations) { annotation in
                        ClubVaultReview(
                            text: annotation.text ?? "",
                            accent: accent,
                            viewMoreLabel: copy.bookViewMore,
                            display: reviewDisplay,
                            reportLabel: isViewer || reviewDisplay.isFull ? nil : copy.safetyReportNotesAction,
                            onReport: isViewer || reviewDisplay.isFull ? nil : { onReport(annotation) },
                            onOpen: reviewDisplay.openAction.map { open in { open(annotation) } }
                        )
                    }
                } else if entry.annotations.isEmpty {
                    // Compatibility previews may still provide only presentation text.
                    // The live annotation projection always carries IDs for reporting.
                    ForEach(Array(entry.notes.enumerated()), id: \.offset) { _, note in
                        ClubVaultNote(text: note, accent: accent)
                    }
                } else {
                    ForEach(entry.annotations.filter { !$0.isReview && !$0.notesRestricted && $0.text != nil }) { annotation in
                        let reportLabel = isViewer ? nil : copy.safetyReportNotesAction
                        let reportAction: (() -> Void)? = isViewer ? nil : { onReport(annotation) }
                        ClubVaultNote(
                            text: annotation.text ?? "",
                            accent: accent,
                            reportLabel: reportLabel,
                            onReport: reportAction
                        )
                    }
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}
