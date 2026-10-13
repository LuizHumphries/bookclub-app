import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit


struct ClubDetailLoadingState: View {
    let label: String

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Circle().fill(BookclubColor.surfaceContainerHigh)
                        .frame(width: ClubMark.Size.lg.side, height: ClubMark.Size.lg.side)
                    BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 4)
                    BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 3)
                    BookclubSkeletonLine(.bodyMd)
                        .padding(.top, BookclubSpace.s1)
                }
                BookclubCard(padding: BookclubSpace.cardPadding) {
                    HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                        ForEach(0..<4, id: \.self) { _ in
                            VStack(spacing: 0) {
                                BookclubSkeletonLine(.headlineMd, width: BookclubSpace.stackMd)
                                BookclubSkeletonLine(.labelSm)
                            }
                            .frame(maxWidth: .infinity)
                        }
                    }
                }
            }
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 2)
                SharedReadingBooksLoadingCard(label: label)
            }
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 4)
                BookclubMemberLoadingRows()
            }
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 3)
                BookclubMemberLoadingRows()
            }
        }
        .bookclubSkeleton(label: label)
    }
}

struct BookclubMemberLoadingRows: View {
    var body: some View {
        BookclubCard(padding: 0) {
            ForEach(0..<3, id: \.self) { index in
                HStack(spacing: BookclubSpace.gutter) {
                    Circle().fill(BookclubColor.surfaceContainerHigh)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        BookclubSkeletonLine(.bodyMd)
                        BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    BookclubSkeletonLine(.labelBold, width: BookclubSpace.stackMd)
                }
                .padding(.horizontal, BookclubSpace.cardPaddingLg)
                .padding(.vertical, BookclubSpace.stackSm)
                if index < 2 { BookclubRowDivider() }
            }
        }
    }
}

struct ClubDetailEmptyRow: View {
    let glyph: String
    let text: String

    var body: some View {
        HStack(spacing: BookclubSpace.stackSm) {
            Image(systemName: glyph)
                .bookclubIcon(BookclubIcon.md)
                .foregroundStyle(BookclubColor.primary)
                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                .background(BookclubColor.primaryTint10)
                .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))

            Text(text)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(BookclubSpace.cardPadding)
        .background(BookclubColor.surfaceContainerLowest)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .bookclubShadow(.level1)
    }
}

struct ClubMemberRow: View {
    let membership: APIClubMembership
    let copy: BookclubCopy
    let isManageable: Bool
    let canReport: Bool
    let onSelect: () -> Void

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private var name: String {
        guard let user = membership.user else { return copy.clubMemberFallback }
        return user.isRestricted ? copy.clubMemberRestrictedFallback : (user.name ?? copy.clubMemberFallback)
    }
    private var memberImage: String? {
        guard let user = membership.user, !user.isRestricted else { return nil }
        return user.image
    }
    private var stateLabel: String? {
        membership.state == "active" ? nil : copy.clubMemberBlocked
    }
    private var hasActions: Bool {
        guard isManageable else { return false }
        let actions = Set(membership.typedAvailableActions)
        return !actions.isDisjoint(with: [.promote, .demote, .block, .unblock, .remove])
    }

    private var isSelectable: Bool { hasActions || canReport }

    private var usesAccessibleIdentityLayout: Bool {
        dynamicTypeSize.isBookclubAccessibilitySize
    }

    var body: some View {
        Group {
            if isSelectable {
                Button(action: onSelect) {
                    rowContent
                }
                .buttonStyle(.plain)
            } else {
                rowContent
            }
        }
    }

    private var rowContent: some View {
        HStack(alignment: .center, spacing: BookclubSpace.gutter) {
            ClubAvatarSlot(
                rank: nil,
                image: nil,
                remoteImage: memberImage?.bookclubImage,
                remoteURL: memberImage?.bookclubImageURL,
                name: name,
                rankLabel: nil,
                highlightsLeader: false
            )
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                Text(name)
                    .bookclubText(.bodyMd)
                    .fontWeight(.medium)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
                if let stateLabel {
                    Text(stateLabel)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                if usesAccessibleIdentityLayout {
                    BookclubStatusBadge(label: copy.clubMemberRole(membership.role), tone: .primary)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            if !usesAccessibleIdentityLayout {
                BookclubStatusBadge(label: copy.clubMemberRole(membership.role), tone: .primary)
            }

            if isSelectable {
                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.xs)
                    .foregroundStyle(BookclubColor.outline)
            }
        }
        .padding(.horizontal, BookclubSpace.cardPaddingLg)
        .padding(.vertical, BookclubSpace.stackSm)
        .frame(minHeight: BookclubSpace.s6 + BookclubSpace.stackSm)
        .contentShape(Rectangle())
        .accessibilityHint(isSelectable ? copy.clubMemberActions : "")
    }
}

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

struct ClubMemberActionRow: View {
    let title: String
    let systemImage: String
    let tint: Color
    let titleColor: Color
    let fill: Color
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: BookclubSpace.gutter) {
                Image(systemName: systemImage)
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(tint)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)

