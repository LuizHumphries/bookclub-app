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
| `BadgeDecorativePreview` | `Components/BadgeDecorativePreview.swift` | see file |

## iOS vs Android Home differences (recorded, not fixed)

- Android names the Home badge surface `HomeBadgeFeatureCard` / `HomeBadgesPreview`; iOS keeps it as
  `BadgesHomePreview` (reads the whole `BadgesStore`, not values).
- `ReadingStats`, `ReadingCard`, and `BadgesHomePreview` take whole stores on iOS rather than
  value-only props; narrowing them would change observation behavior and was left alone.
