import Foundation

enum SafetyReportReason: String, CaseIterable, Codable, Hashable, Sendable {
    case harassment
    case hate
    case sexualContent = "sexual_content"
    case threats
    case privacy
    case spam
    case other
}

enum SafetyReportTarget: Encodable, Hashable, Sendable {
    case sharedNote(clubID: String, clubBookID: String, membershipID: String, annotationID: String)
    case pageReaction(clubID: String, clubBookID: String, membershipID: String, reactionID: String)
    case memberProfile(clubID: String, membershipID: String)
    case clubDetails(clubID: String)
    /// A community note is addressed by book and opaque note id only; the author is never
    /// part of the request, so reporting cannot reveal who wrote it.
    case communityNote(bookID: String, noteID: String)

    private enum CodingKeys: String, CodingKey {
        case type, clubId, clubBookId, membershipId, annotationId, reactionId, bookId, noteId
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        switch self {
        case let .sharedNote(clubID, clubBookID, membershipID, annotationID):
            try container.encode("shared_note", forKey: .type)
            try container.encode(clubID, forKey: .clubId)
            try container.encode(clubBookID, forKey: .clubBookId)
            try container.encode(membershipID, forKey: .membershipId)
            try container.encode(annotationID, forKey: .annotationId)
        case let .pageReaction(clubID, clubBookID, membershipID, reactionID):
            try container.encode("page_reaction", forKey: .type)
            try container.encode(clubID, forKey: .clubId)
            try container.encode(clubBookID, forKey: .clubBookId)
            try container.encode(membershipID, forKey: .membershipId)
            try container.encode(reactionID, forKey: .reactionId)
        case let .memberProfile(clubID, membershipID):
            try container.encode("member_profile", forKey: .type)
            try container.encode(clubID, forKey: .clubId)
            try container.encode(membershipID, forKey: .membershipId)
        case let .clubDetails(clubID):
            try container.encode("club_details", forKey: .type)
            try container.encode(clubID, forKey: .clubId)
        case let .communityNote(bookID, noteID):
            try container.encode("community_note", forKey: .type)
            try container.encode(bookID, forKey: .bookId)
            try container.encode(noteID, forKey: .noteId)
        }
    }
}

struct SafetyReportSubmission: Equatable, Sendable {
    let target: SafetyReportTarget
    let reason: SafetyReportReason
    let explanation: String?
    let clientMutationID: String
}

/// Owns the report draft and its idempotency identity independently of the SwiftUI sheet.
/// Connectivity retries replay the same submission; editing a failed draft starts a new intent.
struct SafetyReportDraft: Equatable, Sendable {
    enum Phase: Equatable, Sendable {
        case editing
        case submitting
        case failed
        case sent
        case cancelled
    }

    let target: SafetyReportTarget
    private(set) var reason: SafetyReportReason?
    private(set) var explanation: String
    private(set) var clientMutationID: String
    private(set) var phase: Phase = .editing

    init(
        target: SafetyReportTarget,
        reason: SafetyReportReason? = nil,
        explanation: String = "",
        clientMutationID: String = UUID().uuidString
    ) {
        self.target = target
        self.reason = reason
        self.explanation = String(explanation.prefix(1000))
        self.clientMutationID = clientMutationID
    }

    mutating func setReason(_ value: SafetyReportReason?) {
        guard phase == .editing || phase == .failed else { return }
        reason = value
        resetAfterPayloadEdit()
    }

    mutating func setExplanation(_ value: String) {
        guard phase == .editing || phase == .failed else { return }
        explanation = String(value.prefix(1000))
        resetAfterPayloadEdit()
    }

    mutating func beginSubmission() -> SafetyReportSubmission? {
        guard phase == .editing, let reason else { return nil }
        phase = .submitting
        return submission(reason: reason)
    }

    mutating func retry() -> SafetyReportSubmission? {
        guard phase == .failed, let reason else { return nil }
        phase = .submitting
        return submission(reason: reason)
    }

    mutating func markSent() {
        guard phase == .submitting else { return }
        phase = .sent
    }

    mutating func markFailed() {
        guard phase == .submitting else { return }
        phase = .failed
    }

    mutating func markCancelled() {
        guard phase == .submitting else { return }
        // A cancelled network attempt may have reached the server. Keep its
        // idempotency identity retryable instead of silently reusing it for edits.
        phase = .failed
    }

    @discardableResult
    mutating func cancel() -> Bool {
        guard phase != .submitting else { return false }
        phase = .cancelled
        return true
    }

    private func submission(reason: SafetyReportReason) -> SafetyReportSubmission {
        let normalizedExplanation = explanation.trimmingCharacters(in: .whitespacesAndNewlines)
        return SafetyReportSubmission(
            target: target,
            reason: reason,
            explanation: normalizedExplanation.isEmpty
                ? nil
                : normalizedExplanation,
            clientMutationID: clientMutationID
        )
    }

    private mutating func resetAfterPayloadEdit() {
        guard phase == .failed else { return }
        clientMutationID = UUID().uuidString
        phase = .editing
    }
}

struct SafetyReportRequest: Encodable {
    let target: SafetyReportTarget
    let reason: SafetyReportReason
    let explanation: String?
    let clientMutationId: String
}

struct APISafetyReportReceipt: Decodable, Hashable, Sendable {
    let reportID: String
    let status: String
    let submittedAt: String
    let closedAt: String?
    let expiresAt: String

    private enum CodingKeys: String, CodingKey {
        case reportID = "reportId", status, submittedAt, closedAt, expiresAt
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        reportID = try c.decode(String.self, forKey: .reportID)
        status = try c.decode(String.self, forKey: .status)
        submittedAt = try c.decode(String.self, forKey: .submittedAt)
        closedAt = try c.decode(String?.self, forKey: .closedAt)
        expiresAt = try c.decode(String.self, forKey: .expiresAt)
    }
}
