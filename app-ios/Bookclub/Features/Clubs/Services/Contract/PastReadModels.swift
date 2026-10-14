import Foundation

// MARK: - Handwritten scoped facade

struct APIPastReadMember: Decodable, Hashable, Sendable {
    let membershipId: String
    let outcome: String
}

struct APIPastReadReview: Decodable, Hashable, Sendable, Identifiable {
    let clubBookId: String
    let membershipId: String
    let outcome: String
    let pendingReview: Bool
    let readingRecordId: String?
    let readOn: String?
    let pastReadAt: String
    let book: APIBook

    var id: String { "\(clubBookId):\(membershipId)" }
    var isRead: Bool { outcome == "read" }
}

struct APIPastReadReviewsPage: Decodable, Sendable {
    let page: Int
    let limit: Int
    let hasNextPage: Bool
    let reviews: [APIPastReadReview]
}
