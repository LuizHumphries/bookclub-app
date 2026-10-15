import SwiftUI

enum WhatIsNewStep: Int, CaseIterable, Identifiable {
    case intro
    case calendar
    case flame
    case backdate
    case badges
    case reviews

    var id: Int { rawValue }

    func title(copy: BookclubCopy) -> String {
        switch self {
        case .intro: return copy.changelogIntroTitle
        case .calendar: return copy.changelogCalendarTitle
        case .flame: return copy.changelogFlameTitle
        case .backdate: return copy.changelogBackdateTitle
        case .badges: return copy.changelogBadgesTitle
        case .reviews: return copy.changelogReviewsTitle
        }
    }

    func body(copy: BookclubCopy) -> String {
        switch self {
        case .intro: return copy.changelogIntroBody
        case .calendar: return copy.changelogCalendarBody
        case .flame: return copy.changelogFlameBody
        case .backdate: return copy.changelogBackdateBody
        case .badges: return copy.changelogBadgesBody
        case .reviews: return copy.changelogReviewsBody
        }
    }

    func accessibilityLabel(copy: BookclubCopy) -> String {
        "\(title(copy: copy)). \(body(copy: copy))"
    }

    /// v3 artwork is text-free and locale-neutral, so one asset per step regardless of language.
    func artworkName(language: AppLanguage) -> String {
        switch self {
        case .intro: return "bookclub-update-v3-intro"
        case .calendar: return "bookclub-update-v3-calendar"
        case .flame: return "bookclub-update-v3-flame"
        case .backdate: return "bookclub-update-v3-backdate"
        case .badges: return "bookclub-update-v3-badges"
        // No dedicated art yet: the review page borrows the opening illustration.
        case .reviews: return "bookclub-update-v3-intro"
        }
    }
}
