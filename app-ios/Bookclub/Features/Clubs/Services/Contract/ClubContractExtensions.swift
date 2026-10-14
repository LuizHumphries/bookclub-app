import Foundation

extension APIClub {
    var typedAvailableActions: [ClubAction] {
        availableActions
    }

    func can(_ action: ClubAction) -> Bool {
        typedAvailableActions.contains(action)
    }

    /// Lifecycle authority is the intersection of the server action projection and
    /// the server state. A stale `close_club` must not remain a close button after a
    /// different device closed the Club, and an unknown state must never become a
    /// writable state by accident.
    func canLifecycle(_ action: ClubAction) -> Bool {
        switch (state, action) {
        case (.open, .close), (.closed, .reopen):
            return can(action)
        default:
            return false
        }
    }

    /// Keep the read-only rule derived from the state only. `closedAt`, role strings,
    /// and action arrays are metadata/capabilities, not a second state machine.
    var isReadOnly: Bool {
        state.isReadOnly
    }

    func replacingImage(_ image: String?) -> APIClub {
        APIClub(
            id: id,
            name: name,
            description: description,
            image: image,
            state: state,
            allowsReadingImport: allowsReadingImport,
            readingMode: readingMode,
            sharedReadingDurationDays: sharedReadingDurationDays,
            lateJoinPolicy: lateJoinPolicy,
            closedAt: closedAt,
            createdAt: createdAt,
            updatedAt: updatedAt,
            viewerMembership: viewerMembership,
            availableActions: availableActions,
            isRestricted: isRestricted
        )
    }
}

extension APIClubMembership {
    var typedAvailableActions: [MembershipAction] {
        availableActions ?? []
    }

    func can(_ action: MembershipAction) -> Bool {
        typedAvailableActions.contains(action)
    }
}

extension APIClubInvitation {
    var typedStatus: InvitationStatus { InvitationStatus(rawValue: status) }
    var typedCloseReason: InvitationCloseReason? {
        closeReason.map(InvitationCloseReason.init(rawValue:))
    }
}

extension APIClubReading {
    var isLifecycleActive: Bool { lifecycle == nil || lifecycle == "active" }
    var typedOutcome: ClubReadingOutcome? {
        outcome.map(ClubReadingOutcome.init(rawValue:))
    }
}
