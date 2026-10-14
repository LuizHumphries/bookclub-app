import Foundation
import SwiftUI

extension APIClubBook {
    func asPastRead(at timestamp: String?) -> APIClubBook {
        APIClubBook(
            id: id,
            clubId: clubId,
            state: "past_read",
            registeredAt: registeredAt,
            archivedAt: nil,
            pastReadAt: timestamp,
            shelfGraceEndsAt: nil,
            createdAt: createdAt,
            updatedAt: timestamp ?? updatedAt,
            book: book
        )
    }
}
