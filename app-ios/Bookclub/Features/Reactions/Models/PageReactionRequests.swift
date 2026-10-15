import Foundation

struct CreatePageReactionRequest: Encodable {
    let content: PageReactionContent
    let bookPageEnd: Int?
    let visibility: PageReactionVisibility
    let clubBookIds: [String]
    let clientMutationId: String
}

struct UpdatePageReactionRequest: Encodable {
    let content: PageReactionContent?
    let visibility: PageReactionVisibility?
    let clubBookIds: [String]?
    let clientMutationId: String
}

struct PageReactionDeleteRequest: Encodable { let clientMutationId: String }

// MARK: - Service
