# Badges parity manifest (iOS)

iOS Badges lives in `app-ios/Bookclub/Features/Badges/`. Type names are unchanged from the
pre-split `Badges.swift` / `BadgesView.swift`; only files moved. Props are listed as
`name` (closure props end in `()`).

## UI components

| Type | File | Props |
| --- | --- | --- |
| `BadgesView` | `Views/BadgesView.swift` | `store` |
| `BadgeAwardModal` | `Views/BadgeAwardModal.swift` | `items`, `copy`, `animatesEntrance`, `onPageAppeared`, `onDone`, `onViewAll` |
| `BadgeDetailSheet` | `Views/BadgeDetailSheet.swift` | `item`, `familyProgress`, `copy` |
| `BadgeCollection` | `Components/BadgeCollection.swift` | `store`, `copy`, `dynamicTypeSize` |
| `BadgeCollectionCounter` | `Components/BadgeCollectionCounter.swift` | `earned`, `total`, `accessibilityLabel` |
| `BookclubAchievementTile` | `Components/BadgeTile.swift` | `item`, `familyProgress`, `copy`, `focusOnAppear`, `onTap()` |
| `BookclubAchievementMedallion` | `Components/BadgeMedallion.swift` | `item`, `copy`, `size`, `familyProgress`, `animatesOnAppear`, `continuouslyRotates`, `isInteractive` |
| `BadgeAwardPage` | `Components/BadgeAwardPage.swift` | `item`, `copy`, `animatesEntrance` |
| `BadgeEntrance` | `Components/BadgeEntrance.swift` | `itemID`, `animatesEntrance`, `onSparklesChanged()`, `content` (ViewBuilder-style slot) |
| `BadgeAwardSparkles` | `Components/BadgeAwardSparkles.swift` | `isVisible` |
| `BadgesLoadingState` | `Components/BadgesLoadingState.swift` | `label` |
| `BadgesFailureState` | `Components/BadgesFailureState.swift` | `copy`, `retry()` |
| `BadgesEmptyState` | `Components/BadgesEmptyState.swift` | `copy` |
| `BadgesSessionLostState` | `Components/BadgesSessionLostState.swift` | `copy` |
| `BadgeAssetCatalog` | `Components/BadgeAssetCatalog.swift` | none (static id set) |
| `BadgeDisplayState` presentation (`icon`, `color`) | `Components/BadgeDisplayState+Presentation.swift` | extension |

## Non-UI

| Type | File |
| --- | --- |
| `BadgeFamily`, `BadgeDefinition`, `BadgeSeenReceipt`, `BadgeFamilyProgress`, `BadgesResponse`, `BadgeDisplayState` | `Models/BadgeModels.swift` |
| `BadgeFamily` ordering, `BadgesResponse.groupedItems` | `Models/BadgeGrouping.swift` |
| `Array<BadgeDefinition>.groupedByFamily`, `Array.chunked(into:)` | `Models/BadgeCollectionHelpers.swift` |
| `BadgesFetching`, `BadgeService`, `BadgesServiceError` | `Services/BadgeService.swift` |
| `BadgesLoadState` | `State/BadgesLoadState.swift` |
| `BadgesStore` (state, queue, refresh) | `State/BadgesStore.swift` |
| `BadgesStore` seen acknowledgement | `State/BadgesStore+Seen.swift` |
| `BadgesStore` publishing and award queue | `State/BadgesStore+Publishing.swift` |

## iOS vs Android Badges UI differences (recorded, not fixed)

- Android has no separate Empty or SessionLost state composables; iOS has
  `BadgesEmptyState` and `BadgesSessionLostState`.
- Android has `HomeBadge*` composables for the Home surface; iOS has no Home-specific badge
  type in this feature folder.
- Android award UI uses `BadgeAwardDialog`, `BadgeAwardCard`, and `BadgeAwardCarouselCard`;
  iOS uses `BadgeAwardModal`, `BadgeAwardPage`, `BadgeEntrance`, and `BadgeAwardSparkles`.
- Android keeps the badge copy helpers inline in one ~1700-line `BadgesScreen.kt`; iOS reads
  copy through `BookclubCopy` passed into each component.
- iOS tile and medallion types keep the `BookclubAchievement*` names while Android uses
  `Badge*` naming.
