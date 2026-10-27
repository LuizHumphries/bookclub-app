import SwiftUI
import UIKit

extension AppShellView {
    var body: some View {
        // The stack is inside the shell and the tab bar is outside it, so pushing a book
        // slides the screen while the bar stays where the reader left it.
        NavigationStack(path: $navigation.path) {
            ZStack {
                selectedTabView
            }
            .bookclubTabBarInset(tabBarHeight)
            .accessibilityIdentifier("shell")
            .navigationDestination(for: AppRoute.self) { route in
                destination(for: route)
            }
        }
        .modifier(AgeGateModifier(
            authService: authService,
            onSignOut: { await signOutFromShell() },
            // Confirming a 16-17 birth month changes server-side engagement defaults.
            onConfirmed: { await pushSettingsModel.load(language: settings.language) }
        ))
        // Adding a book is a decision about that book, so open its edit screen directly;
        // the search tab remains underneath instead of sending the reader through Library.
        .onChange(of: searchModel.addedBook) { _, added in
            guard let added else { return }
            let entry = store.insert(added)
            _ = searchModel.consumeAddedBook()
            if navigation.selectedTab == .search {
                navigation.open(bookID: entry.id)
            } else {
                navigation.selectedTab = .search
                navigation.open(bookID: entry.id)
            }
        }
        .onChange(of: store.clubs) { _, clubs in
            navigation.reconcilePublishedClubs(clubs)
        }
        .onChange(of: authService.isAuthenticated) { _, isAuthenticated in
            guard !isAuthenticated else { return }
            store.clearPendingMutationJournal()
            searchModel.clearPendingMutationJournal()
            badges.clearForSessionLoss()
            readingGoal.clearForSessionLoss()
            entitlements.clearForSessionLoss()
            readingInsights.clearForSessionLoss()
            libraryImport.clearForSessionLoss()
        }
        .modifier(AppShellPerksLifecycle(authService: authService, entitlements: entitlements,
            readingInsights: readingInsights, libraryImport: libraryImport, navigation: $navigation))
        .onChange(of: authService.currentUser?.id) { _, accountID in
            changelogStep = 0
            badges.bindPendingMutationAccount(accountID)
            store.bindPendingMutationAccount(accountID)
            searchModel.bindPendingMutationAccount(accountID)
        }
        .onReceive(NotificationCenter.default.publisher(for: .bookclubPushDestinationTapped)) { _ in
            handlePendingPushDestination()
        }
        .onReceive(NotificationCenter.default.publisher(
            for: .bookclubBadgeAffectingMutationSucceeded
        )) { _ in
            Task { await badges.refresh() }
        }
        .modifier(AppShellReadingTimeZoneLifecycle(
            refresh: { await refreshReadingTimeZoneAndStreak() },
            load: {
                await badges.loadIfNeeded()
                await refreshReadingTimeZoneAndStreak()
                handlePendingPushDestination()
            }
        ))
        .background {
            BadgeAwardPresentationProbe(
                isWaiting: scenePhase == .active && badges.isAwardPresented && !awardPresentationReady,
                onReady: {
                    awardPresentationReady = true
                }
            )
            .frame(width: 0, height: 0)
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            BookclubTabBar(
                items: [
                    .init(tab: .home, label: copy.tabHome, icon: "house", selectedIcon: "house.fill"),
                    .init(
                        tab: .library,
                        label: copy.tabLibrary,
                        icon: "books.vertical",
                        selectedIcon: "books.vertical.fill"
                    ),
                    .init(
                        tab: .clubs,
                        label: copy.tabClubs,
                        icon: "person.2",
                        selectedIcon: "person.2.fill"
                    ),
                    .init(tab: .search, label: copy.tabSearch, icon: "magnifyingglass"),
                    .init(
                        tab: .account,
                        label: copy.tabAccount,
                        icon: "person.crop.circle",
                        selectedIcon: "person.crop.circle.fill"
                    )
                ],
                selection: Binding(
                    get: { navigation.selectedTab },
                    set: { navigation.selectTab($0) }
                )
            )
            .onPreferenceChange(BookclubTabBarHeightKey.self) { tabBarHeight = $0 }
        }
        .accessibilityHidden(
            (badges.isAwardPresented && awardPresentationReady) || canPresentChangelog
        )
        .overlay {
            if badges.isAwardPresented, awardPresentationReady, !badges.awardQueue.isEmpty {
                BadgeAwardModal(
                    items: badges.awardQueue,
                    copy: BookclubCopy(language: settings.language),
                    onPageAppeared: { id in
                        badges.awardDidAppear(id)
                    },
                    onDone: { presentedIDs in
                        dismissBadgeAward(presentedIDs: presentedIDs)
                    },
                    onViewAll: { presentedIDs in
                        dismissBadgeAward(presentedIDs: presentedIDs, openCollection: true)
                    }
                )
                .zIndex(100)
            }
        }
        .environment(toasts)
        .environment(\.accountCapacityLimits, entitlements.snapshot?.account.limits)
        .environment(\.bookCommunityServices, BookCommunityServices(notes: bookSearchService, safety: clubService.contractService))
        .bookclubToast(toasts, bottomInset: tabBarHeight)
        .overlay {
            if canPresentChangelog {
                ZStack {
                    BookclubColor.sheetScrim
                        .ignoresSafeArea()
                        .contentShape(Rectangle())
                        .onTapGesture { }
                    WhatIsNewModalView(
                        copy: copy,
                        language: settings.language,
                        step: $changelogStep,
                        isAcknowledging: pushSettingsModel.isChangelogAcknowledging,
                        errorMessage: pushSettingsModel.changelogErrorMessage,
                        onAcknowledge: {
                            pushSettingsModel.acknowledgeChangelog(language: settings.language)
                        }
                    )
                }
                .accessibilityAddTraits(.isModal)
                // The scrim is the first beat of the arrival: it darkens, and the card rises
                // under it. Dismissal is deliberately faster, per the motion table.
                .transition(.asymmetric(insertion: .opacity, removal: .opacity))
                .zIndex(90)
            }
        }
        .animation(reduceMotion ? nil : BookclubMotion.standard, value: canPresentChangelog)
        .alert(
            copy.mutationReconciliationTitle,
            isPresented: Binding(
                get: { store.mutationReconciliationRequired },
                set: { store.mutationReconciliationRequired = $0 }
            )
        ) {
            Button(copy.mutationReconciliationAction) {
                Task {
                    let succeeded = await store.reconcileExpiredMutations()
                    if succeeded {
                        searchModel.clearPendingMutationMemoryAfterReconciliation()
                    } else {
                        store.mutationReconciliationRequired = true
                    }
                }
            }
            Button(copy.bookCancel, role: .cancel) {}
        } message: {
            Text(copy.mutationReconciliationMessage)
        }
        .sheet(isPresented: invitationPresentation, onDismiss: {
            if let intentID = presentedInvitationIntentID {
                _ = appLinkCoordinator.handleInvitationSheetDismiss(
                    expectedIntentID: intentID
                )
            }
            presentedInvitationIntentID = nil
        }) {
            if let token = appLinkCoordinator.pendingInvitationToken,
               let intentID = appLinkCoordinator.pendingInvitationIntentID {
                EnterClubView(
                    store: store,
                    initialToken: token,
                    expectedIntentID: intentID,
                    invitationCoordinator: appLinkCoordinator,
                    onCancelled: {
                        // This callback is an explicit tap on Cancel. Identity-check it
                        // just like a swipe so an old sheet cannot clear a replacement.
                        _ = appLinkCoordinator.handleInvitationSheetDismiss(
                            expectedIntentID: intentID
                        )
                    },
                    onRequiresAuthentication: {
                        appLinkCoordinator.preserveInvitationForAuthentication()
                        authService.expireSessionForAuthentication()
                    }
                ) { club in
                    toasts.show(copy.clubJoinedToast(club.visibleName(restrictedFallback: copy.clubRestrictedFallback)))
                    navigation.allowClubInvitation(club.id)
                    navigate(.club(club.id))
                }
                // A second valid link replaces the first without stacking a second
                // sheet. The identity forces the prefilled field to follow that
                // replacement instead of retaining the old State initializer value.
                .id(intentID)
                .environment(\.accountCapacityLimits, entitlements.snapshot?.account.limits)
                .onAppear {
                    // Keep the first intent for the lifetime of this sheet. If a second
                    // link replaces its content, the old sheet's dismissal remains
                    // scoped to the original ID and cannot clear the replacement.
                    if presentedInvitationIntentID == nil {
                        presentedInvitationIntentID = intentID
                    }
                }
            }
        }
    }

    private func refreshReadingTimeZoneAndStreak() async {
        async let capabilities: Void = entitlements.refresh(force: true)
        async let unlockedYears: Void = readingInsights.refreshUnlockedYears()
        await pushSettingsModel.load(language: settings.language)
        await streak.refresh()
        await readingGoal.refresh()
        _ = await (capabilities, unlockedYears)
    }
}

private struct AppShellReadingTimeZoneLifecycle: ViewModifier {
    @Environment(\.scenePhase) private var scenePhase
    let refresh: @MainActor () async -> Void
    let load: @MainActor () async -> Void

    func body(content: Content) -> some View {
        content
            .onReceive(NotificationCenter.default.publisher(for: .NSSystemTimeZoneDidChange)) { _ in
                Task { await refresh() }
            }
            .onChange(of: scenePhase) { _, phase in
                guard phase == .active else { return }
                Task { await refresh() }
            }
            .task { await load() }
    }
}
