import SwiftUI
import UIKit

extension AppShellView {
    @ViewBuilder
    func destination(for route: AppRoute) -> some View {
        switch route {
        case let .book(id):
            UserBookView(bookID: id, store: store, namespace: covers, plannedYearBase: streak.today.year)
                .bookclubZoomDestination(id: id, in: covers)
                .bookclubTabBarInset(tabBarHeight)
        case let .searchBook(id):
            BookSearchDetailRouteView(itemID: id, model: searchModel)
                .bookclubTabBarInset(tabBarHeight)
        case let .bookDetails(id):
            if let book = store.book(id: id)?.book {
                BookSearchDetailView(item: BookSearchItem(book: book), model: searchModel)
                    .bookclubTabBarInset(tabBarHeight)
            }
        case .createClub:
            CreateClubView(store: store) { id in
                navigation.path = [.club(id)]
            }
            .bookclubTabBarInset(tabBarHeight)
        case let .club(id):
            ClubDetailView(
                clubID: id,
                store: store,
                service: clubService,
                bookSearchService: bookSearchService,
                onOpenClubBook: { bookID in
                    navigation.path.append(.clubBook(club: id, book: bookID))
                },
                onOpenMembers: {
                    navigation.path.append(.clubMembers(id))
                },
                onDeparted: {
                    navigation.markClubDeparted(id)
                }
            )
            .bookclubTabBarInset(tabBarHeight)
        case let .clubMembers(id):
            ClubMembersView(
                clubID: id,
                service: clubService,
                onDeparted: {
                    store.removeClub(id: id)
                    navigation.markClubDeparted(id)
                },
                onMemberCountChanged: { store.updateClubMemberCount(id: id, count: $0) }
            )
                .bookclubTabBarInset(tabBarHeight)
        case let .clubBook(clubID, bookID):
            ClubVaultView(
                clubID: clubID,
                clubBookID: bookID,
                store: store,
                service: clubService,
                bookSearchService: bookSearchService
            )
            .bookclubTabBarInset(tabBarHeight)
        case let .reactions(route):
            ReactionsView(
                route: route,
                store: store,
                service: clubService,
                viewerName: authService.currentUser?.displayName,
                viewerPreset: authService.currentUser?.avatarPreset
            )
                .bookclubTabBarInset(tabBarHeight)
        case let .clubInvitations(id):
            ClubInvitationsView(
                clubID: id,
                service: clubService,
                onClubUpdated: { club in
                    store.updateClubProjection(club)
                }
            )
            .bookclubTabBarInset(tabBarHeight)
        case let .sharedReading(id):
            let snapshot = clubService.snapshot(for: id)
            SharedReadingView(
                clubID: id,
                club: snapshot?.club,
                books: snapshot?.books ?? [],
                store: store,
                service: clubService
            )
            .bookclubTabBarInset(tabBarHeight)
        case .badges:
            BadgesView(store: badges)
                .bookclubTabBarInset(tabBarHeight)
        case .advancedStats:
            if entitlements.snapshot?.perks.advancedStats == true { AdvancedStatsView(store: readingInsights).bookclubTabBarInset(tabBarHeight) }
        case .retrospectiva:
            if readingInsights.canOpenRetrospectiva {
                RetrospectivaView(store: readingInsights, shareIdentity: authService.currentUser?.name?.trimmingCharacters(in: .whitespacesAndNewlines))
                    .bookclubTabBarInset(tabBarHeight)
            }
        case .libraryImport:
            if entitlements.snapshot?.perks.libraryImport == true { LibraryImportView(store: libraryImport).bookclubTabBarInset(tabBarHeight) }
        case .readingGoal:
            ReadingGoalView(store: readingGoal, onOpenBook: open)
                .bookclubTabBarInset(tabBarHeight)
        }
    }

    func navigate(_ route: HomeRoute) {
        navigation.navigate(route)
    }

    func open(bookID: String) {
        navigation.open(bookID: bookID)
    }

    func handlePendingPushDestination() {
        guard let destination = PushNotificationCoordinator.shared.consumePendingDestination() else { return }
        switch destination {
        case .home:
            navigation.selectTab(.home)
        case let .club(clubID):
            navigation.navigate(.club(clubID))
        case let .clubBook(clubID, clubBookID):
            guard !navigation.departedClubIDs.contains(clubID) else { return }
            navigation.selectedTab = .clubs
            navigation.path = [
                .club(clubID),
                .clubBook(club: clubID, book: clubBookID)
            ]
        case let .userBook(userBookID):
            navigation.selectedTab = .library
            navigation.open(bookID: userBookID)
        }
    }

    /// BadgeAwardModal calls this only after its card and stationary scrim have finished
    /// exiting. Advancing here lets the store retain any awards that arrived during the
    /// celebration and prevents a new modal from racing the old frame.
    func dismissBadgeAward(
        presentedIDs: [String],
        openCollection: Bool = false
    ) {
        awardPresentationReady = false
        badges.dismissAwardPresentation(ids: presentedIDs)
        badges.advanceAwardQueue()
        if openCollection {
            navigation.path = [.badges]
        }
    }

    func reopenClubFromHome(
        clubID: String,
        mutationID: String
    ) async throws {
        let reopened = try await clubService.reopenClub(
            id: clubID,
            mutationID: mutationID
        )
        // The accepted command projection wins before any eventually consistent list
        // response. A failed reload must not put the lock back on this Home card.
        store.updateClubProjection(reopened)
        _ = await store.reload()
        toasts.show(copy.clubReopenSuccess)
    }
}
