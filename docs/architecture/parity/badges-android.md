# Badges parity manifest (Android)

Android Badges UI lives in `app-android/app/src/main/java/com/bookclub/app/feature/badges/`
(Home pieces in `feature/home/`). Pairs with `badges.md` (iOS). Composable names are unchanged
from the pre-split `ui/BadgesScreen.kt`; only files moved, plus the small extractions marked
(new). Closure params are `onX()`; `modifier` and defaulted params are omitted.

## UI components

| Composable | File | Params |
| --- | --- | --- |
| `BadgesScreen` | `BadgesScreen.kt` | `state`, `copy`, `actions` |
| `BadgeAwardDialog` | `BadgeAwardDialog.kt` | `items`, `familyProgress()`, `copy`, `language`, `onPageShown()`, `onDone()`, `onViewAll()`, `animateEntrance` |
| `BadgeAwardDialog` (single-badge overload) | `BadgeAwardDialog.kt` | `item`, `familyProgress`, `copy`, `language`, `onDismiss()` |
| `BadgeAwardCard` | `BadgeAwardCarouselCard.kt` | `item`, `familyProgress`, `copy`, `language`, `onDismiss()`, `animateEntrance` |
| `BadgeAwardCarouselCard` | `BadgeAwardCarouselCard.kt` | `items`, `familyProgress()`, `copy`, `language`, `onPageShown()`, `onDone()`, `onViewAll()`, `animateEntrance` |
| `BadgeAwardPagerControls` (new) | `BadgeAwardCarouselCard.kt` | `page`, `total`, `previousEnabled`, `nextEnabled`, `copy`, `language`, `onPrevious()`, `onNext()` |
| `BadgeAwardPage` | `BadgeAwardPage.kt` | `item`, `familyProgress`, `copy`, `language`, `animateEntrance` |
| `BadgeEntrance` | `BadgeEntrance.kt` | `item`, `familyProgress`, `accessibilityLabel`, `spinActionLabel`, `animatesEntrance`, `showsSparkles` |
| `BadgeAwardSparkles` | `BadgeAwardSparkles.kt` | `visible`, `animate` |
| `BadgeDetailSheet` | `BadgeDetailSheet.kt` | `item`, `familyProgress`, `copy`, `language`, `onClose()` |
| `BadgeDetailContent` (new) | `BadgeDetailSheet.kt` | `item`, `familyProgress`, `copy`, `language`, `maxHeight` |
| `BadgeCollection` | `BadgeCollection.kt` | `state`, `copy`, `actions` |
| `BadgeCollectionFailedBanner` (new) | `BadgeCollection.kt` | `message`, `retryLabel`, `onRetry()` |
| `BadgeFamilySection` (new) | `BadgeCollection.kt` | `family`, `items`, `families`, `largeText`, `copy`, `language`, `onSelect()` |
| `BadgeCollectionCounter` | `BadgeCollectionCounter.kt` | `earned`, `total`, `accessibilityLabel` |
| `BadgeTile` | `BadgeTile.kt` | `item`, `familyProgress`, `copy`, `language`, `onClick()` |
| `BadgeMedallion` | `BadgeMedallion.kt` | `item`, `size`, `familyProgress`, `interactive`, `accessibilityLabel`, `spinActionLabel`, `continuouslyRotates` |
| `BadgeMedallionArt` (new) | `BadgeMedallionArt.kt` | `itemId`, `resourceID`, `size`, `displayState` |
| `BadgeMedallionShine` (new) | `BadgeMedallionArt.kt` | `size` |
| `BadgeDecorativePreview` | `BadgeDecorativePreview.kt` | `size` |
| `BadgesLoadingState` | `BadgesLoadingState.kt` | `label` |
| `BadgesFailureState` | `BadgesFailureState.kt` | `copy`, `language`, `actions` |
| `HomeBadgesPreview` | `feature/home/HomeBadgesPreview.kt` | `language`, `badges`, `copy`, `actions` |
| `HomeBadgeFeatureCard` | `feature/home/HomeBadgeFeatureCard.kt` | `language`, `badges`, `copy`, `actions`, `featured` |
| `HomeBadgeCoin` | `feature/home/HomeBadgeFeatureCard.kt` | `featured`, `badges`, `continuouslyRotates` |
| `HomeBadgeCopy` | `feature/home/HomeBadgeFeatureCard.kt` | `featured`, `copy`, `language` |
| `HomeBadgeArrow` | `feature/home/HomeBadgeFeatureCard.kt` | none |
| `HomeBadgeLoadingState` | `feature/home/HomeBadgeFeatureCard.kt` | `label` |

## Non-UI

| Item | File |
| --- | --- |
| `BadgeDisplayState`, `displayState`, `badgeArtTreatment`, copy helpers (`badgeTitle`, `badgeDescription`, `badgeCriterion`, `badgeAccessibilityLabel`, `badgeEarnedSummary`, `badgeFamilyTitle`, `badgeDetailProgress`, `badgeEarnedDate`), `groupedByFamily`, `earned` | `BadgePresentation.kt` |
| `badgeArtworkResourceIDs`, `badgeArtworkResourceId`, `streakBadgeDays`, `badgePreviewAssetResourceIDs` | `BadgeAssetCatalog.kt` |
| `BadgesController` (state, queue, refresh) | `BadgesController.kt` |

## Android vs iOS Badges UI differences (recorded, not fixed)

- iOS names the award surface `BadgeAwardModal`; Android uses `BadgeAwardDialog` (a native
  `Dialog` window) plus `BadgeAwardCard` / `BadgeAwardCarouselCard`. Android has no iOS-style
  `BadgeAwardModal` file.
- Android keeps empty and session-lost states inline in `BadgesScreen` as `BookclubEmptyState`;
  iOS has `BadgesEmptyState` and `BadgesSessionLostState`.
- iOS `BadgeEntrance` takes a content slot and an `onSparklesChanged` callback; Android
  `BadgeEntrance` owns the medallion and sparkles directly.
- Android has `BadgeDecorativePreview` and `HomeBadge*` pieces; iOS lists no equivalent here.
- Android has `BadgeDetailSheet` params with a `language` argument; iOS reads language through
  `copy`. Same for the other copy-taking composables.
- Android tile and medallion keep `Badge*` names; iOS uses `BookclubAchievement*`.
- Android `BadgesFailureState` takes `actions`; iOS takes a `retry()` closure.
- Android `badgeFamilyProgress` and `badgeCollectionHeader` in `BadgePresentation.kt` are unused.
- Android `badgeEarnedDate` passes the copy parameter key `"formatter.string(from: date)"`,
  an iOS-ism that must match the copy table key.
- The lifecycle-observer block is repeated verbatim in `BadgeEntrance`, `BadgeMedallion`, and
  `BadgeDecorativePreview`.
