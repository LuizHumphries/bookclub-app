import SwiftUI

/// How a review is laid out: clamped on the club page, a short tappable preview in the
/// View more list, or the whole text in the detail sheet the preview opens.
enum ClubReviewDisplay {
    case inline
    case preview(open: (APIClubBookAnnotation) -> Void)
    case full(annotationID: String)
}

extension ClubReviewDisplay {
    var isFull: Bool { if case .full = self { true } else { false } }
    var openAction: ((APIClubBookAnnotation) -> Void)? {
        if case .preview(let open) = self { open } else { nil }
    }
}

struct OpenedClubReview: Identifiable {
    let entry: APIClubBookShared
    let annotationID: String
    var id: String { annotationID }
}
