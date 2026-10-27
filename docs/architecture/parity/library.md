# Library parity manifest (iOS)

iOS Library lives in `app-ios/Bookclub/Features/Library/`; Android lives in
`app-android/app/src/main/java/com/bookclub/app/feature/library/`. Both place the screen, models,
components and store concerns in corresponding feature slots. `LibraryStore` owns the canonical
shelf projection and accepted mutations. Android's `LibraryState` is a derived immutable `StateFlow`
snapshot used by Compose, not a second mutable owner. `LibraryStore+Sample` is paired in the Android
debug source set and constructs the same sample shelf.

## UI components

| Type | File | Props |
| --- | --- | --- |
| `LibraryView` | `LibraryView.swift` | `store`, `namespace`, `filter` (binding), `isFilterRequested`, `plannedYearBase`, `canOpenStats`, `onOpenStats()`, `onNavigate()`, `onOpenBook()` |
| `LibraryFilterChips` (new) | `Components/LibraryFilterChips.swift` | `selected`, `label()`, `accent()`, `onSelect()` |
| `LibraryQueryControls` | `Components/LibraryQueryControls.swift` | `query`, `categories`, `copy`, `years`, `customRangeStart/End`, `isDateRangePresented` (bindings) |
| `LibraryDateRangeSheet`, `LibraryDateSheetHeightKey` | `Components/LibraryDateRangeSheet.swift` | `copy`, `start`, `end`, `onApply()`, `onCancel()` |
| `LibraryLoadingState` | `Components/LibraryLoadingState.swift` | `label`, `viewMode` |
| `LibraryFilterEmptyState` | `Components/LibraryFilterEmptyState.swift` | `copy`, `filter`, `onSearch()` |
| `LibraryQueryEmptyState` | `Components/LibraryQueryEmptyState.swift` | `copy`, `onClearFilters()` |
| `LibraryEmptyStateCard` (new) | `Components/LibraryEmptyStateCard.swift` | `glyph`, `title`, `message`, `actionTitle`, `actionGlyph`, `onAction()` |
| `LibraryList` | `Components/LibraryList.swift` | `entries`, `copy`, `namespace`, `onOpenBook()`, `plannedYearBase`, optional `onSetPlannedYear(bookID, year)` |
| `LibraryListRow` | `Components/LibraryListRow.swift` | `entry`, `copy`, `namespace`, `onOpenBook()`, `plannedYearBase`, optional `onSetPlannedYear(year)` |
| `LibraryTile` | `Components/LibraryTile.swift` | `entry`, `copy`, `namespace`, `onOpen()`, `plannedYearBase`, optional `onSetPlannedYear(year)` |
| `LibraryMetadataSlot`, `LibraryStatusSlot` | `Components/` | `@ViewBuilder` slots |
| `libraryGridColumns` | `Components/LibraryGridColumns.swift` | shared grid definition |

## Native adapters

- `LibraryFilterMenuItems` supplies Compose dropdown rows; iOS creates native `Menu` content in
  `LibraryQueryControls`.
- Android uses shared Material date-picker dialogs for the start/end controls; iOS uses native
  `DatePicker` controls in `LibraryDateRangeSheet`.
- The Android date-picker adapter is `ui/components/PastDatePickerDialog.kt`, outside the Library
  feature folder. It is a shared UI primitive, not a Library-only component.
- Compose collects `LibraryStore.state` as `LibraryState`; SwiftUI observes store properties directly.
- Android retains view mode, query, date range, initial-filter resolution, and planned-year alert
  state on the navigation entry with `rememberBookclubRouteState`. iOS keeps those values in
  `LibraryView` `@State`. The Android adapter preserves them while opening a child route and
  returning to the same Library entry.
- Android represents the filter binding with `MutableState<LibraryFilter>` and the zoom namespace
  with `BookclubZoomScope?`; iOS uses `Binding<LibraryFilter>` and `Namespace.ID?` for those inputs.
- Library tile and row leaves now take `BookclubCopy`; `LibraryList` binds each optional year
  callback to the corresponding entry ID. Compose's tile also accepts `Modifier` so the parent
  grid can assign row weight; SwiftUI expresses that layout on the caller's view.

## Store and model responsibilities

