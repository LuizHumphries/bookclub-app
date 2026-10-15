import Foundation
import Observation
import SwiftUI

struct ClubInvitationRevokeSheet: View {
    let invitation: APIClubInvitation
    let copy: BookclubCopy
    let isWorking: Bool
    let failure: ClubInvitationRevokeFailure?
    let onConfirm: () async -> Void
    let onCancel: () -> Void

    private var createdDate: String {
        invitation.localizedCreatedDate(copy: copy)
    }

    private var failureMessage: String? {
        switch failure {
        case nil: return nil
        case .forbidden: return copy.clubInvitationsLostAccess
        case .notFound: return copy.clubInvitationNoLongerAvailable
        case .expired: return copy.clubInvitationExpiredNotice
        case .alreadyRevoked: return copy.clubInvitationAlreadyRevokedNotice
        case .alreadyAccepted: return copy.clubInvitationAlreadyAcceptedNotice
        case .conflict: return copy.clubInvitationConflictNotice
        case .idempotency: return copy.clubInvitationIdempotencyFailed
        case .connectivity, .unexpected: return copy.clubInvitationRevokeFailed
        }
    }

    private var confirmLabel: String {
        failure == nil ? copy.clubInvitationRevokeConfirm : copy.clubInvitationRetry
    }

    private var canRetry: Bool {
        switch failure {
        case nil, .connectivity, .unexpected: true
        case .forbidden, .notFound, .expired, .alreadyRevoked, .alreadyAccepted, .conflict, .idempotency: false
        }
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackMd,
            bottomPadding: BookclubSpace.stackLg
        ) {
            Text(copy.clubInvitationRevokeTitle(createdDate))
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)

            Text(copy.clubInvitationRevokeBody)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            if let failureMessage {
                BookclubNotice(text: failureMessage, isError: true)
            }

            if canRetry {
                Button {
                    Task { await onConfirm() }
                } label: {
                    Text(confirmLabel)
                    .frame(maxWidth: .infinity)
                }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .danger,
                        size: .lg,
                        isLoading: isWorking
                    )
                )
                .disabled(isWorking)
            }

            Button(canRetry ? copy.cancelAction : copy.backAction, action: onCancel)
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .disabled(isWorking)
        }
        .interactiveDismissDisabled(isWorking)
    }
}
