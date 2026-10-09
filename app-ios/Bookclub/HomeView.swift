import SwiftUI

/// Routing lives in the shell, so this view stays presentational.
enum HomeRoute: Hashable {
    case search
    case library(filter: LibraryFilter)
    case createClub
    case club(String)
}

internal func homeGreetingText(copy: BookclubCopy, readings: [LibraryBook], hour: Int) -> String {
    if let activeReading = readings.first(where: { $0.status == .reading || $0.status == .paused }) {
        return copy.homeGreetingResume(activeReading.title)
    }
    return copy.homeGreeting(at: hour)
}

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
        }
        // A progress mutation is also what can extend the streak.
        .onReceive(NotificationCenter.default.publisher(for: .bookclubBadgeAffectingMutationSucceeded)) { _ in
            guard let streak else { return }
            Task { await streak.refresh() }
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

/// The compact Home page marker stays beside a section title and disappears when the
/// section has no meaningful paging choice. The title remains the accessibility heading.
private struct HomeCarouselHeader: View {
    let title: String
    let count: Int?
    let pageIndex: Int?
    let pageCount: Int?
    let pageAccessibility: String?
    let onAdjust: ((AccessibilityAdjustmentDirection) -> Void)?

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.stackSm) {
            HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.s1) {
                Text(title)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)
                    .accessibilityAddTraits(.isHeader)

                if pageCount == nil, let count {
                    Text(verbatim: String(count))
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurface.opacity(BookclubEmphasis.sectionHeaderCountOpacity))
                        .monospacedDigit()
                }
            }

            Spacer(minLength: 0)

            if let pageIndex, let pageCount, pageCount > 1 {
                HStack(spacing: BookclubSpace.micro) {
                    ForEach(0..<pageCount, id: \.self) { index in
                        Circle()
                            .fill(
                                index == pageIndex
                                    ? BookclubColor.onSurface
                                    : BookclubColor.onSurfaceVariant.opacity(
                                        BookclubEmphasis.homeCarouselInactiveDotOpacity
                                    )
                            )
                            .frame(
                                width: BookclubCoverMetric.compactTitleInset,
                                height: BookclubCoverMetric.compactTitleInset
                            )
                    }
                }
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(pageAccessibility ?? "")
                .accessibilityAdjustableAction { direction in
                    onAdjust?(direction)
                }
            }
        }
    }
}

private struct HomeReadingCarousel: View {
    let readings: [LibraryBook]
    let store: LibraryStore
    let copy: BookclubCopy
    var namespace: Namespace.ID?
    let onNavigateToSearch: () -> Void
    let onOpenBook: (String) -> Void
    let onFinish: (BookclubCompletionStats) -> Void

    @State private var selectedID: String?

    private var itemIDs: [String] { readings.map(\.id) }

