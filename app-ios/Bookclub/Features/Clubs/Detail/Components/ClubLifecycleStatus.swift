import SwiftUI

/// What the club's lifecycle is doing right now: a stale-detail refresh error, a
/// reopen or refresh in progress, or a failure with its retry. Draws nothing while
/// the club is idle.
struct ClubLifecycleStatus: View {
    let copy: BookclubCopy
    /// The detail refresh failed but a previous snapshot is still drawn.
    let loadError: String?
    let phase: ClubLifecyclePhase
    let failure: ClubLifecycleFailure?
    let isWorking: Bool
    let onRefreshDetail: () -> Void
    let onRetry: () -> Void

    var body: some View {
        if let loadError {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(text: loadError, tone: .error)
                    .accessibilityLabel(loadError)
                Button(copy.clubLifecycleRefresh) {
                    onRefreshDetail()
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            }
        }

        switch phase {
        case .reopening:
            BookclubNotice(
                text: copy.clubLifecycleReopening,
                tone: .info,
                leading: .progress
            )
                .accessibilityLabel(copy.clubLifecycleReopening)
        case .refreshing:
            BookclubNotice(
                text: copy.clubLifecycleRefreshing,
                tone: .info,
                leading: .progress
            )
                .accessibilityLabel(copy.clubLifecycleRefreshing)
        case .retryableFailure where failure == .connectivity:
            retryNotice(copy.clubLifecycleConnectivityFailed, retryLabel: copy.clubLifecycleRetry)
        case .retryableFailure where failure == .refresh:
            retryNotice(copy.clubLifecycleRefreshFailed, retryLabel: copy.clubLifecycleRefresh)
        case .accessChanged:
            BookclubNotice(text: copy.clubLifecycleAccessChanged, tone: .error)
                .accessibilityLabel(copy.clubLifecycleAccessChanged)
        case .deterministicFailure:
            retryNotice(copy.clubLifecycleFailed, retryLabel: copy.clubLifecycleRetry)
        default:
            EmptyView()
        }
    }

    private func retryNotice(_ message: String, retryLabel: String) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubNotice(text: message, tone: .error)
                .accessibilityLabel(message)
            Button(retryLabel) {
                onRetry()
            }
            .buttonStyle(
                BookclubButtonStyle(
                    variant: .text,
                    size: .md,
                    isLoading: isWorking
                )
            )
        }
    }
}
