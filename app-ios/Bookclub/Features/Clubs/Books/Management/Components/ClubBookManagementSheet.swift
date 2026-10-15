import Foundation
import Observation
import SwiftUI

struct ClubBookManagementSheet: View {
    let bookTitle: String
    let clubName: String
    let copy: BookclubCopy
    let intent: ClubBookManagementIntent?
    let phase: ClubBookManagementPhase
    let failure: ClubBookManagementFailure?
    let retryTarget: ClubBookManagementRetryTarget
    let canDismiss: Bool
    let policy: ClubBookPolicy?
    var isPastRead: Bool = false
    let canOfferArchiveAlternative: Bool
    let onConfirm: () async -> Void
    let onRetry: () async -> Void
    let onArchiveAlternative: () -> Void
    let onCancel: () -> Void

    private var isWorking: Bool {
        switch phase {
        case .archiving, .unarchiving, .deleting, .refreshing: return true
        default: return false
        }
    }

    private var title: String {
        if isPastRead, intent == .delete {
            return copy.clubPastReadDeleteTitle(bookTitle, clubName)
        }
        switch failure {
        case .inUse: return copy.clubBookInUseTitle(bookTitle)
        default:
            return copy.clubBookManagementTitle(bookTitle, clubName, intent)
        }
    }

    private var bodyText: String {
        if isPastRead, intent == .delete {
            return copy.clubPastReadDeleteBody(clubName)
        }
        switch failure {
        case .inUse:
            return copy.clubBookInUseBody
        default:
            return copy.clubBookManagementBody(bookTitle, clubName, intent)
        }
    }

    private var failureMessage: String? {
        guard let failure else { return nil }
        return copy.clubBookManagementFailure(failure, policy: policy)
    }

    private var primaryTitle: String {
        if failure == .inUse { return copy.clubBookArchiveAlternative }
        switch phase {
        case .archiving: return copy.clubBookArchiveProgress
        case .unarchiving: return copy.clubBookUnarchiveProgress
        case .deleting: return copy.clubBookDeleteProgress
        case .refreshing:
            return copy.clubBookRefreshProgress
        case .retryableFailure where retryTarget == .mutation:
            return copy.clubBookRetry
        case .retryableFailure where retryTarget == .refresh:
            return copy.clubBookRefreshAction
        default:
            switch intent {
            case .delete: return copy.clubBookDeleteConfirm
            case .archive: return copy.clubBookArchiveConfirm
            case .unarchive: return copy.clubBookUnarchiveAction
            case nil: return copy.clubBookRetry
            }
        }
    }

    private var primaryVariant: BookclubButtonStyle.Variant {
        intent == .delete && failure != .inUse ? .danger : .solid
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackMd,
            bottomPadding: BookclubSpace.stackLg
        ) {
            Text(title)
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)

            Text(bodyText)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            if (failure == nil || failure == .inUse) && !(isPastRead && intent == .delete) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    ForEach(
                        Array(copy.clubBookManagementFacts(bookTitle, clubName, intent).enumerated()),
                        id: \.offset
                    ) { _, fact in
                        Text(fact)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurface)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
            }

            if let failureMessage {
                BookclubNotice(text: failureMessage, tone: .error)
                    .accessibilityLabel(failureMessage)
            }

            if let policy,
               let available = policy.availableClubBooks,
               let maximum = policy.maxAvailableClubBooks {
                Text(copy.clubBookCapacity(available: available, maximum: maximum))
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }

            if canOfferArchiveAlternative {
                Button(copy.clubBookArchiveAlternative, action: onArchiveAlternative)
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
                    .disabled(isWorking)
                    .accessibilityLabel(copy.clubBookArchiveAccessibility(bookTitle))
            } else if phase != .deterministicFailure || failure == .inUse {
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
                        variant: primaryVariant,
                        size: .lg,
                        isLoading: isWorking
                    )
                )
                .disabled(isWorking)
                .accessibilityLabel(primaryTitle)
            }

            Button(copy.cancelAction, action: onCancel)
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .disabled(!canDismiss)
        }
        .interactiveDismissDisabled(!canDismiss)
        .bookclubSheet([.medium, .large])
    }
}