    private var selectedIndex: Int {
        guard let selectedID, let index = itemIDs.firstIndex(of: selectedID) else { return 0 }
        return index
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            header
            content
        }
        .onAppear(perform: reconcileSelection)
        .onChange(of: itemIDs) { _, _ in reconcileSelection() }
    }

    private var header: some View {
        let adjust: ((AccessibilityAdjustmentDirection) -> Void)? = readings.count > 1
            ? { direction in moveSelection(direction) }
            : nil
        return HomeCarouselHeader(
            title: copy.homeReadingSection,
            count: readings.count,
            pageIndex: readings.count > 1 ? selectedIndex : nil,
            pageCount: readings.count > 1 ? readings.count : nil,
            pageAccessibility: readings.count > 1
                ? copy.homeCarouselPageAccessibility(selectedIndex + 1, readings.count)
                : nil,
            onAdjust: adjust
        )
    }

    @ViewBuilder
    private var content: some View {
        if readings.isEmpty {
            BookclubEmptyState(
                title: copy.homeNoReadingTitle,
                message: copy.homeNoReadingBody,
                glyph: "book.closed",
                accent: .cobalt
            ) {
                Button(copy.addFirstBook, action: onNavigateToSearch)
                    .buttonStyle(
                        BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false)
                    )
            }
            .withSideArt(.reading)
        } else if readings.count == 1, let reading = readings.first {
            readingCard(reading)
        } else {
            readingPager
        }
    }

    private func readingCard(_ reading: LibraryBook) -> some View {
        ReadingCard(
            reading: reading,
            store: store,
            copy: copy,
            namespace: namespace,
            onOpen: { onOpenBook(reading.id) },
            onFinish: onFinish
        )
    }

    private var readingPager: some View {
        ScrollView(.horizontal) {
            HStack(alignment: .top, spacing: BookclubSpace.zero) {
                ForEach(readings) { reading in
                    readingCard(reading)
                        // Each page slot stays the full container width so paging keeps
                        // snapping cleanly; the card is inset within it so its soft
                        // shadow blurs into the gutter instead of being clipped square
                        // by the scroll bounds or covered by the next card's edge.
                        .padding(.horizontal, BookclubSpace.gutter)
                        .containerRelativeFrame(.horizontal)
                        .accessibilityHidden(reading.id != selectedID)
                        .id(reading.id)
                }
            }
            .scrollTargetLayout()
        }
        .scrollIndicators(.hidden)
        // Let the card shadow render past the scroll frame; otherwise the blur is
        // clipped to a hard rectangle on every edge.
        .scrollClipDisabled()
        .scrollTargetBehavior(.paging)
        .scrollPosition(id: $selectedID, anchor: .leading)
        .accessibilityElement(children: .contain)
    }

    private func reconcileSelection() {
        guard !itemIDs.isEmpty else {
            selectedID = nil
            return
        }
        if let selectedID, itemIDs.contains(selectedID) { return }
        selectedID = itemIDs[0]
    }

    private func moveSelection(_ direction: AccessibilityAdjustmentDirection) {
        guard itemIDs.count > 1 else { return }
        let next: Int
        switch direction {
        case .increment:
            next = min(selectedIndex + 1, itemIDs.count - 1)
        case .decrement:
            next = max(selectedIndex - 1, 0)
        @unknown default:
            return
        }
        selectedID = itemIDs[next]
    }
}

private struct HomeClubCarousel: View {
    let clubs: [ClubSummary]
    let copy: BookclubCopy
    let onNavigateToCreate: () -> Void
    let onOpenClub: (String) -> Void
    let onRequestReopen: (ClubSummary) -> Void

    @State private var selectedID: String?

    private var itemIDs: [String] { clubs.map(\.id) }

