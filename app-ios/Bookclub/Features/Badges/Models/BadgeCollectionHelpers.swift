import Foundation

extension Array where Element == BadgeDefinition {
    var groupedByFamily: [(family: BadgeFamily, items: [BadgeDefinition])] {
        var groups: [(BadgeFamily, [BadgeDefinition])] = []
        for item in self {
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

extension Array {
    func chunked(into size: Int) -> [[Element]] {
        guard size > 0 else { return [] }
        return stride(from: 0, to: count, by: size).map { Array(self[$0..<Swift.min($0 + size, count)]) }
    }
}
