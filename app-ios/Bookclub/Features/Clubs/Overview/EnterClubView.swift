import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct EnterClubView: View {
    let store: LibraryStore
    let initialToken: String
    let expectedIntentID: UUID?
    let invitationCoordinator: AppLinkCoordinator
    let onCancelled: () -> Void
    let onRequiresAuthentication: () -> Void
    let onEntered: (APIClub) -> Void

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @FocusState private var tokenIsFocused: Bool
    @State private var token = ""
    @State private var errorMessage: String?
    @State private var manualIntentID: UUID?
    @State private var isShowingClubLimit = false

    init(
        store: LibraryStore,
        initialToken: String = "",
        expectedIntentID: UUID? = nil,
        invitationCoordinator: AppLinkCoordinator,
        onCancelled: @escaping () -> Void = {},
        onRequiresAuthentication: @escaping () -> Void = {},
        onEntered: @escaping (APIClub) -> Void
    ) {
        self.store = store
        self.initialToken = initialToken
        self.expectedIntentID = expectedIntentID
        self.invitationCoordinator = invitationCoordinator
        self.onCancelled = onCancelled
        self.onRequiresAuthentication = onRequiresAuthentication
        self.onEntered = onEntered
        _token = State(initialValue: initialToken)
    }

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    private var trimmedToken: String {
        token.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    private var coordinatorIntentID: UUID? {
        expectedIntentID ?? manualIntentID
    }

    private var isRequestInFlight: Bool {
        invitationCoordinator.isAccepting
    }

    private var canEnter: Bool {
        guard !isRequestInFlight else { return false }
        guard InvitationTokenPolicy.normalizedManualValue(trimmedToken) != nil else {
            return false
        }
        if let coordinatorIntentID {
            return invitationCoordinator.isCurrentIntent(coordinatorIntentID)
                && invitationCoordinator.canAcceptCurrentInvitation
        }
        // A manual entry has not been adopted yet. Adoption and mutation-ID reservation
        // happen synchronously in `enterClub()` before a request can start.
        return invitationCoordinator.canAdoptManualInvitation && !trimmedToken.isEmpty
    }

    private var displayedErrorMessage: String? {
        if !trimmedToken.isEmpty,
           InvitationTokenPolicy.normalizedManualValue(trimmedToken) == nil,
           coordinatorIntentID == nil {
            return copy.clubEnterFailed(code: "INVALID_TOKEN")
        }

        if let coordinatorIntentID,
           invitationCoordinator.isCurrentIntent(coordinatorIntentID) {
            if let failure = invitationCoordinator.invitationFailure {
                return invitationFailureMessage(failure, copy: copy)
            }
            if case .failed = invitationCoordinator.acceptanceState {
                return copy.clubEnterFailed(code: nil, category: .unexpectedResponse)
            }
            if case .terminal = invitationCoordinator.acceptanceState {
                return copy.clubEnterFailed(
                    code: invitationCoordinator.invitationErrorCode,
                    category: .unexpectedResponse
                )
            }
        }
        return errorMessage
    }

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                Text(copy.clubEnterTitle)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(initialToken.isEmpty ? copy.clubEnterSubtitle : copy.clubInviteJoinBody)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                BookclubField(
                    label: copy.clubEnterTokenLabel,
                    placeholder: copy.clubEnterTokenPlaceholder,
                    text: $token,
                    isFocused: tokenIsFocused,
                    errorMessage: displayedErrorMessage,
                    keyboardType: .asciiCapable,
                    submitLabel: .go,
                    inputAutocapitalization: .never,
                    onSubmit: { enterClub() }
                )
                .focused($tokenIsFocused)
                .disabled(coordinatorIntentID != nil)

                Button {
                    enterClub()
                } label: {
                    ZStack {
                        Text(initialToken.isEmpty ? copy.clubEnterAction : copy.clubInviteJoinAction)
                            .opacity(isRequestInFlight ? 0 : 1)

                        if isRequestInFlight {
                            ProgressView()
                                .tint(BookclubColor.onPrimary)
                                .accessibilityLabel(copy.clubEntering)
                        }
                    }
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                .accessibilityLabel(
                    isRequestInFlight
                        ? copy.clubEntering
                        : (initialToken.isEmpty ? copy.clubEnterAction : copy.clubInviteJoinAction)
                )
                .disabled(!canEnter)
            }
            .navigationTitle(copy.clubEnterTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.cancelAction) {
                        guard !isRequestInFlight else { return }
                        onCancelled()
                        dismiss()
                    }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                        .disabled(isRequestInFlight)
                }
            }
        }
        .onAppear { tokenIsFocused = true }
        .interactiveDismissDisabled(
            isRequestInFlight
                || invitationCoordinator.acceptanceState == .awaitingAuthentication
        )
        .onChange(of: invitationCoordinator.pendingInvitationIntentID) { _, _ in
            dismissIfManualIntentWasReplaced()
        }
        .onChange(of: invitationCoordinator.isAccepting) { _, _ in
            dismissIfManualIntentWasReplaced()
        }
        .onDisappear {
            if let intentID = coordinatorIntentID {
                _ = invitationCoordinator.handleInvitationSheetDismiss(
                    expectedIntentID: intentID
                )
            }
        }
        .onChange(of: invitationCoordinator.invitationErrorCode) { _, code in
            guard code == "USER_CLUB_LIMIT_REACHED",
                  let intentID = coordinatorIntentID,
                  invitationCoordinator.isCurrentIntent(intentID) else {
                return
            }
            isShowingClubLimit = true
        }
        .bookclubSheet([.medium, .large])
        .sheet(isPresented: $isShowingClubLimit) {
            ClubCreationLimitSheet(copy: copy)
        }
    }

    private func dismissIfManualIntentWasReplaced() {
        guard expectedIntentID == nil else { return }

        if let manualIntentID {
            guard invitationCoordinator.pendingInvitationIntentID != manualIntentID else {
                return
            }
        } else {
            guard invitationCoordinator.pendingInvitationIntentID != nil else { return }
        }

        guard !invitationCoordinator.isAccepting else { return }
        invitationCoordinator.endManualPresentation()
        dismiss()
    }

    private func enterClub() {
        guard InvitationTokenPolicy.normalizedManualValue(trimmedToken) != nil else {
            errorMessage = copy.clubEnterFailed(code: "INVALID_TOKEN")
            return
        }
        guard canEnter else { return }

        if isClubEntryBlockedByFreeLimit(clubs: store.clubs) {
            isShowingClubLimit = true
            return
        }

        errorMessage = nil
        let intentID: UUID
        if let coordinatorIntentID {
            intentID = coordinatorIntentID
        } else {
            // Adoption and mutation-ID reservation happen synchronously in the same
            // main-actor turn as the button tap, before the coordinator can start a POST.
            guard let adopted = invitationCoordinator.adoptManualInvitation(token: trimmedToken) else {
                return
            }
            manualIntentID = adopted.id
            intentID = adopted.id
        }

        _ = invitationCoordinator.acceptCurrentInvitation(
            expectedIntentID: intentID,
            accept: { [store] token, mutationID in
                try await store.acceptClubInvitation(
                    token: token,
                    clientMutationID: mutationID
                )
            },
            reload: { [store] in
                // Accepting an invitation also triggers the backend's automatic
                // past-read imports. Refresh the whole product so the new member's
                // personal books and reading records are visible immediately.
                _ = await store.reload()
            },
            onRequiresAuthentication: onRequiresAuthentication,
            onAccepted: { club in
                onEntered(club)
                dismiss()
            },
            upsertAcceptedClub: { [store] club in
                store.upsertAcceptedClub(club)
            }
        )
    }
}
