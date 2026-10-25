# Library parity manifest (iOS)

iOS Library screen lives in `app-ios/Bookclub/Features/Library/` next to its `Models/` (the book,
filter, query, summary and note-deletion types, previously loose in the folder root) and `Store/`.
Android lives in `feature/library/` with matching names for files directly changed in Phase 2.11.
The Android library book and query models now live in `feature/library/models/` like their iOS
counterparts. Types that were `private` there are now internal because they live in their own
files. Closure props end in `()`.

## UI components

| Type | File | Props |
| --- | --- | --- |
| `LibraryView` | `LibraryView.swift` | `store`, `namespace`, `filter` (binding), `isFilterRequested`, `onNavigate()`, `onOpenBook()` |
| `LibraryFilterChips` (new) | `Components/LibraryFilterChips.swift` | `selected`, `label()`, `accent()`, `onSelect()` |
| `LibraryQueryControls` | `Components/LibraryQueryControls.swift` | `query`, `categories`, `copy`, `years`, `customRangeStart/End`, `isDateRangePresented` (bindings) |
| `LibraryDateRangeSheet`, `LibraryDateSheetHeightKey` | `Components/LibraryDateRangeSheet.swift` | `copy`, `start`, `end`, `onApply()`, `onCancel()` |
| `LibraryLoadingState` | `Components/LibraryLoadingState.swift` | `label`, `viewMode` |
| `LibraryFilterEmptyState` | `Components/LibraryFilterEmptyState.swift` | `copy`, `filter`, `onSearch()` |
| `LibraryQueryEmptyState` | `Components/LibraryQueryEmptyState.swift` | `copy`, `onClearFilters()` |
| `LibraryEmptyStateCard` (new) | `Components/LibraryEmptyStateCard.swift` | `glyph`, `title`, `message`, `actionTitle`, `actionGlyph`, `onAction()` |
| `LibraryList`, `LibraryListRow` | `Components/` | `entries`, `copy`, `namespace`, `onOpenBook()` / row props |
| `LibraryTile` | `Components/LibraryTile.swift` | `entry`, `copy`, `namespace`, `onOpen()` |
| `LibraryMetadataSlot`, `LibraryStatusSlot` | `Components/` | `@ViewBuilder` slots |
| `libraryGridColumns` | `Components/LibraryGridColumns.swift` | shared grid definition |

## Existing host and component differences

- Android keeps `LibraryFilterMenuItems` (Compose dropdown items) where iOS uses native `Menu`/`Picker`
  content built inside `LibraryQueryControls`.
- iOS keeps `viewMode`, `query` and the custom date range as local `@State` of `LibraryView`, so
  they reset when the tab is recreated. Android has its existing app-state/action host contract;
  this naming and prop difference is historical, not a Compose requirement.

## Component pairing (iOS <-> Android)

Machine-readable pairing checked by `scripts/architecture/check_component_parity.py`. Names are
file stems. The Phase 2.11 planned-year menu takes `entry`, `copy`, `currentYear`, and `onSelect`
on both platforms; Compose also takes `content` and `onOpenBook` to attach its long-press gesture
around the row.

```parity
ios: Features/Library
android: feature/library
LibraryView <-> LibraryView
LibraryStore <-> LibraryController
LibraryBook <-> LibraryBook
LibraryQuery <-> LibraryQuery
LibraryFilterChips <-> LibraryFilterChips
LibraryQueryControls <-> LibraryQueryControls
LibraryDateRangeSheet <-> LibraryDateRangeSheet
LibraryLoadingState <-> LibraryLoadingState
LibraryFilterEmptyState <-> LibraryFilterEmptyState
LibraryQueryEmptyState <-> LibraryQueryEmptyState
LibraryEmptyStateCard <-> LibraryEmptyStateCard
LibraryList <-> LibraryList
LibraryListRow <-> LibraryListRow
LibraryTile <-> LibraryTile
LibraryMetadataSlot <-> LibraryMetadataSlot
LibraryStatusSlot <-> LibraryStatusSlot
LibraryPlannedYearMenu <-> LibraryPlannedYearMenu
ios-only: LibraryGridColumns - Android lays the grid out with chunked Rows from BookclubLibraryCardMetric
android-only: LibraryHost - narrow interface the controller calls back into; the iOS store reaches the same effects through injected closures
android-only: LibraryFilterMenuItems - Compose dropdown menu rows; iOS builds native Menu content inline
android-only: PastDatePickerDialog - Material single-day picker (also used by BookclubPartialDatePicker); iOS uses the native DatePicker
android-only: LibraryBookDetailScreen - Android hosts "View more details" as a route screen; iOS pushes BookSearchDetailView from UserBook
pending: LibraryStatsAction <-> LibraryStatsAction - Phase 2.13 Android port pending; same folder slot and public inputs required
```

`LibraryBook` and `LibraryQuery` now pair from `Features/Library/Models/` to
`feature/library/models/`. The data-only model is consumed by Core's library service/filter code;
that dependency follows the iOS source slot and does not extend to feature UI or state.

Phase 2.12 authoritative `Components/LibraryStatsAction.swift` inputs: `copy: BookclubCopy`,
`onOpen: () -> Void`. A medium tonal chart-bar button tagged `library.stats.open`, after title
controls and before shelf content, visible for a known true API flag even on an empty library.
Copy: `advancedStatsTitle`. Android same file/slot/inputs/tag/variant is pending Phase 2.13.
