import SwiftUI

struct HomeClubReopenSheet: View {
    let club: ClubSummary
    let copy: BookclubCopy
    let onReopen: (String, String) async throws -> Void

    @Environment(\.dismiss) private var dismiss

    @State private var isWorking = false
    @State private var errorMessage: String?
    @State private var mutationID: String?

    private var actionTitle: String {
        if isWorking { return copy.clubLifecycleReopening }
        if errorMessage != nil { return copy.clubLifecycleRetry }
        return copy.clubReopenAction
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackMd,
            bottomPadding: BookclubSpace.stackLg
        ) {
            Text(copy.clubReopenTitle(club.visibleName(restrictedFallback: copy.clubRestrictedFallback)))
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)

            Text(copy.clubReopenBody(club.visibleName(restrictedFallback: copy.clubRestrictedFallback)))
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            if let errorMessage {
                BookclubNotice(text: errorMessage, isError: true)
                    .accessibilityLabel(errorMessage)
            }

            Button {
                Task { await reopen() }
            } label: {
                Text(actionTitle)
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(
                BookclubButtonStyle(
                    variant: .solid,
                    size: .lg,
                    isLoading: isWorking
                )
            )
            .disabled(isWorking || !club.canReopen)
            .accessibilityLabel(actionTitle)

            Button(copy.cancelAction) {
                dismiss()
            }
            .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            .disabled(isWorking)
        }
        .interactiveDismissDisabled(isWorking)
        .bookclubSheet([.medium])
    }

    private func reopen() async {
        guard !isWorking, club.canReopen else { return }

        let currentMutationID = mutationID ?? UUID().uuidString
        mutationID = currentMutationID
        errorMessage = nil
        isWorking = true
        defer { isWorking = false }

        do {
            try await onReopen(club.id, currentMutationID)
            dismiss()
        } catch is CancellationError {
            mutationID = nil
        } catch {
            if isConnectivity(error) {
                errorMessage = copy.clubLifecycleConnectivityFailed
            } else {
                mutationID = nil
                errorMessage = copy.clubLifecycleFailed
            }
        }
    }

    private func isConnectivity(_ error: Error) -> Bool {
        if let apiError = error as? APIClientError,
           case .transport = apiError {
            return true
        }
        return error is URLError
    }
}
