import Foundation
import Observation

extension PushSettingsModel {
    /// Persists the changelog sequence only after the reader taps the final modal action.
    /// The modal stays open and its CTA remains disabled while this request is in flight.
    func acknowledgeChangelog(language: AppLanguage) {
        guard changelogPresentationPending,
              !isChangelogAcknowledging,
              let settings = engagementSettings,
              settings.lastPresentedChangelogSequence < ChangelogPresentation.currentSequence,
              let accountID = authService.currentUser?.id else { return }
        let expectedGeneration = authService.sessionGeneration
        changelogErrorMessage = nil
        isChangelogAcknowledging = true
        Task {
            do {
                let saved = try await engagementService.updateChangelogSequence(
                    ChangelogPresentation.currentSequence
                )
                guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
                engagementSettings = saved
                changelogPresentationState.acknowledged()
                changelogPresentationPending = false
                isChangelogAcknowledging = false
            } catch is CancellationError {
                isChangelogAcknowledging = false
                return
            } catch {
                guard isCurrent(accountID: accountID, generation: expectedGeneration) else { return }
                // Keep the modal pending and recoverable. The request boundary is the
                // final CTA, so a failed write must never silently consume the release.
                isChangelogAcknowledging = false
                changelogErrorMessage = BookclubCopy(language: language).changelogUpdateFailed
                changelogPresentationState.retry()
                changelogPresentationPending = true
            }
        }
    }
}
