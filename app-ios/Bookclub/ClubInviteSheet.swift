import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit


struct ClubInviteSheet: View {
    let clubID: String
    let clubName: String
    let service: ClubService
    let canIssueInvitation: Bool

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @State private var invitation: APIIssuedClubInvitation?
    @State private var errorMessage: String?
    @State private var issueCoordinator = InvitationIssueCoordinator()
    @State private var selectedDetent: PresentationDetent = .medium

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                if !canIssueInvitation {
                    BookclubNotice(text: copy.clubClosedNotice, tone: .info)
                }

                Text(copy.clubInviteTitle)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(copy.clubInviteSubtitle)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                if canIssueInvitation, let invitation {
                    inviteReady(invitation)
                } else if canIssueInvitation {
                    BookclubCard(padding: BookclubSpace.cardPaddingLg) {
                        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                            Text(copy.clubInviteReady)
                                .bookclubText(.headlineSm)
                                .foregroundStyle(BookclubColor.onSurface)

                            Button {
                                // Reserve before creating the Task. The second tap sees
                                // the reservation synchronously and cannot create a
                                // second POST or mutation ID.
                                guard issueCoordinator.reserve() != nil else { return }
                                Task { await createInvite() }
                            } label: {
                                Text(copy.clubInviteCreate)
                            }
                            .buttonStyle(
                                BookclubButtonStyle(
                                    variant: .solid,
                                    size: .md,
                                    isLoading: issueCoordinator.isCreating
                                )
                            )
                            .accessibilityLabel(
                                issueCoordinator.isCreating
                                    ? copy.clubInviteCreating
                                    : copy.clubInviteCreate
                            )
                            .disabled(issueCoordinator.isCreating)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }
            }
            .navigationTitle(copy.clubInviteTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.cancelAction) {
                        guard issueCoordinator.canDismiss else { return }
                        dismiss()
                    }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                        .disabled(!issueCoordinator.canDismiss)
                }
            }
        }
        .interactiveDismissDisabled(!issueCoordinator.canDismiss)
        .bookclubSheet([.medium, .large], selection: $selectedDetent)
    }

    @ViewBuilder
    private func inviteReady(_ invitation: APIIssuedClubInvitation) -> some View {
        let sharePayload = ClubInviteSharePayload(invitation: invitation)
        let hasShareURL = invitation.shareUrl != nil

        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                Text(copy.clubInviteReady)
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(hasShareURL ? copy.clubInviteLinkLabel : copy.clubInviteTokenLabel)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                Text(invitation.shareUrl?.absoluteString ?? invitation.token)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
                    // Do not make the one-time secret part of VoiceOver output.
                    // The value is shown for manual transcription; ShareLink carries the
                    // fallback without placing it in the device pasteboard.
                    .accessibilityLabel(hasShareURL ? copy.clubInviteLinkLabel : copy.clubInviteTokenLabel)

                Text(hasShareURL ? copy.clubInviteLinkBody : copy.clubInviteTokenBody)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                switch sharePayload {
                case let .url(shareURL):
                    ShareLink(
                        item: shareURL,
                        subject: Text(copy.clubInviteShareSubject(clubName)),
                        message: Text(copy.clubInviteShareMessage(clubName))
                    ) {
                        Label(copy.clubInviteShare, systemImage: "square.and.arrow.up")
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                    .accessibilityLabel(copy.clubInviteShare)
                case let .token(token):
                    // The backend did not publish an app-link URL. Share the raw
                    // one-time token as the fallback payload; never derive a URL
                    // from the API origin or put the token into a second state store.
                    ShareLink(
                        item: token,
                        subject: Text(copy.clubInviteShareSubject(clubName)),
                        message: Text(copy.clubInviteShareMessage(clubName))
                    ) {
                        Label(copy.clubInviteShare, systemImage: "square.and.arrow.up")
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                    .accessibilityLabel(copy.clubInviteShare)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    private func createInvite() async {
        guard canIssueInvitation else { return }
        errorMessage = nil

        do {
            let issuedInvitation = try await issueCoordinator.execute { mutationID in
                try await service.createInvitation(
                    clubID: clubID,
                    clientMutationID: mutationID
                )
            }
            withAnimation(BookclubMotion.standard) {
                invitation = issuedInvitation
                selectedDetent = .large
            }
        } catch is CancellationError {
            // The awaited operation has settled. The coordinator releases the busy
            // state while retaining its mutation ID for an explicit replay.
            return
        } catch let error as APIClientError {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubInviteFailed)
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubInviteFailed)
        }
    }
}
