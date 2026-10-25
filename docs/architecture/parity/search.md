# Search parity manifest (iOS <-> Android)

iOS book search lives in `app-ios/Bookclub/Features/Search/`; Android lives in
`app-android/app/src/main/java/com/bookclub/app/feature/search/` with the same file-per-component names. Type names are unchanged from the
pre-split `SearchView.swift` and `BookSearch.swift`. `CommunityNote` and `CommunityNotesPage` moved
to `Features/CommunityNotes/Models/` because they belong to that feature. Types that were `private`
are now internal because they live in their own files. Closure props end in `()`.

## Models, service and state

| Type | File |
| --- | --- |
| `BookSearchItem` (+ `init(book:)` extension), `BookSearchPage`, `CommunityRating`, `BookDescriptionFormatter` | `Models/<Type>.swift` |
| `BookSearchService`, `AddUserBookRequest` | `Services/BookSearchService.swift` |
| `SearchViewModel` | `Store/SearchViewModel.swift` (396 lines, kept whole) |

## UI components

| Type | File | Props |
| --- | --- | --- |
| `SearchView` | `SearchView.swift` | `model` |
| `BookSearchDetailRouteView` | `BookSearchDetailRouteView.swift` | `itemID`, `model` |
| `BookSearchDetailView` | `BookSearchDetailView.swift` | `item`, `model`, `showsAddAction` |
| `SearchResultRow` | `Components/SearchResultRow.swift` | `item`, `copy`, `isAdded`, `isAdding`, `isAddDisabled`, `destination`, `onAdd()` |
| `SearchLoadingState` | `Components/SearchLoadingState.swift` | `label` |
| `SearchDetailHeader` (new) | `Components/SearchDetailHeader.swift` | `item`, `copy`, `showsAddAction`, `onSelectAuthor()` |
| `SearchDetailFact`, `SearchDetailLine` (new) | `Components/` | `title`, `value` |
| `SearchDetailAddButton` (new) | `Components/SearchDetailAddButton.swift` | `copy`, `isAdded`, `isAdding`, `isDisabled`, `onAdd()` |
| `AuthorBooksSheet`, `AuthorBooksRoute` | `Components/AuthorBooksSheet.swift` | `author`, `sourceModel` |
| `SearchAuthorSelection`, `formattedRating` | `Components/` | `name` / `rating` |

## iOS and Android differences noticed (not fixed)

- Android screens take `(state, copy, actions)`; iOS views take `(model, ...)`. The Android
  `SearchResultRow`, `SearchDetailHeader` and `SearchDetailAddButton` take the same value props as
  iOS plus an explicit `language`, because `ProductCopy.text` needs it where `BookclubCopy` carries it.
- Android `BookSearchDetailScreen` is a `ColumnScope` body (back header included) hosted by the
  caller's page or the club picker's sheet column; iOS `BookSearchDetailView` owns its `BookclubPage`.
  `BookSearchDetailRouteScreen` and `LibraryBookDetailScreen` own the page on Android.
- `AuthorBooksSheet` owns a secondary `SearchViewModel`, so it is not a pure value view. That
  keeps its search lifecycle unchanged.
- The detail page shows community notes only when the row exists locally; the verification did not
  exercise that branch because it triggers a network load.

## Component pairing (iOS <-> Android)

Machine-readable pairing checked by `scripts/architecture/check_component_parity.py`. Names are
file stems. The library's details route (`LibraryBookDetailScreen`) is paired in `library.md`.

```parity
ios: Features/Search
android: feature/search
SearchView <-> SearchScreen
BookSearchDetailRouteView <-> BookSearchDetailRouteScreen
BookSearchDetailView <-> BookSearchDetailScreen
SearchResultRow <-> SearchResultRow
SearchLoadingState <-> SearchLoadingState
SearchDetailHeader <-> SearchDetailHeader
SearchDetailFact <-> SearchDetailFact
SearchDetailLine <-> SearchDetailLine
SearchDetailAddButton <-> SearchDetailAddButton
AuthorBooksSheet <-> AuthorBooksSheet
SearchViewModel <-> SearchController
BookSourceAttribution <-> BookSourceAttribution
ios-only: SearchAuthorSelection - Identifiable wrapper SwiftUI needs for sheet(item:); Compose keys the sheet on ProductSheet.AuthorBooks
ios-only: formattedRating - Android BookclubRatingBadge formats the rating itself
android-only: SearchOwnership - iOS reads SearchViewModel.isAdded; Android derives it from library entries and addedIds
```
