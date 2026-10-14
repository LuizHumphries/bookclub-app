import Foundation
import Observation
import SwiftUI

struct ClubCloseSheet: View {
    let clubName: String
    let copy: BookclubCopy
    let phase: ClubLifecyclePhase
    let failure: ClubLifecycleFailure?
    let onConfirm: () async -> Void
    let onRetry: () async -> Void
    let onCancel: () -> Void

    private var isWorking: Bool {
        phase == .closing || phase == .refreshing
    }

    private var failureMessage: String? {
        guard phase == .retryableFailure || phase == .deterministicFailure else {
            return nil
        }

        switch failure {
        case .connectivity:
            return copy.clubLifecycleConnectivityFailed
        case .refresh:
            return copy.clubLifecycleRefreshFailed
        case .idempotencyKeyReused, .unknown, .forbidden, .notFound, .conflict:
            return copy.clubLifecycleFailed
        case nil:
            return copy.clubLifecycleFailed
        }
    }

    private var confirmTitle: String {
        if isWorking {
            return phase == .closing ? copy.clubLifecycleClosing : copy.clubLifecycleRefreshing
        }
        if failureMessage != nil { return copy.clubLifecycleRetry }
        return copy.clubCloseAction
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackMd,
            bottomPadding: BookclubSpace.stackLg
        ) {
            Text(copy.clubCloseTitle(clubName))
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)

            Text(copy.clubCloseBody(clubName))
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            if let failureMessage {
                BookclubNotice(text: failureMessage, isError: true)
                    .accessibilityLabel(failureMessage)
            }

            Button {
                Task {
                    if failureMessage == nil {
                        await onConfirm()
                    } else {
                        await onRetry()
                    }
                }
            } label: {
                HStack(spacing: BookclubSpace.stackSm) {
                    if isWorking {
                        ProgressView()
                            .tint(BookclubColor.onErrorContainer)
                            .accessibilityLabel(copy.clubLifecycleClosing)
                    }
                    Text(confirmTitle)
                }
                .frame(maxWidth: .infinity)
            }
            .buttonStyle(BookclubButtonStyle(variant: .danger, size: .lg))
            .disabled(isWorking)
            .accessibilityLabel(confirmTitle)

            Button(copy.cancelAction, action: onCancel)
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .disabled(isWorking)
        }
        .interactiveDismissDisabled(isWorking)
        .bookclubSheet([.medium])
    }
}