    private var selectedIndex: Int {
        guard let selectedID, let index = itemIDs.firstIndex(of: selectedID) else { return 0 }
        return index
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            header
            content
        }
        .onAppear(perform: reconcileSelection)
        .onChange(of: itemIDs) { _, _ in reconcileSelection() }
    }

    private var header: some View {
        let adjust: ((AccessibilityAdjustmentDirection) -> Void)? = clubs.count > 1
            ? { direction in moveSelection(direction) }
            : nil
        return HomeCarouselHeader(
            title: copy.homeClubSection,
            count: clubs.count,
            pageIndex: clubs.count > 1 ? selectedIndex : nil,
            pageCount: clubs.count > 1 ? clubs.count : nil,
            pageAccessibility: clubs.count > 1
                ? copy.homeCarouselPageAccessibility(selectedIndex + 1, clubs.count)
                : nil,
            onAdjust: adjust
        )
    }

    @ViewBuilder
    private var content: some View {
        if clubs.isEmpty {
            BookclubEmptyState(
                title: copy.noClubsTitle,
                message: copy.noClubsBody,
                glyph: "person.2",
                accent: .lagoon
            ) {
                Button(copy.clubsCreateAction, action: onNavigateToCreate)
                    .buttonStyle(
                        BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false)
                    )
            }
            .withSideArt(.club)
        } else if clubs.count == 1, let club = clubs.first {
            clubCard(club)
        } else {
            clubPager
        }
    }

    private func clubCard(_ club: ClubSummary) -> some View {
        ClubPaceCard(
            club: club,
            copy: copy,
            onOpen: { onOpenClub(club.id) },
            onRequestReopen: { onRequestReopen(club) }
        )
    }

    private var clubPager: some View {
        ScrollView(.horizontal) {
            HStack(alignment: .top, spacing: BookclubSpace.zero) {
                ForEach(clubs) { club in
                    clubCard(club)
                        // Each page slot stays the full container width so paging keeps
                        // snapping cleanly; the card is inset within it so its soft
                        // shadow blurs into the gutter instead of being clipped square
                        // by the scroll bounds or covered by the next card's edge.
                        .padding(.horizontal, BookclubSpace.gutter)
                        .containerRelativeFrame(.horizontal)
                        .accessibilityHidden(club.id != selectedID)
                        .id(club.id)
                }
            }
            .scrollTargetLayout()
        }
        .scrollIndicators(.hidden)
        // Let the card shadow render past the scroll frame; otherwise the blur is
        // clipped to a hard rectangle on every edge.
        .scrollClipDisabled()
        .scrollTargetBehavior(.paging)
        .scrollPosition(id: $selectedID, anchor: .leading)
        .accessibilityElement(children: .contain)
    }

    private func reconcileSelection() {
        guard !itemIDs.isEmpty else {
            selectedID = nil
            return
        }
        if let selectedID, itemIDs.contains(selectedID) { return }
        selectedID = itemIDs[0]
    }

    private func moveSelection(_ direction: AccessibilityAdjustmentDirection) {
        guard itemIDs.count > 1 else { return }
        let next: Int
        switch direction {
        case .increment:
            next = min(selectedIndex + 1, itemIDs.count - 1)
        case .decrement:
            next = max(selectedIndex - 1, 0)
        @unknown default:
            return
        }
        selectedID = itemIDs[next]
    }
}

