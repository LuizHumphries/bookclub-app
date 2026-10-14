import Foundation
import Observation
import SwiftUI

/// The permanent departure confirmation. It is a custom design-system sheet rather
/// than a system alert so the distinction between Club-scoped history and the reader's
/// personal library remains readable at every Dynamic Type size.
struct ClubLeaveSheet: View {
    let clubName: String
    let copy: BookclubCopy
    let phase: ClubLeavePhase
    let failure: ClubLeaveFailure?
    let requiresExplicitResolution: Bool
    let onConfirm: () async -> Void
    let onRetry: () async -> Void
    let onCancel: () -> Void

    private var isWorking: Bool {
        phase == .leaving || phase == .convergingClubList || phase == .refreshing
    }

    private var failureMessage: String? {
        switch failure {
        case .connectivity:
            return copy.clubLeaveConnectivityFailed
        case .clubListConvergence:
            return copy.clubLeaveConvergenceRetry
        case .clubStillPresent, .notFound:
            return copy.clubLeaveStillPresent
        case .fullRefresh:
            return copy.clubLeaveRefreshFailed
        case .forbidden, .membershipNotActive:
            return copy.clubLeaveAccessChanged
        case .ownershipRequired:
            return copy.clubLeaveOwnerRequired
        case .idempotencyKeyReused:
            return copy.clubLeaveIdempotencyFailed
        case let .unknown(code):
            return copy.clubLeaveUnknownFailure(code)
        case nil:
            return nil
        }
    }

    private var actionTitle: String {
        if phase == .leaving { return copy.clubLeaveProgress }
        if phase == .convergingClubList { return copy.clubLeaveConverging }
        if phase == .refreshing { return copy.clubLeaveRefreshing }
        if failureMessage != nil { return copy.clubLeaveRetry }
        return copy.clubLeaveAction
    }

    private var retryIsAllowed: Bool {
        switch failure {
        case .connectivity, .clubListConvergence, .fullRefresh, .idempotencyKeyReused, .unknown(_):
            return true
        default:
            return false
        }
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackMd,
            bottomPadding: BookclubSpace.stackLg
        ) {
            Text(copy.clubLeaveTitle(clubName))
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)

            Text(copy.clubLeaveBody(clubName))
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            VStack(alignment: .leading, spacing: BookclubSpace.gutter) {
                ForEach(Array(copy.clubLeaveFacts(clubName).enumerated()), id: \.offset) { _, fact in
                    Label {
                        Text(fact)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurface)
                            .fixedSize(horizontal: false, vertical: true)
                    } icon: {
                        Image(systemName: "checkmark.circle")
                            .bookclubIcon(BookclubIcon.md)
                            .foregroundStyle(BookclubColor.onSurface)
                    }
                }
            }
            .accessibilityElement(children: .combine)

            if let failureMessage {
                BookclubNotice(text: failureMessage, tone: .error)
                    .accessibilityLabel(failureMessage)
            }

            Button {
                Task {
                    if retryIsAllowed {
                        await onRetry()
                    } else {
                        await onConfirm()
                    }
                }
            } label: {
                Text(actionTitle)
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(
                BookclubButtonStyle(
                    variant: .danger,
                    size: .lg,
                    isLoading: isWorking
                )
            )
            .disabled(
                isWorking
                    || phase == .accessChanged
                    || phase == .ownershipTransferRequired
                    || (failure != nil && !retryIsAllowed)
            )
            .accessibilityLabel(copy.clubLeaveAccessibility(clubName))

            Button(copy.cancelAction, action: onCancel)
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .disabled(isWorking)
        }
        .interactiveDismissDisabled(requiresExplicitResolution)
        .bookclubSheet([.medium, .large])
    }
}
