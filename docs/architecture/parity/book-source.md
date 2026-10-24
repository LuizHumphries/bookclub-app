# Book source parity manifest (iOS)

Phase 2.0B. Android 2.0C ports this 1:1 with the same component names, props, testTags and copy keys.

## UI components

| Type | File | Props |
| --- | --- | --- |
| `BookSourceAttribution` | `Search/Components/BookSourceAttribution.swift` | `source`, `copy` |
| `BookSourceAttributionList` | `Search/Components/BookSourceAttribution.swift` | `items`, `copy` |

`BookSourceAttribution` draws one `labelSm` line in `onSurfaceVariant` (quiet secondary text) for `google_books` and
`open_library`, and nothing for `manual` or unknown sources. `BookSourceAttributionList` ends the Search results list
(above Show more) with one line per provider present, in order of first appearance. Book detail
(`BookSearchDetailView`) shows one line for the opened book, after the details and before the add action.

## TestTags

`search.attribution.google_books`, `search.attribution.open_library` (the same tag is used in the results list and on
book detail; only one surface is on screen at a time).

## Copy keys

| Key | EN | PT-BR |
| --- | --- | --- |
| `bookSourceAttributionGoogleBooks` | Data: Google Books | Dados: Google Books |
| `bookSourceAttributionOpenLibrary` | Data: Open Library | Dados: Open Library |

## Model and transport

- `BookSearchItem.Source`: `googleBooks`, `openLibrary`, `manual`, `unknown(String)`; wire values `google_books`,
  `open_library`, `manual`. `isProvider` is true for the first two; `isAddable` = provider row with an `externalId`.
  `Source(wireValue:)` and `Source.isProvider(wireValue:)` serve APIBook rows whose `source` is a string.
- Write bodies take `source` from the row, never a literal: `AddUserBookRequest` (`createUserBook`),
  `ClubBookMutationRequest` (`createClubBook`), `PastReadClubBookRequest` (`createPastReadClubBook`).
  Reading-record writes carry no `source`.
- Add-to-library guards (Club vault, club reading setup) accept any provider row and forward its `source`.
- Mutation keys for club-book adds include the source, so two providers with the same external id never share a key.