struct BadgesHomePreview: View {
    let store: BadgesStore
    let copy: BookclubCopy
    let onOpen: () -> Void
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private var usesStackedFeature: Bool {
        dynamicTypeSize.isBookclubAccessibilitySize
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            HStack(alignment: .firstTextBaseline) {
                BookclubSectionHeader(title: copy.badgesTitle)
                Spacer(minLength: BookclubSpace.s1)
                if store.hasLoaded && !store.items.isEmpty {
                    Button(copy.badgeViewAll) { onOpen() }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                        .frame(minHeight: BookclubSpace.tapTarget)
                }
            }

            if store.isInitialLoading {
                BookclubCard(padding: 0) {
                    HStack(spacing: BookclubSpace.s2) {
                        Circle()
                            .fill(BookclubColor.surfaceContainerHigh)
                            .frame(width: BookclubMotion.homeBadgeArt, height: BookclubMotion.homeBadgeArt)
                        VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                            BookclubSkeletonLine(.headlineSm)
                            BookclubSkeletonLine(.labelSm, width: 150)
                        }
                    }
                    .padding(.horizontal, BookclubSpace.s2)
                    .padding(.vertical, BookclubSpace.stackSm)
                }
                .bookclubSkeleton(label: copy.badgesLoading)
            } else if case .failed = store.state, store.items.isEmpty {
                BookclubNotice(text: copy.badgesFailedBody, isError: true)
            } else if store.state == .sessionLost {
                BookclubNotice(text: copy.badgesFailedBody, isError: true)
            } else {
                if case .failed = store.state {
                    BookclubNotice(text: copy.badgesFailedBody, isError: true)
                }
                Button(action: onOpen) {
                    featureContent
                    .padding(.horizontal, BookclubSpace.s2)
                    .padding(.vertical, BookclubSpace.stackSm)
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .buttonStyle(BookclubPressStyle())
                .accessibilityLabel(
                    store.featuredItem.map { item in
                        copy.badgeAccessibilityLabel(
                            id: item.id,
                            fallbackTitle: item.title,
                            description: item.description,
                            earned: true,
                            threshold: item.threshold,
                            earnedAt: item.earnedAt,
                            displayState: .earned
                        )
                    } ?? copy.badgeExploreInvitation
                )
                .background(BookclubColor.surfaceContainerLowest)
                .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
                .bookclubShadow(.level1)
            }
        }
    }

    @ViewBuilder
    private var featureContent: some View {
        if usesStackedFeature {
            VStack(alignment: .leading, spacing: BookclubSpace.s2) {
                HStack {
                    Spacer(minLength: 0)
                    featureCoin
                    Spacer(minLength: 0)
                }
                HStack(alignment: .center, spacing: BookclubSpace.s2) {
                    featureCopy
                    Spacer(minLength: BookclubSpace.s1)
                    featureChevron
                }
            }
        } else {
            HStack(spacing: BookclubSpace.s2) {
                featureCoin
                featureCopy
                Spacer(minLength: BookclubSpace.s1)
                featureChevron
            }
        }
    }

    @ViewBuilder
    private var featureCoin: some View {
        if let item = store.featuredItem {
            BookclubAchievementMedallion(
                item: item,
                copy: copy,
                size: BookclubMotion.homeBadgeArt,
                familyProgress: store.families.first(where: { $0.family == item.family }),
                continuouslyRotates: true
            )
            .accessibilityHidden(true)
        } else {
            BadgeDecorativePreview(size: BookclubMotion.homeBadgeArt)
                .accessibilityHidden(true)
        }
    }

    @ViewBuilder
    private var featureCopy: some View {
        if let item = store.featuredItem {
            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                Text(copy.badgeTitle(id: item.id, fallback: item.title))
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.primary)
                    .fixedSize(horizontal: false, vertical: true)
                Text(copy.badgeFeaturedInvitation)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }
        } else {
            Text(copy.badgeExploreInvitation)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
        }
    }

    private var featureChevron: some View {
        Image(systemName: "chevron.right")
            .bookclubIcon(BookclubIcon.sm)
            .foregroundStyle(BookclubColor.onSurfaceVariant)
    }
}

/// Decorative Home artwork for a reader with no earned badge. It never receives a
/// BadgeDefinition, so the preview cannot imply an award or invent a server state.
private struct BadgeDecorativePreview: View {
    let size: CGFloat

    private static let assetIDs = [
        "alpha_tester",
        "first_book_added", "first_club_created", "first_club_joined", "first_book_completed",
        "first_club_book_completed", "first_reaction", "first_annotation", "library_books_2", "library_books_5", "reading_books_2",
        "duration_under_1_day"
    ]

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scenePhase
    @State private var assetIndex = 0
    @State private var turn = 0.0

