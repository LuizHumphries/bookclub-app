import Foundation

/// The feature started life alongside the legacy annotation transport. Keep these names as
/// explicit aliases while the existing screens migrate: the owner and public projections have
/// different server fields, but their shared identity/content fields are intentionally lossless.
typealias APIUserBookPageReaction = APIPageReaction

typealias APIClubBookPageReaction = APIPageReaction

typealias PageReactionContentInput = PageReactionContent

/// Text, the single emoji and the one limit they share.
enum PageReactionLimit {
    /// Total characters of a reaction: the text plus the emoji.
    static let characters = 200

    /// Characters a draft occupies. Counted as Swift characters so a composed emoji is one.
    static func count(text: String, emoji: String?) -> Int {
        text.count + (emoji?.count ?? 0)
    }

    /// Trims `value` so the draft, with its emoji, stays within the limit.
    static func limitedText(_ value: String, emoji: String?) -> String {
        let allowed = max(characters - (emoji?.count ?? 0), 0)
        return value.count <= allowed ? value : String(value.prefix(allowed))
    }

    static func isSingleEmoji(_ value: String) -> Bool {
        guard value.count == 1, let character = value.first else { return false }
        let scalars = character.unicodeScalars
        guard scalars.contains(where: { $0.properties.isEmoji }) else { return false }
        return scalars.count > 1 || scalars.first?.properties.isEmojiPresentation == true
    }
}

private func isValidPageReactionContent(_ content: PageReactionContent) -> Bool {
    switch content {
    case let .text(value, emoji):
        guard !value.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { return false }
        if let emoji, !PageReactionLimit.isSingleEmoji(emoji) { return false }
        return PageReactionLimit.count(text: value, emoji: emoji) <= PageReactionLimit.characters
    case let .emoji(value):
        return PageReactionLimit.isSingleEmoji(value)
    }
}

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
    guard isValidPageReactionContent(content) else {
        throw UserBookAnnotationServiceError.invalidContent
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
    if let content, !isValidPageReactionContent(content) {
        throw UserBookAnnotationServiceError.invalidContent
    }
}
