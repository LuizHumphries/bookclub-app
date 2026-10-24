# Book source parity manifest (Android)

Phase 2.0C. Ports [`book-source.md`](book-source.md) (iOS 2.0B) 1:1. Component names, props, testTags and copy keys match
iOS; the copy catalog (`fixtures/product/copy-catalog.json`) already carries both keys, so no Android literals were added.
Android files live under `app-android/app/src/main/java/com/bookclub/app/`.

## UI components

| Type | File | Props |
| --- | --- | --- |
| `BookSourceAttribution` | `feature/search/BookSourceAttribution.kt` | `source`, `copy` (+ `language`) |
| `BookSourceAttributionList` | `feature/search/BookSourceAttribution.kt` | `items`, `copy` (+ `language`) |

Same rendering and placement as iOS: one `labelSmall` line in `onSurfaceVariant` for `google_books` and `open_library`,
nothing for `manual` or unknown. `SearchScreen` ends the results list (above Show more) with `BookSourceAttributionList`;
`BookSearchDetailScreen` shows one `BookSourceAttribution` after the details and before the add action.

## TestTags and copy keys

`search.attribution.google_books`, `search.attribution.open_library`; `bookSourceAttributionGoogleBooks`,
`bookSourceAttributionOpenLibrary` (EN "Data: Google Books" / "Data: Open Library", PT-BR "Dados: …"). The shared Maestro
flow `.maestro/search.serialized-add-handoff.yaml` asserts `search.attribution.google_books` on both platforms.

## Model and transport

- `SearchBook.Source` (iOS `BookSearchItem.Source`): `GoogleBooks`, `OpenLibrary`, `Manual`, `Unknown(value)`; wire values
  `google_books`, `open_library`, `manual`. `isProvider` is true for the first two; `SearchBook.isAddable` = provider row
  with an `externalId`. `SearchBook.Source.fromWire` / `isProvider(wireValue)` serve `ClubBook` rows whose `source` is a
  string. `SearchBook.source` stays the wire string so unknown values round-trip; `bookSource` is its typed view.
- Write bodies take `source` from the row, never a literal: `addUserBook` (`UserBookRepository`), `createClubBook` and
  `createPastReadClubBook` (`ClubBooksRepository`). Callers: `SearchController`, `LibraryController.addClubBookToLibrary`,
  `ClubReadingsController` (personal add during a club reading, provider rows only), `ClubBooksController`,
  `ClubPastReadController`.
- `clubBookCreateIntent` and `pastReadCreateIntent` include the source, so two providers with the same external id never
  share a mutation key (iOS did the same for club-book adds; `userBookAddIntent` is unchanged on both platforms).
