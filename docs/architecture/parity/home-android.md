# Home parity manifest (Android)

Android Home lives in `app-android/app/src/main/java/com/bookclub/app/feature/home/`. One component
per file, named like the iOS file. Pairing is in the `parity` block of `home.md`.

| Composable | File | Props |
| --- | --- | --- |
| `HomeView` | `HomeView.kt` | `state`, `user`, `copy`, `actions`, `greetingHour`, `readingGoalStore` |
| `homeGreetingText` | `HomeGreeting.kt` | `copy`, `language`, `readings`, `hour` |
| `HomeCarouselHeader` | `HomeCarouselHeader.kt` | `title`, `count`, `pageIndex`, `pageCount`, `pageAccessibility` |
| `HomeCarouselPager` | `HomeCarouselPager.kt` | `items`, `pagerState`, `key`, `content` (slot) |
| `HomeReadingCarousel` | `HomeReadingCarousel.kt` | `entries`, `copy`, `language`, `operationErrors`, `actions` |
| `HomeClubCarousel` | `HomeClubCarousel.kt` | `projections`, `copy`, `language`, `actions` |
| `ReadingStats` | `ReadingStats.kt` | `entries`, `copy`, `language`, `actions` |
| `HomeStatCounts` | `HomeStatCounts.kt` | `entries` |
| `ReadingCard` | `ReadingCard.kt` | `entry`, `copy`, `language`, `errorMessage`, `actions` |
| `ClubPaceCard` | `ClubPaceCard.kt` | `projection`, `copy`, `language`, `onOpen()`, `onReopen()` |
| `HomeClubCardContent` | `HomeClubCardContent.kt` | enum (`Closed`, `Reading`, `NoBook`) |
| `HomeLoadingState` | `HomeLoadingState.kt` | `label` |
| `BadgesHomePreview` | `BadgesHomePreview.kt` | `language`, `badges`, `copy`, `actions` |
| `HomeBadgeFeatureCard` | `HomeBadgeFeatureCard.kt` | `language`, `badges`, `copy`, `actions`, `featured` |
