import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

// MARK: - Club transport

/// The Clubs tab can make a local decision from the complete list already loaded for
/// the reader. Other entry points retain the server-side limit response as their final
/// authority.
///
/// The Free Policy gives each user two Open owned Clubs and two total Memberships. A
/// Closed Club frees an open-owned place but its Owner Membership still counts toward
/// the total, so the loaded list (every Membership, open or closed) is the input.
enum ClubFreePolicy {
    static let maxOpenOwnedClubs = 2
    static let maxTotalMemberships = 2
}

/// Creating a Club adds an owned Club and a Membership; either limit blocks it.
func isClubCreationBlockedByFreeLimit(clubs: [ClubSummary]) -> Bool {
    let openOwned = clubs.filter { $0.isOwner && $0.state == .open }.count
    return openOwned >= ClubFreePolicy.maxOpenOwnedClubs
        || clubs.count >= ClubFreePolicy.maxTotalMemberships
}

/// Entering a Club by invitation adds one Membership, so only the total limit applies.
func isClubEntryBlockedByFreeLimit(clubs: [ClubSummary]) -> Bool {
    clubs.count >= ClubFreePolicy.maxTotalMemberships
}

/// The native, content-sized explanation shown when a Clubs-tab create or enter action
/// reaches the Free-tier limit. Artwork is decorative; all copy and the Coming soon tag
/// remain native so they can follow language, Dynamic Type, and accessibility settings.
struct ClubCreationLimitSheet: View {
    let copy: BookclubCopy

    @Environment(\.dismiss) private var dismiss
    @State private var contentHeight: CGFloat = 0

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
                ZStack(alignment: .topTrailing) {
                    Image("ClubLimitComingSoon")
                        .resizable()
                        .scaledToFit()
                        .frame(maxWidth: .infinity)
                        .accessibilityHidden(true)

                    HStack(spacing: BookclubSpace.micro) {
                        Image(systemName: "sparkles")
                            .bookclubIcon(BookclubIcon.xs)
                            .accessibilityHidden(true)
                        Text(copy.clubLimitSheetTag)
                            .bookclubText(.labelSm)
                    }
                    .foregroundStyle(BookclubColor.onPrimaryFixedVariant)
                    .padding(.horizontal, BookclubSpace.s1)
                    .padding(.vertical, BookclubSpace.tightGap)
                    .background(BookclubColor.primaryFixed, in: Capsule())
                    .padding(BookclubSpace.s1)
                    .accessibilityElement(children: .combine)
                }

                Text(copy.clubLimitSheetTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
                    .accessibilityAddTraits(.isHeader)

                Text(copy.clubLimitSheetBody)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                Text(copy.clubLimitSheetTiming)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                Button {
                    dismiss()
                } label: {
                    Text(copy.clubLimitSheetCTA)
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
                .accessibilityLabel(copy.clubLimitSheetCTA)
            }
            .padding(.horizontal, BookclubSpace.pageHorizontalInset)
            .padding(.top, BookclubSpace.stackMd)
            .padding(.bottom, BookclubSpace.stackLg)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background {
                GeometryReader { proxy in
                    Color.clear.preference(
                        key: ClubCreationLimitSheetContentHeightKey.self,
                        value: proxy.size.height
                    )
                }
            }
        }
        .scrollIndicators(.hidden)
        .background(BookclubColor.surface.ignoresSafeArea())
        .onPreferenceChange(ClubCreationLimitSheetContentHeightKey.self) { height in
            contentHeight = height
        }
        .bookclubContentSizedSheet(contentHeight: contentHeight)
    }
}

struct ClubCreationLimitSheetContentHeightKey: PreferenceKey {
    static let defaultValue: CGFloat = 0

    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) {
        value = max(value, nextValue())
    }
}

