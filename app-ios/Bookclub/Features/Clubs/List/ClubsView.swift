import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// Clubs the reader belongs to. There is no public directory: this is the reader's own
/// small reading room, with creation and invite-driven membership handled separately.
struct ClubsView: View {
    let store: LibraryStore
    let invitationCoordinator: AppLinkCoordinator
    let onRequiresAuthentication: () -> Void
    let onEntered: (APIClub) -> Void

    @Environment(AppSettings.self) private var settings
    @Environment(BookclubToastCenter.self) private var toasts
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @State private var isShowingEnterClub = false
    @State private var isShowingClubLimit = false

    init(
        store: LibraryStore,
        invitationCoordinator: AppLinkCoordinator,
        onRequiresAuthentication: @escaping () -> Void = {},
        onEntered: @escaping (APIClub) -> Void = { _ in }
    ) {
        self.store = store
        self.invitationCoordinator = invitationCoordinator
        self.onRequiresAuthentication = onRequiresAuthentication
        self.onEntered = onEntered
    }

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.zero) {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                Text(copy.clubsTitle)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Spacer(minLength: 0)
            }

            Group {
                if store.clubs.isEmpty && store.isInitialLoad {
                    ClubsLoadingState(label: copy.clubsLoading)
                        .transition(.opacity)
                } else if store.loadFailed && store.clubs.isEmpty {
                    BookclubEmptyState(
                        title: copy.clubsLoadFailed,
                        message: copy.clubLoadFailed,
                        glyph: "wifi.exclamationmark",
                        accent: .sunset
                    ) {
                        Button(copy.clubRetry) { Task { await store.reload() } }
                            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                    }
                    .transition(.opacity)
                } else if store.clubs.isEmpty {
                    BookclubEmptyState(
                        title: copy.noClubsTitle,
                        message: copy.noClubsBody,
                        glyph: "person.2",
                        accent: .lagoon
                    ) {
                        NavigationLink(value: AppRoute.createClub) {
                            Text(copy.clubsCreateAction)
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                    }
                    .transition(.opacity)
                } else {
                    VStack(spacing: BookclubSpace.gutter) {
                        ForEach(store.clubs) { club in
                            NavigationLink(value: AppRoute.club(club.id)) {
                                ClubRow(
                                    club: club,
                                    copy: copy,
                                    joinFeedbackToken: store.clubJoinFeedback?.clubID == club.id
                                        ? store.clubJoinFeedback?.token
                                        : nil,
                                    onJoinFeedbackConsumed: { token in
                                        guard let feedback = store.clubJoinFeedback,
                                              feedback.token == token else { return }
                                        store.consumeClubJoinFeedback(feedback)
                                    }
                                )
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    .transition(.opacity)
                }
            }
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: store.isInitialLoad || store.isLoading)
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: store.loadFailed)
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: store.clubs.map(\.id))
        }
        .sheet(isPresented: $isShowingEnterClub) {
            EnterClubView(
                store: store,
                invitationCoordinator: invitationCoordinator,
                onCancelled: {
                    if let intentID = invitationCoordinator.pendingInvitationIntentID {
                        _ = invitationCoordinator.handleInvitationSheetDismiss(
                            expectedIntentID: intentID
                        )
                    }
                    invitationCoordinator.endManualPresentation()
                },
                onRequiresAuthentication: {
                    invitationCoordinator.releaseManualPresentationForAuthentication()
                    onRequiresAuthentication()
                }
            ) { club in
                invitationCoordinator.endManualPresentation()
                toasts.show(copy.clubJoinedToast(club.name))
                onEntered(club)
            }
            .onAppear { invitationCoordinator.beginManualPresentation() }
            .onDisappear {
                invitationCoordinator.endManualPresentation()
            }
        }
        .sheet(isPresented: $isShowingClubLimit) {
            ClubCreationLimitSheet(copy: copy)
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            ClubsFloatingActions(
                copy: copy,
                dynamicTypeSize: dynamicTypeSize,
                isEnterBlocked: isClubEntryBlockedByFreeLimit(clubs: store.clubs),
                isCreateBlocked: isClubCreationBlockedByFreeLimit(clubs: store.clubs),
                onEnterClub: { isShowingEnterClub = true },
                onClubLimit: { isShowingClubLimit = true }
            )
                .padding(.trailing, BookclubSpace.containerMargin)
                .padding(.top, BookclubSpace.gutter)
                .padding(.bottom, BookclubSpace.stackSm)
        }
        .task { await store.loadIfNeeded() }
    }
}
