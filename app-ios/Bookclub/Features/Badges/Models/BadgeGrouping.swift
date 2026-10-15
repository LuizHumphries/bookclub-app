import Foundation

extension BadgeFamily {
    var canonicalized: BadgeFamily {
        switch self {
        case let .unknown(value): BadgeFamily(rawValue: value)
        default: self
        }
    }

    var displayOrder: Int {
        switch self {
        case .firstEvents: 0
        case .specials: 1
        case .libraryMilestones: 2
        case .readingMilestones: 3
        case .duration: 4
        case .streakMilestones: 5
        case .unknown: 6
        }
    }
}

extension BadgesResponse {
    /// Groups aliases into one family while retaining item order within each family.
    /// Canonical families render first in product order; unknown families remain visible
    /// afterward in the order they first appear.
    var groupedItems: [(family: BadgeFamily, items: [BadgeDefinition])] {
        var groups: [(BadgeFamily, [BadgeDefinition])] = []
        for item in items {
            let family = item.family.canonicalized
            if let index = groups.firstIndex(where: { $0.0 == family }) {
                groups[index].1.append(item)
            } else {
                groups.append((family, [item]))
            }
        }
        return groups.enumerated()
            .sorted {
                if $0.element.0.displayOrder != $1.element.0.displayOrder {
                    return $0.element.0.displayOrder < $1.element.0.displayOrder
                }
                return $0.offset < $1.offset
            }
            .map { (family: $0.element.0, items: $0.element.1) }
    }
}
