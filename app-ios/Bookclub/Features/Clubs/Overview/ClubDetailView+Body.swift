import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

extension ClubDetailView {
    var body: some View {
        BookclubPage(
            flow: .page,
            backdrop: .clubDetail,
            topPadding: BookclubSpace.zero,
            bottomPadding: BookclubSpace.s1,
        ) {
            Group {
                if club == nil && errorMessage == nil {
                    ClubDetailLoadingState(label: copy.clubLoading)
                        .transition(.opacity)
                } else if let club {
                    detailContent(club)
                        .transition(.opacity)
                } else if let errorMessage {
                    BookclubEmptyState(
                        title: copy.clubLoadFailedTitle,
                        message: errorMessage,
                        glyph: "person.2",
                        accent: .lagoon
                    ) {
                        Button(copy.clubRetry) { Task { await lifecycle.refresh() } }
                            .buttonStyle(
                                BookclubButtonStyle(
                                    variant: .solid,
                                    size: .md,
                                    isLoading: lifecycle.phase == .refreshing
                                )
                            )
                    }
                    .transition(.opacity)
                }
            }
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: club?.id)
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: errorMessage)
        }
        // The club's name is the screen title and it is set in the content, at
        // `headline-lg`, where `foundations.md` puts a screen title. Repeating it in the
        // navigation bar was the same words twice, 60pt apart. The back button still
        // carries the way out.
        .navigationTitle("")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar { clubToolbar }
        // The Clubs list has already paid for this complete snapshot. A direct deep link
        // has no cache, so it still performs the authoritative detail refresh.
        .task(id: clubID) {
            guard service.snapshot(for: clubID) == nil else { return }
            await lifecycle.refresh()
        }
        .task(id: sharedReadingTaskID) {
            if isSharedReadingMode {
                await loadSharedReadingOverview()
            } else {
                resetSharedReadingOverview()
            }
        }
        .task(id: clubID + ":past-read-reviews") {
            await loadPastReadReviews()
        }
        .refreshable { await refreshClubDetail() }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            HStack(alignment: .bottom, spacing: BookclubSpace.stackSm) {
                Spacer(minLength: 0)

                VStack(alignment: .trailing, spacing: BookclubSpace.stackSm) {
                    if canIssueInvitation {
                        BookclubFloatingAction(
                            systemImage: "person.badge.plus",
                            label: copy.clubInviteAction,
                            size: .compact,
                            tone: .tonal
                        ) {
                            isShowingInvite = true
                        }
                        .disabled(!surfaceCapabilities.allowsMutation(surfaceCapabilities.canInvite))
                        .accessibilityIdentifier("club.invite.open")
                        .accessibilityValue(
                            surfaceCapabilities.isRefreshing
                                ? copy.clubLifecycleRefreshing
                                : ""
                        )
                    }

                    if surfaceCapabilities.canAddClubBook || surfaceCapabilities.canAddPastRead {
                        BookclubFloatingAction(
                            systemImage: "plus",
                            label: copy.clubAddBookAction
                        ) {
                            isShowingBookPicker = true
                        }
                        .disabled(!surfaceCapabilities.allowsMutation(surfaceCapabilities.canAddClubBook || surfaceCapabilities.canAddPastRead))
                        .accessibilityValue(
                            surfaceCapabilities.isRefreshing
                                ? copy.clubLifecycleRefreshing
                                : ""
                        )
                    }
                }
                .zIndex(1)
            }
            .padding(.trailing, BookclubSpace.containerMargin)
            .padding(.top, BookclubSpace.gutter)
            .padding(.bottom, BookclubSpace.stackSm)
        }
        .onAppear {
            guard hasAppeared else {
                hasAppeared = true
                return
            }
            if let cached = service.snapshot(for: clubID) {
                projection.memberships = cached.memberships
                projection.membershipPolicy = cached.membershipPolicy
            }
            Task {
                await refreshClubDetail()
                await loadPastReadReviews()
            }
        }
        .onChange(of: isShowingPastReadReview) { wasPresented, isPresented in
            guard wasPresented, !isPresented else { return }
            Task { await loadPastReadReviews() }
        }
        .onChange(of: projection.lifecycleEventRevision) { _, _ in
            guard let event = projection.lastLifecycleEvent else { return }
            switch event {
            case .returnedClubInstalled(.close):
                closeSheetPresentationPolicy.markAcceptedMutationDismissal()
                isShowingClose = false
            case .returnedClubInstalled(.reopen):
                break
            case .mutationSucceeded(.close):
                isShowingClose = false
                toasts.show(copy.clubCloseSuccess)
            case .mutationSucceeded(.reopen):
                toasts.show(copy.clubReopenSuccess)
            case .accessChanged:
                toasts.show(copy.clubLifecycleAccessChanged)
            case .notFound:
                dismiss()
            case .refreshFailed:
                break
            }
        }
        .onChange(of: lifecycle.phase) { _, phase in
            if phase == .notFound {
                dismiss()
            } else if phase == .accessChanged {
                isShowingClose = false
            }
        }
        .onChange(of: store.clubDataRevision) { _, _ in
            let revision = store.clubDataRefreshRevision(for: clubID)
            guard revision != lastClubDataRefreshRevision else { return }
            lastClubDataRefreshRevision = revision
            let refreshFailed = store.clubDataRefreshFailed(for: clubID)

            // LibraryStore has already applied the personal response and stored any
            // successful post-mutation snapshot. Reconcile this local projection from
            // that cache without starting a second detail fan-out. A detail GET failure
            // leaves the previous valid snapshot in place, which is still safe to draw.
            if let snapshot = service.snapshot(for: clubID) {
                projection.apply(snapshot)
            }
            projection.loadError = refreshFailed ? copy.clubLifecycleRefreshFailed : nil

            // Shared Reading rounds have their own projection and are not part of
            // ClubSnapshot, so the same targeted signal must refresh them as well.
            if isSharedReadingMode {
                Task { await loadSharedReadingOverview() }
            }
        }
        .onChange(of: sharedReadingRounds) { _, updatedRounds in
            guard !isSubmittingSharedReading,
                  let selectedRound = participantSelectionRound,
                  let currentRound = updatedRounds.first(where: { $0.id == selectedRound.id }) else {
                return
            }
            if !sharedReadingRoundNeedsParticipantSelection(
                currentRound,
                viewerMembershipID: club?.viewerMembership?.id
            ) {
                participantSelectionRound = nil
            }
        }
        .onChange(of: isShowingClose) { _, isPresented in
            guard !isPresented else { return }

            if closeSheetPresentationPolicy.consumeDismissal() == .acceptedMutation {
                return
            }

            guard lifecycle.operation == .close,
                  lifecycle.phase == .confirmingClose
                    || lifecycle.phase == .retryableFailure
                    || lifecycle.phase == .deterministicFailure else {
                return
            }
            lifecycle.cancel()
        }
        .onChange(of: leaveCoordinator?.phase) { _, phase in
            switch phase {
            case .succeeded:
                isShowingLeave = false
                leaveCoordinator = nil
            case .ownershipTransferRequired:
                // The leave coordinator refreshed and installed the authoritative
                // projection first. Only now may the existing Plan04 transfer flow
                // be entered; no preview or commit is started here.
                isShowingLeave = false
                leaveCoordinator = nil
                beginOwnershipTransfer()
            default:
                break
            }
        }
        .onChange(of: isShowingLeave) { _, isPresented in
            guard !isPresented else { return }
            if didExplicitlyCancelLeave {
                didExplicitlyCancelLeave = false
                return
            }
            guard let coordinator = leaveCoordinator else { return }
            guard coordinator.canDismiss else {
                isShowingLeave = true
                return
            }
            coordinator.cancel()
            leaveCoordinator = nil
        }
        .sheet(isPresented: $isShowingLeave, onDismiss: {
            if didExplicitlyCancelLeave {
                didExplicitlyCancelLeave = false
                return
            }
            guard let coordinator = leaveCoordinator else { return }
            guard coordinator.canDismiss else {
                isShowingLeave = true
                return
            }
            coordinator.cancel()
            leaveCoordinator = nil
        }) {
            if let coordinator = leaveCoordinator, let currentClub = club {
                ClubLeaveSheet(
                    clubName: currentClub.name,
                    copy: copy,
                    phase: coordinator.phase,
                    failure: coordinator.failure,
                    requiresExplicitResolution: coordinator.requiresExplicitResolution,
                    onConfirm: {
                        await coordinator.confirm()
                    },
                    onRetry: {
                        await coordinator.retry()
                    },
                    onCancel: {
                        didExplicitlyCancelLeave = true
                        coordinator.cancel()
                        isShowingLeave = false
                        leaveCoordinator = nil
                    }
                )
            }
        }
    }
}
