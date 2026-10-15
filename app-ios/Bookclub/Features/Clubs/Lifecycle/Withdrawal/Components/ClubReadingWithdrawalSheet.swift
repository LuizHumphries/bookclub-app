import Foundation
import Observation
import SwiftUI

struct ClubReadingWithdrawalSheet: View {
    let bookTitle: String
    let clubName: String
    let copy: BookclubCopy
    let phase: ClubReadingWithdrawalPhase
    let failure: ClubReadingWithdrawalFailure?
    let retryTarget: ClubReadingWithdrawalRetryTarget
    let requiresExplicitResolution: Bool
    let onConfirm: () async -> Void
    let onRetry: () async -> Void
    let onCancel: () -> Void

    private var isWorking: Bool {
        phase == .withdrawing || phase == .refreshing
    }

    private var failureMessage: String? {
        switch failure {
        case .connectivity:
            return copy.clubRemoveReadingConnectivityFailed
        case .refresh:
            return copy.clubRemoveReadingRefreshFailed
        case .notActive:
            return copy.clubRemoveReadingNotActive
        case .notFound:
            return copy.clubRemoveReadingNotFound
        case .clubClosed:
            return copy.clubRemoveReadingClubClosed
        case .membershipNotActive:
            return copy.clubRemoveReadingMembershipInactive
        case .forbidden:
            return copy.clubRemoveReadingForbidden
        case .idempotencyKeyReused:
            return copy.clubRemoveReadingIdempotencyFailed
        case .unknown:
            return copy.clubRemoveReadingUnknown
        case nil:
            return nil
        }
    }

    private var primaryTitle: String {
        switch phase {
        case .withdrawing:
            return copy.clubRemoveReadingInProgress
        case .refreshing:
            return copy.clubRemoveReadingRefreshing
        case .retryableFailure where retryTarget == .mutation:
            return copy.clubRemoveReadingRetry
        case .retryableFailure where retryTarget == .refresh:
            return copy.clubRemoveReadingRefresh
        default:
            return copy.clubRemoveReadingConfirm
        }
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackMd,
            bottomPadding: BookclubSpace.stackLg
        ) {
            Text(copy.clubRemoveReadingTitle(bookTitle, clubName))
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)

            Text(copy.clubRemoveReadingBody(bookTitle, clubName))
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                ForEach(Array(copy.clubRemoveReadingFacts(bookTitle, clubName).enumerated()), id: \.offset) { _, fact in
                    Text(fact)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }

            if let failureMessage {
                BookclubNotice(text: failureMessage, tone: .error)
                    .accessibilityLabel(failureMessage)
            }

            if phase != .deterministicFailure {
                Button {
                    Task {
                        if retryTarget == .none {
                            await onConfirm()
                        } else {
                            await onRetry()
                        }
                    }
                } label: {
                    Text(primaryTitle)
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
                .accessibilityLabel(primaryTitle)
            }

            Button(copy.cancelAction, action: onCancel)
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .disabled(isWorking)
        }
        .interactiveDismissDisabled(requiresExplicitResolution)
        .bookclubSheet([.medium, .large])
    }
}
