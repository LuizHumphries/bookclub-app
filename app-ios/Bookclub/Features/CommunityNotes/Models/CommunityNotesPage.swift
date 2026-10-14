import Foundation
import Observation

struct CommunityNotesPage: Equatable, Sendable, Decodable {
    let page: Int
    let limit: Int
    let hasNextPage: Bool
    /// Every shared note for the book. Optional so an older API still decodes.
    let total: Int?
    let items: [CommunityNote]

    init(page: Int, limit: Int, hasNextPage: Bool, total: Int? = nil, items: [CommunityNote]) {
        self.page = page
        self.limit = limit
        self.hasNextPage = hasNextPage
        self.total = total
        self.items = items
    }
}
