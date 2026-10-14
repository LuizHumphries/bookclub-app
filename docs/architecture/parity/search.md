# Search parity manifest (iOS)

iOS book search lives in `app-ios/Bookclub/Features/Search/`. Type names are unchanged from the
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

- Not compared line by line with the Android search screen in this pass.
- `AuthorBooksSheet` owns a secondary `SearchViewModel`, so it is not a pure value view. That
  keeps its search lifecycle unchanged.
- The detail page shows community notes only when the row exists locally; the verification did not
  exercise that branch because it triggers a network load.