    var body: some View {
        ZStack {
            Image(Self.assetIDs[assetIndex])
                .resizable()
                .scaledToFit()
            Circle()
                .fill(
                    LinearGradient(
                        colors: [
                            BookclubColor.onGradient.opacity(BookclubMotion.badgeLightOpacity),
                            .clear,
                            BookclubColor.primary.opacity(BookclubMotion.badgeSecondaryLightOpacity)
                        ],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                )
                .blendMode(.screen)
                .allowsHitTesting(false)
        }
        .frame(width: size, height: size)
            .rotation3DEffect(.degrees(turn), axis: (x: 0, y: 1, z: 0), perspective: 0.24)
            .task(id: "\(scenePhase)-\(reduceMotion)") {
                await cycleArtwork()
            }
            .onDisappear {
                var transaction = Transaction()
                transaction.disablesAnimations = true
                withTransaction(transaction) { turn = 0 }
            }
    }

    private func cycleArtwork() async {
        resetTurnWithoutAnimation()
        defer { resetTurnWithoutAnimation() }
        guard !reduceMotion, scenePhase == .active else { return }
        while !Task.isCancelled {
            do {
                try await Task.sleep(for: .seconds(BookclubMotion.badgePreviewPauseDuration))
                guard !Task.isCancelled else { return }
                withAnimation(.easeIn(duration: BookclubMotion.badgeTurnDuration / 2)) {
                    turn = 90
                }
                try await Task.sleep(for: .seconds(BookclubMotion.badgeTurnDuration / 2))
                guard !Task.isCancelled else { return }
                var next = assetIndex
                while next == assetIndex, Self.assetIDs.count > 1 {
                    next = Int.random(in: 0..<Self.assetIDs.count)
                }
                assetIndex = next
                withAnimation(.easeOut(duration: BookclubMotion.badgeTurnDuration / 2)) {
                    turn = 360
                }
                try await Task.sleep(for: .seconds(BookclubMotion.badgeTurnDuration / 2))
                var transaction = Transaction()
                transaction.disablesAnimations = true
                withTransaction(transaction) { turn = 0 }
            } catch {
                return
            }
        }
    }

    private func resetTurnWithoutAnimation() {
        var transaction = Transaction()
        transaction.disablesAnimations = true
        withTransaction(transaction) { turn = 0 }
    }
}

// MARK: - Reading

/// The book being read, kept short enough that the rest of Home fits under it.
///
/// It is two things stacked: the book, which opens it, and a mint strip along the
/// bottom carrying the dial. Splitting them is what keeps "open this book" and "I read
/// twelve more pages" from being the same tap.
///
/// The dial is the only place the page count is drawn. A bar above it saying the same
/// thing in a second shape was two answers to one question.
private struct ReadingCard: View {
    let reading: LibraryBook
    let store: LibraryStore
    let copy: BookclubCopy
    var namespace: Namespace.ID?
    let onOpen: () -> Void
    let onFinish: (BookclubCompletionStats) -> Void

    @Environment(BookclubToastCenter.self) private var toasts

    @State private var isEditingPage = false
    @State private var errorMessage: String?

    var body: some View {
        VStack(spacing: 0) {
            Button(action: onOpen) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    cover

                    VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                        Text(reading.title)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .multilineTextAlignment(.leading)
                            .fixedSize(horizontal: false, vertical: true)

                        Text(reading.author)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .multilineTextAlignment(.leading)
                            .fixedSize(horizontal: false, vertical: true)

                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .padding(BookclubSpace.cardPaddingLg)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(BookclubColor.surfaceContainerLowest)
            }
            .buttonStyle(BookclubPressStyle())

            updateStrip

            if let errorMessage {
                BookclubNotice(text: errorMessage, tone: .error)
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .bookclubShadow(.level2)
        .sheet(isPresented: $isEditingPage) {
            BookPageSheet(entry: reading, copy: copy) { page, finish, readAt in
                await save(page: page, readAt: readAt, finishing: finish)
            }
            .bookclubSheet([.large])
        }
    }

    private func save(page: Int, readAt: PartialDate?, finishing: Bool) async -> Bool {
        errorMessage = nil
        do {
            var updated = try await store.setPage(page, readAt: readAt, for: reading.id)
            if finishing, updated?.isFinished != true {
                updated = try await store.transition(id: reading.id, to: .complete)
            }
            if let updated, updated.isFinished {
                onFinish(BookclubCompletionStats(entry: updated))
            } else {
                toasts.show(copy.savedToast)
            }
            return true
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.bookUpdateFailed)
            return false
        }
    }

    @ViewBuilder
    private var cover: some View {
        let art = BookclubCover(title: reading.title, url: reading.coverURL, size: .hero)

        if let namespace {
            art.bookclubZoomSource(id: reading.id, in: namespace)
        } else {
            art
        }
    }