The canonical shelf and accepted-mutation projection is `LibraryStore` on both platforms. Its
concern files pair as follows: `LibraryStore+Apply`, `LibraryStore+Clubs`, `LibraryStore+Loading`,
`LibraryStore+Mutations`, `LibraryStore+Notes`, `LibraryStore+PageReactions`,
`LibraryStore+Progress`, `LibraryStore+Recovery`, `LibraryStore+Removal`, `LibraryStore+Shelf`,
and `PageReactionFingerprint`. `LibraryStore+ClubRefresh` owns the matching Club refresh
generations and overlay publication helpers that iOS keeps beside its Club list refresh
implementation. Android's `LibraryState` is a derived `StateFlow` snapshot for Compose; iOS exposes
the corresponding values through Observation on `LibraryStore`. Debug builds pair
`LibraryStore+Sample.swift` with `src/debug/.../LibraryStore+Sample.kt`; both construct the same
Portuguese design shelf. Android has no separate Library preview launcher, so the debug counterpart
exposes the sample factory.

Full and Club-only reloads clear their loading state on cancellation on both platforms; only the
latest reload generation may clear it.

The former shell `ProductUiState.library`, `LibraryController`, and `LibraryHost` compatibility path
has been removed. The Library and personal-book hosts now receive the canonical store; clubs and
reactions use the same store for their accepted shelf mutations and projections.

## Component pairing (iOS <-> Android)

Machine-readable pairing checked by `scripts/architecture/check_component_parity.py`. Names are
file stems. The Phase 2.11 planned-year menu takes `entry`, `copy`, `currentYear`, and `onSelect`
on both platforms; Compose also takes `content` and `onOpenBook` to attach its long-press gesture
around the row.

```parity
ios: Features/Library
android: feature/library
LibraryView <-> LibraryView
LibraryStore <-> LibraryStore
LibraryBook <-> LibraryBook
BookSummary <-> BookSummary
BookReviewError <-> BookReviewError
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
LibraryGridColumns <-> LibraryGridColumns
LibraryTile <-> LibraryTile
LibraryMetadataSlot <-> LibraryMetadataSlot
LibraryStatusSlot <-> LibraryStatusSlot
LibraryPlannedYearMenu <-> LibraryPlannedYearMenu
LibraryStore+Apply <-> LibraryStore+Apply
LibraryStore+ClubRefresh <-> LibraryStore+ClubRefresh
LibraryStore+Clubs <-> LibraryStore+Clubs
LibraryStore+Loading <-> LibraryStore+Loading
LibraryStore+Mutations <-> LibraryStore+Mutations
LibraryStore+Notes <-> LibraryStore+Notes
LibraryStore+PageReactions <-> LibraryStore+PageReactions
LibraryStore+Progress <-> LibraryStore+Progress
LibraryStore+Recovery <-> LibraryStore+Recovery
LibraryStore+Removal <-> LibraryStore+Removal
LibraryStore+Shelf <-> LibraryStore+Shelf
PageReactionFingerprint <-> PageReactionFingerprint
ios-only: LibraryStore+Sample - iOS keeps the sample factory in the feature store folder; Android keeps its equivalent in the debug source set at app/src/debug/.../feature/library/store/LibraryStore+Sample.kt, so production builds do not include sample data
android-only: LibraryState - immutable StateFlow observation snapshot derived from LibraryStore; iOS observes LibraryStore directly
android-only: LibraryFilterMenuItems - Compose dropdown menu rows; iOS builds native Menu content inline
LibraryStatsAction <-> LibraryStatsAction
```

`LibraryBook` and `LibraryQuery` now pair from `Features/Library/Models/` to
`feature/library/models/`. The data-only model is consumed by Core's library service/filter code;
that dependency follows the iOS source slot and does not extend to feature UI or state.

Phase 2.12 authoritative `Components/LibraryStatsAction.swift` inputs: `copy: BookclubCopy`,
`onOpen: () -> Void`. A medium tonal chart-bar button tagged `library.stats.open`, after title
controls and before shelf content, visible for a known true API flag even on an empty library.
Copy: `advancedStatsTitle`. Android uses the same file slot, inputs, tag and button variant.

## Validation status

The current legacy-host migration compile and native runtime gates are in progress. This manifest
does not claim that the final migrated screens have completed runtime comparison.