                Text(title)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(titleColor)

                Spacer(minLength: 0)

                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.outline)
            }
            .padding(.horizontal, BookclubSpace.cardPaddingLg)
            .frame(minHeight: BookclubSpace.controlHeight)
            .background(fill)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

/// One confirmation for the two member actions that close a member's club readings:
/// blocking a seat and removing it. They differ in their words and in what comes back —
/// blocking returns the same membership with a new `state`, removing returns nothing
/// because the row is gone — so the two live in one sheet rather than two near-copies.
struct ClubMemberConfirmSheet: View {
    enum Action: Identifiable, Hashable {
        case block
        case remove

        var id: Self { self }
    }

    let action: Action
    let memberName: String
    let service: ClubService
    let clubID: String
    let membershipID: String
    let copy: BookclubCopy
    let isClubWritable: Bool
    /// The membership as the server left it, or `nil` when the seat is gone.
    let onConfirmed: (APIClubMembership?) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var isWorking = false
    @State private var errorMessage: String?

    private var title: String {
        switch action {
        case .block: copy.clubBlockMemberTitle
        case .remove: copy.clubRemoveMemberTitle
        }
    }

    private var message: String {
        switch action {
        case .block: copy.clubBlockMemberBody
        case .remove: copy.clubRemoveMemberBody
        }
    }

    private var confirmLabel: String {
        switch action {
        case .block: copy.clubBlockMember
        case .remove: copy.clubRemoveMember
        }
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackSm,
            bottomPadding: BookclubSpace.s2
        ) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                Text(title)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(memberName)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(message)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }

                Button {
                    Task { await confirm() }
                } label: {
                    Text(confirmLabel)
                }
                .buttonStyle(BookclubButtonStyle(variant: .danger, size: .md, isLoading: isWorking))
                .disabled(isWorking || !isClubWritable)

                Button(copy.cancelAction) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .bookclubSheet([.medium])
    }

    private func confirm() async {
        guard isClubWritable, !isWorking else { return }
        isWorking = true
        errorMessage = nil
        defer { isWorking = false }

        do {
            switch action {
            case .block:
                let blocked = try await service.blockMembership(
                    clubID: clubID,
                    membershipID: membershipID
                )
                dismiss()
                onConfirmed(blocked)
            case .remove:
                try await service.removeMembership(clubID: clubID, membershipID: membershipID)
                dismiss()
                onConfirmed(nil)
            }
        } catch is CancellationError {
            return
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubMemberActionFailed)
        }
    }
}

struct ClubReadingRow: View {
    let reading: APIClubReading
    let book: APIClubBook?
    let memberName: String?
    let copy: BookclubCopy

    /// Reader and page count on one line rather than stacked. Four lines of which
    /// three were `label-sm` in the same colour is a form, not a row, and the status
    /// word repeated "Reading" down the whole list — it now lives in the trailing
    /// glyph, which is absent for an open reading. A cobalt icon on every single row
    /// is what `CLAUDE.md` means by an all-cobalt screen being a bank.
    private var detail: String {
        var parts: [String] = []
        if let memberName, !memberName.isEmpty { parts.append(memberName) }
        if let pages = reading.trackedPages { parts.append(copy.clubPages(pages)) }
        return parts.joined(separator: " · ")
    }

    var body: some View {
        HStack(spacing: BookclubSpace.stackSm) {
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                if let title = book?.book.title {
                    Text(title)
                        .bookclubText(.bodyMd)
                        .fontWeight(.medium)
                        .foregroundStyle(BookclubColor.onSurface)
                }

                if !detail.isEmpty {
                    Text(detail)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            if reading.outcome != nil {
                Image(systemName: "checkmark.circle.fill")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.tertiary)
                    .accessibilityLabel(copy.clubReadingOutcome(reading.outcome))
            }
        }
        .padding(BookclubSpace.cardPadding)
    }
}
