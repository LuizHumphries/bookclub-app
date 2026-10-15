import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct PastReadSetupSheet: View {
    let clubID: String
    let item: BookSearchItem
    let service: ClubService
    let copy: BookclubCopy
    let onSubmit: (String, [String], PartialDate?) async -> Bool

    @Environment(\.dismiss) private var dismiss
    @Binding private var submissionErrorMessage: String?
    @State private var members: [APIClubMembership] = []
    @State private var notReadMembershipIDs: Set<String> = []
    @State private var memberCompletion = "all_read"
    @State private var readOn: PartialDate? = PartialDate.today()
    @State private var isLoadingMembers = true
    @State private var isSubmitting = false
    @State private var memberLoadErrorMessage: String?

    init(
        clubID: String,
        item: BookSearchItem,
        service: ClubService,
        copy: BookclubCopy,
        submissionErrorMessage: Binding<String?>,
        onSubmit: @escaping (String, [String], PartialDate?) async -> Bool
    ) {
        self.clubID = clubID
        self.item = item
        self.service = service
        self.copy = copy
        self._submissionErrorMessage = submissionErrorMessage
        self.onSubmit = onSubmit
    }

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(item.title)
                        .bookclubText(.headlineLg)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(item.authorLine)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                if isLoadingMembers {
                    ProgressView(copy.clubPastReadMembersLoading)
                } else if let memberLoadErrorMessage {
                    BookclubNotice(text: memberLoadErrorMessage, isError: true)
                    Button(copy.clubPastReadReviewRetry) { Task { await loadMembers() } }
                        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                } else if members.isEmpty {
                    BookclubNotice(text: copy.clubPastReadNoMembers, isError: true)
                } else {
                    if let submissionErrorMessage {
                        BookclubNotice(text: submissionErrorMessage, isError: true)
                        Button(copy.clubPastReadReviewRetry) { Task { await submit() } }
                            .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                    }
                    completionSection
                    dateSection

                    Button(copy.clubPastReadSave) {
                        Task { await submit() }
                    }
                    .buttonStyle(BookclubButtonStyle(
                        variant: .solid,
                        size: .lg,
                        isLoading: isSubmitting
                    ))
                    .disabled(isSubmitting || (memberCompletion == "some_not_read" && notReadMembershipIDs.isEmpty))
                }
            }
            .navigationTitle(copy.clubAddPastReadTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.cancelAction) { dismiss() }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                }
            }
        }
        // The date picker is always visible, so the form needs the full height to keep Save reachable.
        .bookclubSheet([.large])
        .task { await loadMembers() }
    }

    private var completionSection: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(copy.clubPastReadMemberCompletionLabel)
                .bookclubText(.headlineSm)
                .foregroundStyle(BookclubColor.onSurface)

            Picker(copy.clubPastReadMemberCompletionLabel, selection: $memberCompletion) {
                Text(copy.clubPastReadAllRead).tag("all_read")
                Text(copy.clubPastReadSomeNotRead).tag("some_not_read")
            }
            .pickerStyle(.segmented)

            if memberCompletion == "some_not_read" {
                Text(copy.clubPastReadMemberSelectionLabel)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                ForEach(members) { member in
                    Toggle(memberName(member), isOn: binding(for: member.id, in: $notReadMembershipIDs))
                }
            }
        }
    }

    private var dateSection: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubPartialDatePicker(
                title: copy.clubPastReadDateLabel,
                unknownLabel: copy.clubPastReadDateUnknown,
                copy: copy,
                identifier: "club.past-read.date",
                unknownIdentifier: "club.past-read.date-unknown",
                value: $readOn
            )
        }
    }

    private func binding(for id: String, in set: Binding<Set<String>>) -> Binding<Bool> {
        Binding(
            get: { set.wrappedValue.contains(id) },
            set: { isSelected in
                if isSelected { set.wrappedValue.insert(id) }
                else { set.wrappedValue.remove(id) }
            }
        )
    }

    private func memberName(_ member: APIClubMembership) -> String {
        guard let user = member.user else { return copy.clubMemberFallback }
        return user.isRestricted ? copy.clubMemberRestrictedFallback : (user.name ?? copy.clubMemberFallback)
    }

    private func loadMembers() async {
        isLoadingMembers = true
        memberLoadErrorMessage = nil
        submissionErrorMessage = nil
        do {
            members = try await service.memberships(clubID: clubID).memberships.filter { $0.state == "active" }
            isLoadingMembers = false
        } catch is CancellationError {
            return
        } catch {
            isLoadingMembers = false
            memberLoadErrorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubPastReadMembersFailed)
        }
    }

    private func submit() async {
        guard !isSubmitting,
              memberCompletion == "all_read" || !notReadMembershipIDs.isEmpty else { return }
        isSubmitting = true
        submissionErrorMessage = nil
        defer { isSubmitting = false }
        let success = await onSubmit(
            memberCompletion,
            Array(notReadMembershipIDs).sorted(),
            readOn
        )
        if success { dismiss() }
    }
}
