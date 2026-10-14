# Library parity manifest (iOS)

iOS Library screen lives in `app-ios/Bookclub/Features/Library/` next to its models, filters and
`Store/`. Type names are unchanged from the pre-split `LibraryView.swift`. Types that were `private`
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
| `LibraryList`, `LibraryListRow` | `Components/` | `entries`, `copy`, `namespace`, `onOpenBook()` / row props |
| `LibraryTile` | `Components/LibraryTile.swift` | `entry`, `copy`, `namespace`, `onOpen()` |
| `LibraryMetadataSlot`, `LibraryStatusSlot` | `Components/` | `@ViewBuilder` slots |
| `libraryGridColumns` | `Components/LibraryGridColumns.swift` | shared grid definition |

## iOS and Android differences noticed (not fixed)

- Not compared line by line with `LibraryScreen.kt` in this pass.
- iOS keeps `viewMode`, `query` and the custom date range as local `@State` of `LibraryView`, so
  they reset when the tab is recreated.
