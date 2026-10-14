import Foundation
import Observation
import SwiftUI

/// The invitation list deliberately keeps its status as a transport value plus a
/// forward-compatible domain case. The server, not a local clock, decides whether an
/// invitation is open and therefore revocable.
enum ClubInvitationBadgeTone: Equatable, Sendable {
    case neutral
    case primary
    case progress
    case error

    var bookclubTone: BookclubStatusBadge.Tone {
        switch self {
        case .neutral: .neutral
        case .primary: .primary
        case .progress: .progress
        case .error: .error
        }
    }
}

struct ClubInvitationStatusPresentation: Equatable, Sendable {
    let label: String
    let tone: ClubInvitationBadgeTone
    let explanation: String?

    static func make(
        status: InvitationStatus,
        copy: BookclubCopy
    ) -> ClubInvitationStatusPresentation {
        switch status {
        case .open:
            return ClubInvitationStatusPresentation(
                label: copy.clubInvitationStatusOpen,
                tone: .primary,
                explanation: nil
            )
        case .accepted:
            return ClubInvitationStatusPresentation(
                label: copy.clubInvitationStatusAccepted,
                tone: .neutral,
                explanation: copy.clubInvitationStatusAcceptedExplanation
            )
        case .revoked:
            return ClubInvitationStatusPresentation(
                label: copy.clubInvitationStatusRevoked,
                tone: .error,
                explanation: copy.clubInvitationStatusRevokedExplanation
            )
        case .capacityRejected:
            return ClubInvitationStatusPresentation(
                label: copy.clubInvitationStatusCapacityRejected,
                tone: .error,
                explanation: copy.clubInvitationStatusCapacityRejectedExplanation
            )
        case .creatorBlocked:
            return ClubInvitationStatusPresentation(
                label: copy.clubInvitationStatusCreatorBlocked,
                tone: .error,
                explanation: copy.clubInvitationStatusCreatorBlockedExplanation
            )
        case .expired:
            return ClubInvitationStatusPresentation(
                label: copy.clubInvitationStatusExpired,
                tone: .error,
                explanation: copy.clubInvitationStatusExpiredExplanation
            )
        case .unknown:
            return ClubInvitationStatusPresentation(
                label: copy.clubInvitationStatusUnavailable,
                tone: .neutral,
                explanation: nil
            )
        }
    }
}

extension APIClubInvitation {
    var createdDate: Date? { APITimestamp.parse(createdAt) }
    var expiryDate: Date? { APITimestamp.parse(expiresAt) }

    /// The contract does not promise response ordering. Invalid timestamps sort behind
    /// valid ones, and equal/invalid dates use the stable invitation id as a tie-breaker.
    static func newestFirst(_ invitations: [APIClubInvitation]) -> [APIClubInvitation] {
        let sorted = invitations.sorted { left, right in
            let leftDate = left.createdDate ?? .distantPast
            let rightDate = right.createdDate ?? .distantPast
            if leftDate != rightDate { return leftDate > rightDate }
            return left.id > right.id
        }
        var seenIDs = Set<String>()
        return sorted.filter { seenIDs.insert($0.id).inserted }
    }

    func localizedCreatedDate(copy: BookclubCopy) -> String {
        Self.localizedDate(createdDate, copy: copy)
    }

    func localizedExpiryDate(copy: BookclubCopy) -> String {
        Self.localizedDate(expiryDate, copy: copy)
    }

    private static func localizedDate(_ date: Date?, copy: BookclubCopy) -> String {
        guard let date else { return copy.clubInvitationDateUnavailable }
        let formatter = DateFormatter()
        formatter.locale = copy.language.locale
        formatter.dateStyle = .medium
        formatter.timeStyle = .none
        return formatter.string(from: date)
    }
}

// MARK: - Coordinator
