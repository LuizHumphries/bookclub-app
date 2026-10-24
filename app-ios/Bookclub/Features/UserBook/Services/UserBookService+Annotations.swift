import Foundation

extension UserBookService {
    func listAnnotations(userBookId: String, pageLimit: Int = 1_000) async throws -> [APIUserBookAnnotation] {
        try await allPages(
            path: "v1/user-books/\(userBookId)/annotations",
            pageLimit: pageLimit
        )
    }

    /// Creates the reader's one Review of a book. It is visible in every eligible Club;
    /// `sharedWithCommunity` only decides whether the same text also shows anonymously.
    func createAnnotation(
        userBookId: String,
        text: String,
        mutationID: String,
        sharedWithCommunity: Bool = false
    ) async throws -> APIUserBookAnnotation {
        let trimmedText = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmedText.isEmpty, trimmedText.unicodeScalars.count <= UserBookAnnotationKind.reviewLimit else {
            throw UserBookAnnotationServiceError.invalidContent
        }
        return try await client.post(
            path: "v1/user-books/\(userBookId)/annotations",
            body: CreateAnnotationRequest(
                kind: .review,
                text: trimmedText,
                visibility: UserBookAnnotationVisibility.allClubs.rawValue,
                clubBookIds: [],
                sharedWithCommunity: sharedWithCommunity ? true : nil,
                clientMutationId: mutationID
            ),
            response: APIUserBookAnnotation.self,
            authenticated: true
        ).value
    }

    func updateAnnotation(
        userBookId: String,
        annotationID: String,
        text: String? = nil,
        sharedWithCommunity: Bool? = nil,
        mutationID: String
    ) async throws -> APIUserBookAnnotation {
        try await client.patch(
            path: "v1/user-books/\(userBookId)/annotations/\(annotationID)",
            body: UpdateAnnotationRequest(
                text: text,
                sharedWithCommunity: sharedWithCommunity,
                clientMutationId: mutationID
            ),
            response: APIUserBookAnnotation.self,
            authenticated: true
        ).value
    }

    func deleteAnnotation(userBookId: String, annotationID: String, mutationID: String) async throws {
        try await client.delete(
            path: "v1/user-books/\(userBookId)/annotations/\(annotationID)",
            body: MutationRequest(clientMutationId: mutationID),
            authenticated: true
        )
    }
}
