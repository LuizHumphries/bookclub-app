# Home parity manifest (iOS)

iOS Home lives in `app-ios/Bookclub/Features/Home/`. Type names are unchanged from the pre-split
`HomeView.swift`; only files moved, plus one extraction (`HomeCarouselPager`) that replaces two
identical paging strips. Closure props end in `()`.

## UI components

| Type | File | Props |
| --- | --- | --- |
| `HomeView` | `HomeView.swift` | `userName`, `store`, `namespace`, `onNavigate()`, `onOpenBook()`, `onReopenClub()`, `badges`, `onOpenBadges()`, `streak`, `greetingHour` |
| `HomeRoute` | `HomeRoute.swift` | enum (`search`, `library`, `createClub`, `club`) |
| `homeGreetingText` | `HomeGreeting.swift` | `copy`, `readings`, `hour` |
| `HomeCarouselHeader` | `Components/HomeCarouselHeader.swift` | `title`, `count`, `pageIndex`, `pageCount`, `pageAccessibility`, `onAdjust()` |
| `HomeCarouselPager` | `Components/HomeCarouselPager.swift` | `items`, `selectedID` (binding), `card` (ViewBuilder slot) |
| `HomeReadingCarousel` | `Components/HomeReadingCarousel.swift` | `readings`, `store`, `copy`, `namespace`, `onNavigateToSearch()`, `onOpenBook()`, `onFinish()` |
| `HomeClubCarousel` | `Components/HomeClubCarousel.swift` | `clubs`, `copy`, `onNavigateToCreate()`, `onOpenClub()`, `onRequestReopen()` |
| `ReadingStats` / `HomeStatCounts` | `Components/ReadingStats.swift`, `Components/HomeStatCounts.swift` | `store`, `copy`, `onOpenLibrary()` / `books` |
| `ReadingCard` | `Components/ReadingCard.swift` | `reading`, `store`, `copy`, `namespace`, `onOpen()`, `onFinish()` |
| `ClubPaceCard` / `HomeClubCardContent` | `Components/ClubPaceCard.swift`, `Components/HomeClubCardContent.swift` | `club`, `copy`, `onOpen()`, `onRequestReopen()` |
| `HomeClubReopenSheet` | `Components/HomeClubReopenSheet.swift` | `club`, `copy`, `onReopen()` |
| `HomeLoadingState` | `Components/HomeLoadingState.swift` | `label` |
| `BadgesHomePreview` | `Components/BadgesHomePreview.swift` | `store`, `copy`, `onOpen()` |
| `BadgeDecorativePreview` | `../Badges/Components/BadgeDecorativePreview.swift` | see file (moved to Badges; paired in `badges.md`) |

## iOS vs Android Home differences (recorded, not fixed)

- Android keeps the Home badge feature row in `HomeBadgeFeatureCard.kt` (card, coin, copy, arrow and
  loading leaves); iOS draws the same row as private views inside `BadgesHomePreview`.
- `ReadingStats`, `ReadingCard`, and `BadgesHomePreview` take whole stores on iOS rather than
  value-only props; narrowing them would change observation behavior and was left alone.
- Android lists its component layout in `home-android.md`.

## Component pairing (iOS <-> Android)

Machine-readable pairing checked by `scripts/architecture/check_component_parity.py`. Names are
file stems.

```parity
ios: Features/Home
android: feature/home
HomeView <-> HomeView
HomeGreeting <-> HomeGreeting
HomeCarouselHeader <-> HomeCarouselHeader
HomeCarouselPager <-> HomeCarouselPager
HomeReadingCarousel <-> HomeReadingCarousel
HomeClubCarousel <-> HomeClubCarousel
ReadingStats <-> ReadingStats
HomeStatCounts <-> HomeStatCounts
ReadingCard <-> ReadingCard
ClubPaceCard <-> ClubPaceCard
HomeClubCardContent <-> HomeClubCardContent
HomeLoadingState <-> HomeLoadingState
BadgesHomePreview <-> BadgesHomePreview
ios-only: HomeRoute - Android routes through the shared AppRoute in the app shell
ios-only: HomeClubReopenSheet - Android reopens a Club through ProductSheet.ClubLifecycle in the shell sheet host
android-only: HomeBadgeFeatureCard - Android keeps the badge feature row (coin, copy, arrow, loading) in one file; iOS draws it inline in BadgesHomePreview
android-only: HomeClubProjection - Android projects Club summaries and snapshots for the cards; iOS derives them in the Clubs store
android-only: HomeFormatting - Android page and Club summary copy helpers; iOS formats through BookclubCopy
```

Phase 2.11 adds the `ReadingGoalHomeCard` from `feature/readinggoal` and injects its store into
Android `HomeView`. The Android host has legacy shell-oriented props (`state`, `user`, `actions`)
where iOS receives its store and route closures; this existing host wiring is not a Compose
requirement. New goal components and their props are paired in `reading-goal.md`.