/// The in-picker explanation shown when a Club has reached its available-book limit.
/// The artwork is decorative; the localized tag and copy remain native and readable
/// with Dynamic Type and VoiceOver.
struct ClubBookLimitExplanation: View {
    let copy: BookclubCopy

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
            ZStack(alignment: .topTrailing) {
                Image("ClubBookLimitComingSoon")
                    .resizable()
                    .scaledToFit()
                    .frame(maxWidth: .infinity)
                    .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.cover, style: .continuous))
                    .accessibilityHidden(true)

                HStack(spacing: BookclubSpace.micro) {
                    Image(systemName: "sparkles")
                        .bookclubIcon(BookclubIcon.xs)
                        .accessibilityHidden(true)
                    Text(copy.clubLimitSheetTag)
                        .bookclubText(.labelSm)
                }
                .foregroundStyle(BookclubColor.onPrimaryFixedVariant)
                .padding(.horizontal, BookclubSpace.s1)
                .padding(.vertical, BookclubSpace.tightGap)
                .background(BookclubColor.primaryFixed, in: Capsule())
                .padding(BookclubSpace.s1)
                .accessibilityElement(children: .combine)
            }

            Text(copy.clubBookLimitTitle)
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)

            Text(copy.clubBookLimitBody)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            Text(copy.clubBookLimitTiming)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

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

    /// The two ways into a club, read as one lockup on a single baseline: the tonal pill
    /// for a link someone sent you, then the prominent create action. The pill carries the
    /// resting floating elevation so it separates from the scrolling list the way the
    /// squircle does instead of looking pasted on. Accessibility text sizes stack them,
    /// because by then the label needs more width than the row can spare.
    private var floatingActions: some View {
        HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
            Spacer(minLength: 0)

            if dynamicTypeSize.isBookclubAccessibilitySize {
                VStack(alignment: .trailing, spacing: BookclubSpace.stackSm) {
                    enterClubAction
                    createClubAction
                }
            } else {
                enterClubAction
                createClubAction
            }
        }
        .zIndex(1)
    }

    private var enterClubAction: some View {
        Button {
            if isClubEntryBlockedByFreeLimit(clubs: store.clubs) {
                isShowingClubLimit = true
            } else {
                isShowingEnterClub = true
            }
        } label: {
            Label(copy.clubEnterAction, systemImage: "link")
        }
        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
        .bookclubShadow(BookclubShadow.level1)
        .accessibilityLabel(copy.clubsEnterAccessibility)
    }

    private var createClubAction: some View {
        Group {
            if isClubCreationBlockedByFreeLimit(clubs: store.clubs) {
                Button {
                    isShowingClubLimit = true
                } label: {
                    createClubActionLabel
                }
            } else {
                NavigationLink(value: AppRoute.createClub) {
                    createClubActionLabel
                }
            }
        }
        .buttonStyle(BookclubFloatingActionStyle(size: .prominent))
        .accessibilityLabel(copy.clubsCreateAccessibility)
        .accessibilityIdentifier("club.create.open")
    }

    private var createClubActionLabel: some View {
        BookclubFloatingActionLabel(
            systemImage: "plus",
            size: .prominent
        )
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
            floatingActions
                .padding(.trailing, BookclubSpace.containerMargin)
                .padding(.top, BookclubSpace.gutter)
                .padding(.bottom, BookclubSpace.stackSm)
        }
        .task { await store.loadIfNeeded() }
    }
}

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

struct ClubsLoadingState: View {
    let label: String

    var body: some View {
        VStack(spacing: BookclubSpace.gutter) {
            ForEach(0..<3, id: \.self) { _ in
                BookclubCard(padding: BookclubSpace.cardPadding) {
                    HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                        BookclubSkeletonCover()
                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            BookclubSkeletonLine(.headlineSm)
                            BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                            BookclubSkeletonLine(.bodyMd)
                                .padding(.top, BookclubSpace.s1)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }
            }
        }
        .bookclubSkeleton(label: label)
    }
}

struct ClubRow: View {
    let club: ClubSummary
    let copy: BookclubCopy
    let joinFeedbackToken: UUID?
    let onJoinFeedbackConsumed: (UUID) -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var joinScale: CGFloat = 1

    private var displayName: String {
        club.isRestricted ? copy.clubRestrictedFallback : club.name
    }

    private var stateLabel: String {
        switch club.state {
        case .open: return copy.clubOpen
        case .closed, .unknown: return copy.clubClosed
        }
    }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                if let reading = club.reading {
                    BookclubCover(title: reading.book.title, url: reading.book.coverURL, size: .sm)
                } else {
                    BookclubCoverPlaceholder(size: .sm)
                }

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(displayName)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(
                        club.memberCount > 0
                            ? (club.isOwner
                                ? "\(copy.clubMemberCount(club.memberCount)) · \(copy.clubOwnerBadge)"
                                : copy.clubMemberCount(club.memberCount))
                            : stateLabel
                    )
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                    if let reading = club.reading {
                        Text(reading.book.title)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .lineLimit(1)
                            .padding(.top, BookclubSpace.s1)
                    } else {
                        Text(club.bookCount == 0 ? copy.clubNoBooksYet : copy.clubNoBookYet)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .padding(.top, BookclubSpace.s1)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)

            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .scaleEffect(joinScale)
        .task(id: joinFeedbackToken) {
            guard let joinFeedbackToken else { return }
            if reduceMotion {
                joinScale = 1
                onJoinFeedbackConsumed(joinFeedbackToken)
                return
            }

            joinScale = BookclubMotion.clubJoinInitialScale
            withAnimation(BookclubMotion.burst) {
                joinScale = 1
            }
            try? await Task.sleep(for: .seconds(BookclubMotion.durationBurst))
            guard !Task.isCancelled else { return }
            onJoinFeedbackConsumed(joinFeedbackToken)
        }
    }
}

// MARK: - Create
