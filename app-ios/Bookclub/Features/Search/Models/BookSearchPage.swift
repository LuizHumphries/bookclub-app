import Foundation
import Observation

struct BookSearchPage: Equatable, Sendable, Decodable {
    let items: [BookSearchItem]
    let page: Int
    let hasNextPage: Bool
}
