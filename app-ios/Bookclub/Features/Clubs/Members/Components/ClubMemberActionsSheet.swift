import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubMemberActionsSheet: View {
    let clubID: String
    let membership: APIClubMembership
    let service: ClubService
    let copy: BookclubCopy
    let isClubWritable: Bool
    let canReport: Bool
    let onReport: () -> Void
    let onChanged: (APIClubMembership?) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var isSaving = false
    @State private var confirmation: ClubMemberConfirmSheet.Action?
    @State private var errorMessage: String?

    private var memberName: String {
        guard let user = membership.user else { return copy.clubMemberFallback }
        return user.isRestricted ? copy.clubMemberRestrictedFallback : (user.name ?? copy.clubMemberFallback)
    }

    private var availableMemberActions: [MembershipAction] {
        guard isClubWritable else { return [] }
        return [.promote, .demote, .unblock, .block, .remove].filter { membership.can($0) }
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.s4,
            bottomPadding: BookclubSpace.s2,
            showsTopScrim: false
        ) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.clubMemberActions)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)

                    Text(memberName)
                        .bookclubText(.bodyLg)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }
                .padding(.bottom, BookclubSpace.stackSm)

                if !isClubWritable {
                    BookclubNotice(text: copy.clubClosedNotice, tone: .info)
                }

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }

                if membership.user?.isRestricted == true {
                    BookclubNotice(text: copy.clubMemberRestrictedNotice, tone: .info)
                }

                if !availableMemberActions.isEmpty {
                    BookclubCard(padding: 0) {
                        VStack(spacing: 0) {
                            ForEach(Array(availableMemberActions.enumerated()), id: \.element) { index, action in
                                memberActionRow(action)

                                if index < availableMemberActions.count - 1 {
                                    BookclubRowDivider()
                                }
                            }
                        }
                    }
                }

                if canReport {
                    Button {
                        onReport()
                        dismiss()
                    } label: {
                        Label(copy.safetyReportProfileAction, systemImage: "flag")
                            .frame(maxWidth: .infinity)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                }

                Button(copy.cancelAction) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .scrollBounceBehavior(.basedOnSize)
        .bookclubSheet([.height(BookclubSpace.memberActionsSheetHeight)])
        .sheet(item: $confirmation) { action in
            ClubMemberConfirmSheet(
                action: action,
                memberName: memberName,
                service: service,
                clubID: clubID,
                membershipID: membership.id,
                copy: copy,
                isClubWritable: isClubWritable
            ) { changed in
                onChanged(changed)
                dismiss()
            }
        }
    }

    private func memberActionRow(_ action: MembershipAction) -> some View {
        ClubMemberActionRow(
            title: title(for: action),
            systemImage: systemImage(for: action),
            tint: tint(for: action),
            titleColor: action == .block || action == .remove
                ? (action == .remove ? BookclubColor.onErrorContainer : BookclubColor.error)
                : BookclubColor.onSurface,
            fill: action == .remove ? BookclubColor.errorContainer : .clear
        ) {
            switch action {
            case .promote:
                Task { await promote() }
            case .demote:
                Task { await demote() }
            case .unblock:
                Task { await unblock() }
            case .block:
                confirmation = .block
            case .remove:
                confirmation = .remove
            case .transferOwnership, .leaveClub, .unknown:
                break
            }
        }
        .disabled(isSaving)
    }

    private func title(for action: MembershipAction) -> String {
        switch action {
        case .promote: copy.clubPromoteMember
        case .demote: copy.clubDemoteMember
        case .unblock: copy.clubUnblockMember
        case .block: copy.clubBlockMember
        case .remove: copy.clubRemoveMember
        case .transferOwnership, .leaveClub, .unknown: copy.clubMemberActions
        }
    }

    private func systemImage(for action: MembershipAction) -> String {
        switch action {
        case .promote: "arrow.up.circle"
        case .demote: "arrow.down.circle"
        case .unblock: "lock.open"
        case .block: "nosign"
        case .remove: "person.crop.circle.badge.minus"
        case .transferOwnership, .leaveClub, .unknown: "ellipsis.circle"
        }
    }

    private func tint(for action: MembershipAction) -> Color {
        switch action {
        case .promote, .unblock: BookclubColor.primary
        case .demote: BookclubColor.onSurfaceVariant
        case .block: BookclubColor.error
        case .remove: BookclubColor.onErrorContainer
        case .transferOwnership, .leaveClub, .unknown: BookclubColor.onSurfaceVariant
        }
    }

    private func promote() async {
        guard isClubWritable else { return }
        await saveMembership { try await service.promoteMembership(clubID: clubID, membershipID: membership.id) }
    }

    private func demote() async {
        guard isClubWritable else { return }
        await saveMembership { try await service.demoteMembership(clubID: clubID, membershipID: membership.id) }
    }

    private func unblock() async {
        guard isClubWritable else { return }
        await saveMembership { try await service.unblockMembership(clubID: clubID, membershipID: membership.id) }
    }

    private func saveMembership(
        _ operation: @escaping () async throws -> APIClubMembership
    ) async {
        guard isClubWritable, !isSaving else { return }
        isSaving = true
        errorMessage = nil
        defer { isSaving = false }

        do {
            onChanged(try await operation())
            dismiss()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubMemberActionFailed)
        }
    }
}
