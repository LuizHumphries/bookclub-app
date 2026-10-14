import Foundation
import Observation
import SwiftUI

/// The dedicated ownership-transfer surface. It deliberately renders only the
/// coordinator's server-backed candidates and never infers eligibility from role or
/// state; the preview is the authority for the confirm action.
struct ClubOwnershipTransferView: View {
    @Bindable private var coordinator: ClubOwnershipTransferCoordinator
    let copy: BookclubCopy

    @Environment(\.dismiss) private var dismiss
    @State private var isShowingConfirmation = false
    @AccessibilityFocusState private var focusedContent: FocusTarget?

    private enum FocusTarget: Hashable {
        case status
    }

    private func displayName(for candidate: OwnershipTransferCandidate) -> String {
        guard let user = candidate.user else { return copy.clubMemberFallback }
        return user.isRestricted ? copy.clubMemberRestrictedFallback : (user.name ?? copy.clubMemberFallback)
    }

    init(
        coordinator: ClubOwnershipTransferCoordinator,
        copy: BookclubCopy
    ) {
        _coordinator = Bindable(wrappedValue: coordinator)
        self.copy = copy
    }

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
            header
            candidateList
            stateContent

            Button(copy.clubTransferCancel) {
                _ = coordinator.dismiss()
            }
            .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            .disabled(!coordinator.canDismiss)
        }
        .interactiveDismissDisabled(!coordinator.canDismiss)
        .bookclubSheet([.medium, .large])
        .sheet(
            isPresented: $isShowingConfirmation,
            onDismiss: {
                _ = coordinator.cancelConfirmation()
            }
        ) {
            confirmationSheet
        }
        .onChange(of: coordinator.state) { _, state in
            switch state {
            case .eligible, .ineligible:
                focusedContent = .status
            case .commitFailed, .refreshingAfterCommit:
                isShowingConfirmation = false
            case .succeeded:
                isShowingConfirmation = false
                dismiss()
            case .dismissed:
                isShowingConfirmation = false
                dismiss()
            default:
                break
            }
        }
        .onDisappear {
            switch coordinator.state {
            case .succeeded, .dismissed:
                break
            default:
                _ = coordinator.dismiss()
            }
        }
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(copy.clubTransferOwnershipTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .accessibilityAddTraits(.isHeader)

            Text(copy.clubTransferOwnershipSubtitle)
                .bookclubText(.bodyLg)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
        }
    }

    @ViewBuilder
    private var candidateList: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: copy.clubTransferCandidatesTitle)

            if coordinator.candidates.isEmpty {
                BookclubNotice(text: copy.clubTransferNoCandidates, tone: .info)
            } else {
                BookclubCard(padding: 0) {
                    ForEach(coordinator.candidates) { candidate in
                        OwnershipTransferCandidateRow(
                            candidate: candidate,
                            copy: copy,
                            isSelected: coordinator.selectedCandidate?.id == candidate.id,
                            eligibility: previewEligibility(for: candidate),
                            isPreviewing: isPreviewing(candidate),
                            isEnabled: coordinator.canSelectCandidates,
                            select: {
                                Task { _ = await coordinator.select(candidateID: candidate.id) }
                            }
                        )

                        if candidate.id != coordinator.candidates.last?.id {
                            BookclubRowDivider()
                        }
                    }
                }
            }
        }
    }

    @ViewBuilder
    private var stateContent: some View {
        switch coordinator.state {
        case .selecting:
            BookclubNotice(text: copy.clubTransferSelectHint, tone: .info)
                .accessibilityFocused($focusedContent, equals: .status)

        case .previewing:
            BookclubNotice(
                text: copy.clubTransferPreviewing,
                tone: .info,
                leading: .progress
            )
            .accessibilityFocused($focusedContent, equals: .status)

        case let .ineligible(_, reason, policy):
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(
                    text: copy.clubTransferRejection(reason),
                    tone: .error
                )
                if case .some(.userClubLimitReached) = reason {
                    Text(
                        copy.clubTransferPolicy(
                            current: policy.openOwnedClubs,
                            after: policy.openOwnedClubsAfterTransfer,
                            max: policy.maxOpenOwnedClubs
                        )
                    )
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                Button(copy.clubTransferRefresh) {
                    Task { _ = await coordinator.refresh() }
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            }
            .accessibilityFocused($focusedContent, equals: .status)

        case let .eligible(candidate, policy):
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(text: copy.clubTransferEligible, tone: .info)
                Text(
                    copy.clubTransferPolicy(
                        current: policy.openOwnedClubs,
                        after: policy.openOwnedClubsAfterTransfer,
                        max: policy.maxOpenOwnedClubs
                    )
                )
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

                Button {
                    guard coordinator.requestConfirmation() else { return }
                    isShowingConfirmation = true
                } label: {
                    Text(copy.clubTransferConfirm)
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
            }
            .accessibilityFocused($focusedContent, equals: .status)
            .accessibilityElement(children: .contain)
            .accessibilityLabel(
                "\(copy.clubTransferEligible) \(displayName(for: candidate))"
            )

        case .confirming:
            BookclubNotice(text: copy.clubTransferSelectHint, tone: .info)

        case .committing:
            BookclubNotice(
                text: copy.clubTransferCommitProgress,
                tone: .info,
                leading: .progress
            )

        case let .commitFailed(candidate, mutationID, failure, retryTarget):
            failureContent(
                candidate: candidate,
                mutationID: mutationID,
                failure: failure,
                retryTarget: retryTarget
            )

        case .refreshingAfterCommit:
            BookclubNotice(
                text: copy.clubTransferRefreshing,
                tone: .info,
                leading: .progress
            )

        case .succeeded:
            BookclubNotice(text: copy.clubTransferSuccess, tone: .success)

        case .dismissed:
            EmptyView()
        }
    }

    @ViewBuilder
    private func failureContent(
        candidate: OwnershipTransferCandidate,
        mutationID: String?,
        failure: OwnershipTransferFailure,
        retryTarget: OwnershipTransferRetryTarget
    ) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubNotice(text: copy.clubTransferFailure(failure), tone: .error)

            switch retryTarget {
            case .mutation:
                Button(copy.clubTransferRetry) {
                    Task { _ = await coordinator.retry() }
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
            case .fullRefresh:
                Button(copy.clubTransferRefresh) {
                    Task {
                        if mutationID == nil {
                            _ = await coordinator.refresh()
                        } else {
                            _ = await coordinator.retry()
                        }
                    }
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            case .freshPreview:
                Button(copy.clubTransferRetry) {
                    Task { _ = await coordinator.retry() }
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            case .none:
                Button(copy.clubTransferRefresh) {
                    Task { _ = await coordinator.refresh() }
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            }
        }
        .accessibilityElement(children: .contain)
        .accessibilityLabel(copy.clubTransferFailure(failure))
    }

    private func isPreviewing(_ candidate: OwnershipTransferCandidate) -> Bool {
        guard case let .previewing(previewCandidate) = coordinator.state else { return false }
        return previewCandidate.id == candidate.id
    }

    private func previewEligibility(for candidate: OwnershipTransferCandidate) -> Bool? {
        switch coordinator.state {
        case let .eligible(eligibleCandidate, _):
            return eligibleCandidate.id == candidate.id ? true : nil
        case let .ineligible(ineligibleCandidate, _, _):
            return ineligibleCandidate.id == candidate.id ? false : nil
        default:
            return nil
        }
    }

    @ViewBuilder
    private var confirmationSheet: some View {
        if case let .confirming(candidate, policy) = coordinator.state {
            ClubOwnershipTransferConfirmationSheet(
                clubName: coordinator.club.name,
                candidate: candidate,
                policy: policy,
                copy: copy,
                isWorking: coordinator.pendingMutationID != nil,
                confirm: {
                    Task { _ = await coordinator.confirm() }
                },
                cancel: {
                    _ = coordinator.cancelConfirmation()
                    isShowingConfirmation = false
                }
            )
        } else {
            EmptyView()
        }
    }
}