    /// Mint, because everything about a page count is reading progress. The dial is the
    /// tap; the sentence beside it is what the tap is for.
    private var updateStrip: some View {
        let accent = BookclubAccent.forKey(reading.title)

        return Button {
            isEditingPage = true
        } label: {
            HStack(spacing: BookclubSpace.gutter) {
                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    Text(reading.hasStarted ? copy.bookUpdatePrompt : copy.bookStartPrompt)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(accent.ink)
                        .multilineTextAlignment(.leading)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(
                        reading.hasStarted
                            ? copy.homePageOf(reading.currentPage, reading.pageCount)
                            : copy.searchPageCount(reading.pageCount)
                    )
                    .bookclubText(.labelSm)
                    .monospacedDigit()
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                BookclubReadingDial(
                    page: reading.hasStarted ? reading.currentPage : nil,
                    pageCount: reading.pageCount,
                    diameter: BookclubSpace.readingDial,
                    label: copy.bookUpdatePrompt,
                    showsPercent: true
                )
            }
            .padding(.horizontal, BookclubSpace.cardPaddingLg)
            .padding(.vertical, BookclubSpace.stackSm)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(accent.fill.opacity(BookclubColor.primaryTint16Opacity))
        }
        .buttonStyle(BookclubPressStyle())
    }
}

// MARK: - Stats

/// Four numbers the reader earned, above the book they are earning them in.
///
/// Every one of them is counted from the library already on this device. The API has no
/// aggregate stats, streaks or badges, so nothing here is invented to fill the row.
    /// Counted in one pass, through the same predicate the Library list filters with.
struct HomeStatCounts: Equatable {
        var onTheGo = 0
        var wantToRead = 0
        var finished = 0
        var pages = 0

        init(books: [LibraryBook]) {
            for book in books {
                if LibraryFilter.onTheGo.matches(book) { onTheGo += 1 }
                if LibraryFilter.finished.matches(book) { finished += 1 }
                if LibraryFilter.wantToRead.matches(book) { wantToRead += 1 }
                pages += max(0, book.currentPage)
            }
        }
    }

private struct ReadingStats: View {
    let store: LibraryStore
    let copy: BookclubCopy
    let onOpenLibrary: (LibraryFilter) -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        let counts = HomeStatCounts(books: store.books)

        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            BookclubStatStrip {
                filterTile(.onTheGo, counts.onTheGo, copy.homeStatsReading, id: "home.stat.onTheGo")
                filterTile(.wantToRead, counts.wantToRead, copy.homeStatsWantToRead, id: "home.stat.wantToRead")
                filterTile(.finished, counts.finished, copy.homeStatsFinished, id: "home.stat.finished")
                BookclubStatTile(
                    value: counts.pages,
                    label: copy.homeStatsPages,
                    ink: BookclubColor.tertiary,
                    accessibilityID: "home.stat.pages"
                )
            }
        }
        .animation(reduceMotion ? nil : BookclubMotion.expressive, value: counts)
    }

    private func filterTile(_ filter: LibraryFilter, _ value: Int, _ label: String, id: String) -> some View {
        BookclubStatTile(
            value: value,
            label: label,
            hint: copy.homeStatsOpensLibrary(label),
            accessibilityID: id,
            action: { onOpenLibrary(filter) }
        )
    }
}

