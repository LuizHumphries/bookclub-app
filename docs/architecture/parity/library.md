# Library parity manifest (iOS)

iOS Library screen lives in `app-ios/Bookclub/Features/Library/` next to its `Models/` (the book,
filter, query, summary and note-deletion types, previously loose in the folder root) and `Store/`.
Android lives in `feature/library/` with the same file-per-component names. Type names are unchanged from the pre-split `LibraryView.swift`. Types that were `private`
there are now internal because they live in their own files. Closure props end in `()`.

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

## iOS and Android differences noticed (not fixed)

- Android keeps `LibraryFilterMenuItems` (Compose dropdown items) where iOS uses native `Menu`/`Picker`
  content built inside `LibraryQueryControls`.
- iOS keeps `viewMode`, `query` and the custom date range as local `@State` of `LibraryView`, so
  they reset when the tab is recreated.

## Component pairing (iOS <-> Android)

Machine-readable pairing checked by `scripts/architecture/check_component_parity.py`. Names are
file stems. Android `LibraryTile`, `LibraryListRow` and `LibraryList` take an explicit `language`
next to `copy`, and `LibraryList` / `LibraryFilterChips` take the same value props as iOS.

```parity
ios: Features/Library
android: feature/library
LibraryView <-> LibraryScreen
LibraryStore <-> LibraryController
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
ios-only: LibraryPlannedYearMenu - "Read in…" context-menu submenu for Want-to-read books; Android port pending (2.11)
ios-only: LibraryGridColumns - Android lays the grid out with chunked Rows from BookclubLibraryCardMetric
android-only: LibraryHost - narrow interface the controller calls back into; the iOS store reaches the same effects through injected closures
android-only: LibraryFilterMenuItems - Compose dropdown menu rows; iOS builds native Menu content inline
android-only: PastDatePickerDialog - Material single-day picker (also used by BookclubPartialDatePicker); iOS uses the native DatePicker
android-only: LibraryBookDetailScreen - Android hosts "View more details" as a route screen; iOS pushes BookSearchDetailView from UserBook
```
