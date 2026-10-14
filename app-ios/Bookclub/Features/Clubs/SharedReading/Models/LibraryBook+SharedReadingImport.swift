import Foundation
import SwiftUI

extension LibraryBook {
    var sharedReadingImportRecords: [APIReadingRecord] {
        var seen = Set<String>()
        return ([record].compactMap { $0 } + history)
            .filter { [.reading, .paused, .completed].contains($0.status) }
            .filter { seen.insert($0.id).inserted }
            .sorted {
                (APITimestamp.parse($0.updatedAt) ?? .distantPast)
                    > (APITimestamp.parse($1.updatedAt) ?? .distantPast)
            }
    }
}