/// What Home looks like before the first load lands: the shape of the answer, in grey.
///
/// It mirrors the real layout — a four-number strip, the reading card, the club card —
/// because a skeleton that does not match what replaces it is just a different wrong
/// screen. `.redacted(.placeholder)` is the platform's own treatment for exactly this.
struct HomeLoadingState: View {
    let label: String

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
            BookclubCard(padding: BookclubSpace.cardPaddingLg) {
                HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                    ForEach(0..<4, id: \.self) { _ in
                        VStack(spacing: 0) {
                            BookclubSkeletonLine(.headlineMd, width: BookclubSpace.stackMd)
                            BookclubSkeletonLine(.labelSm)
                        }
                        .frame(maxWidth: .infinity)
                    }
                }
            }

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 3)
                BookclubCard(padding: 0) {
                    VStack(spacing: 0) {
                        HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                            BookclubSkeletonCover(size: .hero)
                            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                                BookclubSkeletonLine(.headlineSm)
                                BookclubSkeletonLine(.headlineSm, width: BookclubSpace.s6 * 2)
                                BookclubSkeletonLine(.bodyMd)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                        }
                        .padding(BookclubSpace.cardPaddingLg)
                        BookclubRowDivider()
                        HStack(spacing: BookclubSpace.gutter) {
                            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                                BookclubSkeletonLine(.headlineSm)
                                BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                            }
                            Circle().fill(BookclubColor.surfaceContainerHigh)
                                .frame(width: BookclubSpace.readingDial, height: BookclubSpace.readingDial)
                        }
                        .padding(.horizontal, BookclubSpace.cardPaddingLg)
                        .padding(.vertical, BookclubSpace.stackSm)
                    }
                }
            }

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 2)
                BookclubCard(padding: BookclubSpace.cardPaddingLg) {
                    HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                        Circle().fill(BookclubColor.surfaceContainerHigh)
                            .frame(width: ClubMark.Size.md.side, height: ClubMark.Size.md.side)
                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            BookclubSkeletonLine(.headlineSm)
                            BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                        }
                    }
                    .padding(.bottom, BookclubSpace.stackMd)
                    HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                        BookclubSkeletonCover(size: .md)
                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            BookclubSkeletonLine(.bodyMd)
                            BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                            Spacer(minLength: BookclubSpace.s1)
                            BookclubSkeletonLine(.labelSm)
                            Capsule().fill(BookclubColor.surfaceContainerHigh)
                                .frame(height: BookclubSpace.s1)
                        }
                        .frame(height: BookclubCover.Size.md.height)
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .bookclubSkeleton(label: label)
    }
}

// MARK: - Club

enum HomeClubCardContent: Equatable {
    case closed(canReopen: Bool)
    case reading
    case noBook

    static func resolve(_ club: ClubSummary) -> HomeClubCardContent {
        if club.state == .closed {
            return .closed(canReopen: club.canReopen)
        }
        return club.reading == nil ? .noBook : .reading
    }
}

/// Home shows one club — the one you are behind on, if any. The list is the Clubs tab.
private struct ClubPaceCard: View {
    let club: ClubSummary
    let copy: BookclubCopy
    let onOpen: () -> Void
    let onRequestReopen: () -> Void

    private var content: HomeClubCardContent {
        .resolve(club)
    }

    private var displayName: String {
        club.isRestricted ? copy.clubRestrictedFallback : club.name
    }

    var body: some View {
        BookclubCard(padding: 0) {
            VStack(spacing: 0) {
                header

                switch content {
                case let .closed(canReopen):
                    closedContent(canReopen: canReopen)
                case .reading:
                    readingContent
                case .noBook:
                    noBookContent
                }
            }
        }
    }

