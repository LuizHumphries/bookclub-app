import Foundation
import SwiftUI

struct PageReactionFeedKey: Hashable {
    let start: Int
    let end: Int?

    init(start: Int, end: Int?) {
        self.start = start
        self.end = end == start ? nil : end
    }
}

/// One accordion section of lossless PageReactions. Ranges remain one immutable section
/// and whole-book rows stay last.
struct ReactionsFeedSection: Identifiable, Hashable {
    let page: Int?
    let pageEnd: Int?
    let pageRows: [APIPageReaction]

    var id: String { "\(page.map(String.init) ?? "whole")-\(pageEnd.map(String.init) ?? "single")" }
    var count: Int { pageRows.count }
    var startPage: Int { page ?? Int.max }
    var endPage: Int { pageEnd ?? page ?? Int.max }
    var newestDate: Date {
        pageRows.compactMap { APITimestamp.parse($0.createdAt) }.max() ?? .distantPast
    }

    func contains(page requestedPage: Int) -> Bool {
        guard let page else { return false }
        return page...(pageEnd ?? page) ~= requestedPage
    }
}
