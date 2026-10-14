import Foundation

extension UserBookService {
    func listAnnotations(userBookId: String, pageLimit: Int = 1_000) async throws -> [APIUserBookAnnotation] {
        try await allPages(
            path: "v1/user-books/\(userBookId)/annotations",
            pageLimit: pageLimit
        )
    }

    // MARK: Progress history

    /// Creates a text annotation. New notes are visible in every currently
    /// eligible Club for this book unless the caller chooses another audience.
    func createAnnotation(
        userBookId: String,
        kind: UserBookAnnotationKind = .note,
        text: String? = nil,
        reaction: String? = nil,
        mutationID: String,
        audience: UserBookAnnotationAudience = .allClubs,
        page: Int? = nil,
        readingRecordID: String? = nil,
        sharedWithCommunity: Bool? = nil
    ) async throws -> APIUserBookAnnotation {
        guard audience.isValid else {
            throw UserBookAnnotationServiceError.invalidAudience
        }
        let trimmedText = text?.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmedText?.isEmpty == false || (kind == .note && reaction != nil) else {
            throw UserBookAnnotationServiceError.invalidContent
        }
        guard (trimmedText?.unicodeScalars.count ?? 0) <= kind.characterLimit else {
            throw UserBookAnnotationServiceError.invalidContent
        }
        // Mirrors the server rule so a private note never even asks to be shared.
        if sharedWithCommunity == true, audience.visibility == .private {
            throw UserBookAnnotationServiceError.invalidAudience
        }
        return try await client.post(
            path: "v1/user-books/\(userBookId)/annotations",
            body: CreateAnnotationRequest(
                kind: kind,
                text: trimmedText,
                reaction: reaction,
                visibility: audience.visibility.rawValue,
                clubBookIds: audience.clubBookIDs,
                page: page,
                readingRecordId: readingRecordID,
                sharedWithCommunity: sharedWithCommunity,
                clientMutationId: mutationID
            ),
            response: APIUserBookAnnotation.self,
            authenticated: true
        ).value
    }

    func createReaction(
        userBookId: String,
        reaction: String,
        page: Int? = nil,
        readingRecordID: String? = nil,
        commentary: String? = nil,
        audience: UserBookAnnotationAudience = .private,
        mutationID: String
    ) async throws -> APIUserBookAnnotation {
        try await createAnnotation(
            userBookId: userBookId,
            text: commentary,
            reaction: reaction,
            mutationID: mutationID,
            audience: audience,
            page: page,
            readingRecordID: readingRecordID
        )
    }

    /// Compatibility seam for callers that intentionally create a private note.
    func createPrivateAnnotation(
        userBookId: String,
        text: String,
        mutationID: String
    ) async throws -> APIUserBookAnnotation {
        try await createAnnotation(
            userBookId: userBookId,
            text: text,
            mutationID: mutationID,
            audience: .private
        )
    }

    func updateAnnotation(
        userBookId: String,
        annotationID: String,
        text: String,
        mutationID: String,
        audience: UserBookAnnotationAudience? = nil
    ) async throws -> APIUserBookAnnotation {
        try await updateAnnotation(
            userBookId: userBookId,
            annotationID: annotationID,
            text: .value(text),
            reaction: .omit,
            mutationID: mutationID,
            audience: audience
        )
    }

    /// PATCHes only the fields the caller owns. In particular, reaction-only changes
    /// leave text omitted, while removing a reaction sends an explicit JSON null.
    func updateAnnotation(
        userBookId: String,
        annotationID: String,
        text: AnnotationPatch<String> = .omit,
        reaction: AnnotationPatch<String> = .omit,
        mutationID: String,
        audience: UserBookAnnotationAudience? = nil,
        sharedWithCommunity: Bool? = nil
    ) async throws -> APIUserBookAnnotation {
        if let audience, !audience.isValid {
            throw UserBookAnnotationServiceError.invalidAudience
        }
        if sharedWithCommunity == true, audience?.visibility == .private {
            throw UserBookAnnotationServiceError.invalidAudience
        }
        return try await client.patch(
            path: "v1/user-books/\(userBookId)/annotations/\(annotationID)",
            body: UpdateAnnotationRequest(
                text: text,
                reaction: reaction,
                visibility: audience?.visibility.rawValue,
                clubBookIds: audience?.clubBookIDs,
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