    private var header: some View {
        Button(action: onOpen) {
            HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                ClubMark(name: displayName, size: .md)

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(displayName)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .multilineTextAlignment(.leading)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(copy.clubSummary(club.memberCount, club.bookCount))
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)

                    if !club.isRestricted, let description = club.description?.trimmingCharacters(
                        in: .whitespacesAndNewlines
                    ), !description.isEmpty {
                        Text(description)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .lineLimit(2)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.outline)
            }
            .padding(BookclubSpace.cardPaddingLg)
            .frame(maxWidth: .infinity, alignment: .leading)
            .contentShape(Rectangle())
        }
        .buttonStyle(BookclubPressStyle())
    }

    private var readingContent: some View {
        Button(action: onOpen) {
            if let reading = club.reading {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    BookclubCover(
                        title: reading.book.title,
                        url: reading.book.coverURL,
                        size: .md
                    )

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(reading.book.title)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurface)
                            .lineLimit(2)
                            .fixedSize(horizontal: false, vertical: true)

                        Text(reading.book.author)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .lineLimit(1)

                        Spacer(minLength: 0)

                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            Text(
                                reading.readerCount == 1
                                    ? copy.clubYouAreReading
                                    : copy.clubActiveReaderCount(reading.readerCount)
                            )
                                .bookclubText(.labelSm)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)

                            BookclubProgressBar(
                                fraction: reading.fraction,
                                label: copy.homePageOf(reading.readerPage, reading.targetPage),
                                showsPercent: false
                            )
                        }
                    }
                    .frame(minHeight: BookclubCover.Size.md.height, alignment: .top)
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .padding(.horizontal, BookclubSpace.cardPaddingLg)
                .padding(.bottom, BookclubSpace.cardPaddingLg)
                .frame(maxWidth: .infinity, alignment: .leading)
                .contentShape(Rectangle())
            }
        }
        .buttonStyle(BookclubPressStyle())
    }

    private var noBookContent: some View {
        Button(action: onOpen) {
            Text(club.bookCount == 0 ? copy.clubNoBooksYet : copy.clubNoBookYet)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .multilineTextAlignment(.leading)
                .fixedSize(horizontal: false, vertical: true)
                .frame(
                    maxWidth: .infinity,
                    minHeight: BookclubSpace.tapTarget,
                    alignment: .leading
                )
                .padding(.horizontal, BookclubSpace.cardPaddingLg)
                .padding(.bottom, BookclubSpace.cardPaddingLg)
                .contentShape(Rectangle())
        }
        .buttonStyle(BookclubPressStyle())
    }

    @ViewBuilder
    private func closedContent(canReopen: Bool) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            HStack(spacing: BookclubSpace.stackSm) {
                Image(systemName: "lock.fill")
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(BookclubColor.primary)

                Text(copy.homeClubClosed)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .accessibilityElement(children: .combine)

            if canReopen {
                Button(action: onRequestReopen) {
                    Label(copy.clubReopenAction, systemImage: "lock.open")
                }
                .buttonStyle(
                    BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false)
                )
            }
        }
        .padding(.horizontal, BookclubSpace.cardPaddingLg)
        .padding(.bottom, BookclubSpace.cardPaddingLg)
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private struct HomeClubReopenSheet: View {
    let club: ClubSummary
    let copy: BookclubCopy
    let onReopen: (String, String) async throws -> Void

    @Environment(\.dismiss) private var dismiss

    @State private var isWorking = false
    @State private var errorMessage: String?
    @State private var mutationID: String?

    private var actionTitle: String {
        if isWorking { return copy.clubLifecycleReopening }
        if errorMessage != nil { return copy.clubLifecycleRetry }
        return copy.clubReopenAction
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackMd,
            bottomPadding: BookclubSpace.stackLg
        ) {
            Text(copy.clubReopenTitle(club.name))
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)

            Text(copy.clubReopenBody(club.name))
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            if let errorMessage {
                BookclubNotice(text: errorMessage, isError: true)
                    .accessibilityLabel(errorMessage)
            }

            Button {
                Task { await reopen() }
            } label: {
                Text(actionTitle)
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(
                BookclubButtonStyle(
                    variant: .solid,
                    size: .lg,
                    isLoading: isWorking
                )
            )
            .disabled(isWorking || !club.canReopen)
            .accessibilityLabel(actionTitle)

            Button(copy.cancelAction) {
                dismiss()
            }
            .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            .disabled(isWorking)
        }
        .interactiveDismissDisabled(isWorking)
        .bookclubSheet([.medium])
    }

    private func reopen() async {
        guard !isWorking, club.canReopen else { return }

        let currentMutationID = mutationID ?? UUID().uuidString
        mutationID = currentMutationID
        errorMessage = nil
        isWorking = true
        defer { isWorking = false }

        do {
            try await onReopen(club.id, currentMutationID)
            dismiss()
        } catch is CancellationError {
            mutationID = nil
        } catch {
            if isConnectivity(error) {
                errorMessage = copy.clubLifecycleConnectivityFailed
            } else {
                mutationID = nil
                errorMessage = copy.clubLifecycleFailed
            }
        }
    }

    private func isConnectivity(_ error: Error) -> Bool {
        if let apiError = error as? APIClientError,
           case .transport = apiError {
            return true
        }
        return error is URLError
    }
}
