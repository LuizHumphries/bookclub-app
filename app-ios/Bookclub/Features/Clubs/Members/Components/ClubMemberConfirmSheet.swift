import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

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
