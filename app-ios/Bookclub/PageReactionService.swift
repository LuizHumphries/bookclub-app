import Foundation

// MARK: - PageReaction transport facade

/// The feature started life alongside the legacy annotation transport. Keep these names as
/// explicit aliases while the existing screens migrate: the owner and public projections have
/// different server fields, but their shared identity/content fields are intentionally lossless.
typealias APIUserBookPageReaction = APIPageReaction
typealias APIClubBookPageReaction = APIPageReaction
typealias PageReactionContentInput = PageReactionContent

/// Shared request validation keeps owner and ClubBook mutations subject to the same limits before
/// they reach the server. The service never replaces an unknown content kind with a preset.
func validatePageReactionInput(
    page: Int,
    pageEnd: Int?,
    content: PageReactionContentInput,
    visibility: PageReactionVisibility,
    clubBookIDs: [String]
) throws {
    guard page > 0, pageEnd.map({ $0 >= page && $0 > 0 }) ?? true else {
        throw UserBookAnnotationServiceError.invalidContent
    }
    if visibility == .club && clubBookIDs.isEmpty {
        throw UserBookAnnotationServiceError.invalidAudience
    }
    if visibility != .club && !clubBookIDs.isEmpty {
        throw UserBookAnnotationServiceError.invalidAudience
    }
    switch content {
    case let .text(value):
        guard !value.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty,
              value.unicodeScalars.count <= 280 else {
            throw UserBookAnnotationServiceError.invalidContent
        }
    case let .emoji(value):
        guard value.count == 1,
              value.unicodeScalars.contains(where: {
                  $0.properties.isEmojiPresentation || $0.value == 0xFE0F
              }) else {
            throw UserBookAnnotationServiceError.invalidContent
        }
    case let .image(dataURL, altText, caption), let .gif(dataURL, altText, caption):
        guard !altText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty,
              altText.unicodeScalars.count <= 300,
              caption.map({
                  !$0.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
                      && $0.unicodeScalars.count <= 280
              }) ?? true,
              let comma = dataURL.firstIndex(of: ","),
              dataURL[..<comma].contains(";base64"),
              let mime = dataURL.split(separator: ":", maxSplits: 1).last?
                  .split(separator: ";", maxSplits: 1).first.map(String.init),
              ["image/jpeg", "image/png", "image/webp", "image/gif"].contains(mime) else {
            throw UserBookAnnotationServiceError.invalidContent
        }

        guard let data = Data(base64Encoded: String(dataURL[dataURL.index(after: comma)...])),
              data.count > 0, data.count <= 1_000_000 else {
            throw UserBookAnnotationServiceError.invalidContent
        }
        if case .gif = content, mime != "image/gif" {
            throw UserBookAnnotationServiceError.invalidContent
        }
    }
}

/// A PATCH may leave content or audience fields untouched. Validate each supplied field while
/// retaining the server's existing value for omitted fields.
func validatePageReactionPatch(
    content: PageReactionContentInput?,
    visibility: PageReactionVisibility?,
    clubBookIDs: [String]?
) throws {
    if let visibility {
        if visibility == .club {
            if let clubBookIDs, clubBookIDs.isEmpty {
                throw UserBookAnnotationServiceError.invalidAudience
            }
        } else if let clubBookIDs, !clubBookIDs.isEmpty {
            throw UserBookAnnotationServiceError.invalidAudience
        }
    }
    if let content {
        switch content {
        case let .text(value):
            guard !value.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty,
                  value.unicodeScalars.count <= 280 else {
                throw UserBookAnnotationServiceError.invalidContent
            }
        case let .emoji(value):
            guard value.count == 1,
                  value.unicodeScalars.contains(where: {
                      $0.properties.isEmojiPresentation || $0.value == 0xFE0F
                  }) else {
                throw UserBookAnnotationServiceError.invalidContent
            }
        case let .image(dataURL, altText, caption), let .gif(dataURL, altText, caption):
            try validatePageReactionInput(
                page: 1,
                pageEnd: nil,
                content: content,
                visibility: .private,
                clubBookIDs: []
            )
            // The call above validates the media union; keep these bindings explicit so a future
            // content case cannot accidentally bypass the input limits.
            _ = (dataURL, altText, caption)
        }
    }
}
