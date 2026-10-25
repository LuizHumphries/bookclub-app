import SwiftUI

/// The first screen after signing in. It answers two questions and nothing else: what
/// am I reading, and where is my club. Everything broader is a tab away.
struct HomeView: View {
    let userName: String
    let store: LibraryStore
    var namespace: Namespace.ID?
    let onNavigate: (HomeRoute) -> Void
    let onOpenBook: (String) -> Void
    let onReopenClub: (String, String) async throws -> Void
    let badges: BadgesStore?
    let onOpenBadges: () -> Void
    let streak: StreakStore?
    let readingGoal: ReadingGoalStore?
    let onOpenReadingGoal: () -> Void

    init(
        userName: String,
        store: LibraryStore,
        namespace: Namespace.ID? = nil,
        onNavigate: @escaping (HomeRoute) -> Void,
        onOpenBook: @escaping (String) -> Void,
        onReopenClub: @escaping (String, String) async throws -> Void,
        badges: BadgesStore? = nil,
        onOpenBadges: @escaping () -> Void = {},
        streak: StreakStore? = nil,
        readingGoal: ReadingGoalStore? = nil,
        onOpenReadingGoal: @escaping () -> Void = {},
        greetingHour: Int = Calendar.current.component(.hour, from: Date())
    ) {
        self.userName = userName
        self.store = store
        self.namespace = namespace
        self.onNavigate = onNavigate
        self.onOpenBook = onOpenBook
        self.onReopenClub = onReopenClub
        self.badges = badges
        self.onOpenBadges = onOpenBadges
        self.streak = streak
        self.readingGoal = readingGoal
        self.onOpenReadingGoal = onOpenReadingGoal
        _hour = State(initialValue: greetingHour)
    }

    @Environment(AppSettings.self) private var settings
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    @State private var isShowingFinishCelebration = false
    @State private var finishStats: BookclubCompletionStats?
    @State private var clubPendingReopen: ClubSummary?
    @State private var dayLogModel: StreakDayLogModel?
    @State private var dayLogInFlight = StreakDayLogInFlight()

    /// Read once at initialization so the greeting stays stable during one render.
    @State private var hour: Int

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubPage(
            flow: .page,
            backdrop: .home,
            backdropExtent: .content
        ) {
            greeting

            // The skeleton has to be keyed on "has the first load landed", not on
            // "is a request in flight": `.task` runs *after* the first render, so a
            // screen keyed on `isLoading` paints one frame of zeroed stats and two
            // "you have nothing yet" empty states before the skeleton appears.
            Group {
                if store.isInitialLoad && store.books.isEmpty && store.clubs.isEmpty {
                    HomeLoadingState(label: copy.homeLoading)
                        .transition(.opacity)
                } else {
                    loaded
                        .transition(.opacity)
                }
            }
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: store.isInitialLoad)
        }
        .overlay {
            if isShowingFinishCelebration {
                BookclubFinishCelebration(copy: copy, stats: finishStats) {
                    withAnimation(reduceMotion ? nil : BookclubMotion.standard) {
                        isShowingFinishCelebration = false
                    }
                }
                .transition(.opacity)
            }
        }
        .animation(
            reduceMotion ? nil : BookclubMotion.standard,
            value: isShowingFinishCelebration
        )
        .toolbar(.hidden, for: .navigationBar)
        .task {
            await store.loadIfNeeded()
            if let badges { await badges.loadIfNeeded() }
            if let streak { await streak.refresh() }
            if let readingGoal { await readingGoal.loadIfNeeded() }
        }
        // A progress mutation is also what can extend the streak.
        .onReceive(NotificationCenter.default.publisher(for: .bookclubBadgeAffectingMutationSucceeded)) { _ in
            if let streak { Task { await streak.refresh() } }
            if let readingGoal { Task { await readingGoal.refresh() } }
        }
        .sheet(item: $dayLogModel) { model in
            StreakDayLogSheet(
                model: model,
                copy: copy,
                dateLabel: streakDayLabel(model.day, language: settings.language)
            )
        }
        .sheet(item: $clubPendingReopen) { club in
            HomeClubReopenSheet(
                club: club,
                copy: copy,
                onReopen: onReopenClub
            )
        }
    }

    private func openDayLog(_ day: CalendarDay, streak: StreakStore) {
        guard StreakDayKind.classify(day, today: streak.today).isLoggable else { return }
        // Only records the reader is actively reading can take a page.
        let reading = store.books.filter { $0.status == .reading }
        let openToday = streak.today
        let profileZone = streak.stats?.timeZone
        dayLogModel = StreakDayLogModel(
            day: day, today: openToday, books: reading, mode: .pagesRead,
            todayAtSubmit: { StreakDayLogClock.todayAtSubmit(openToday: openToday, profileTimeZone: profileZone, now: Date()) }
        ) { id, page, readAt in
            try await dayLogInFlight.run(id) {
                let updated = try await store.setPage(page, readAt: readAt, for: id)
                return updated?.record?.activityDayReason
            }
        }
    }

    @ViewBuilder
    private var loaded: some View {
        ReadingStats(store: store, copy: copy) { onNavigate(.library(filter: $0)) }

        if let streak, streak.stats != nil || streak.hasLoadFailure {
            StreakCalendarSection(store: streak, copy: copy, language: settings.language) { day in
                openDayLog(day, streak: streak)
            }
        }

        if let readingGoal {
            ReadingGoalHomeCard(store: readingGoal, copy: copy, onOpen: onOpenReadingGoal)
        }

        HomeReadingCarousel(
            readings: store.homeReadings,
            store: store,
            copy: copy,
            namespace: namespace,
            onNavigateToSearch: { onNavigate(.search) },
            onOpenBook: onOpenBook,
            onFinish: { stats in
                finishStats = stats
                isShowingFinishCelebration = true
            }
        )

        HomeClubCarousel(
            clubs: store.homeClubs,
            copy: copy,
            onNavigateToCreate: { onNavigate(.createClub) },
            onOpenClub: { onNavigate(.club($0)) },
            onRequestReopen: { clubPendingReopen = $0 }
        )

        if let badges {
            BadgesHomePreview(store: badges, copy: copy, onOpen: onOpenBadges)
        }
    }

    /// Two lines: the hour talks first, quietly, and the reader's own name is the
    /// headline. One name in cobalt is the whole masthead of this app.
    private var greeting: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.zero) {
            Text(homeGreetingText(copy: copy, readings: store.homeReadings, hour: hour))
                .bookclubText(.bodyLg)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .lineLimit(1)

            BookclubIdentityName(name: userName, color: BookclubColor.primary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
