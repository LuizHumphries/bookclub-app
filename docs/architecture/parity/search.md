# Search parity manifest

iOS Search lives in `app-ios/Bookclub/Features/Search/`; Android lives in
`app-android/app/src/main/java/com/bookclub/app/feature/search/`. The current Android host and
detail views are `SearchView`, `BookSearchDetailRouteView`, and `BookSearchDetailView`, and its
route model is `SearchViewModel`. This manifest records the current source inventory and the
remaining public-input/source-slot differences explicitly; a passing file inventory is not proof
that those differences satisfy strict feature parity.

## Current public inputs

| Component | iOS | Android |
| --- | --- | --- |
| `SearchView` | `model` | `model`, `onOpenDetail(itemID)` (native route callback) |
| `BookSearchDetailRouteView` | `itemID`, `model` | `itemID`, `model`, `onBack` (native route callback) |
| `BookSearchDetailView` | `item`, `model`, `showsAddAction` | `item`, `model`, `showsAddAction` |
| `SearchResultRow` | `item`, `copy`, `isAdded`, `isAdding`, `isAddDisabled`, `destination`, `onAdd` | Same responsibilities, with product-copy/language supplied through Android composition locals |
| Search detail leaves | `item`/`title`, `value`, `copy`, action closures | Corresponding item/label/value, copy and action inputs; some leaves still receive Android language explicitly |
| `AuthorBooksSheet` | `author`, source model | `author`, source model; local sheet route state and secondary model |

The route callback parameters bridge into native navigation and are candidates for the shared
`LocalNavigation` environment. Product copy and language are currently resolved through Android
composition locals, while iOS obtains `BookclubCopy` from SwiftUI environment. Any changed leaf
that still takes `ProductCopy` plus `ProductLanguage` rather than the corresponding `BookclubCopy`
contract is a public-input parity gap, not a required Compose difference.

## Models, service, and state

| Responsibility | iOS | Android |
| --- | --- | --- |
| Search result model | `Models/BookSearchItem.swift` | `models/BookSearchItem.kt` |
| Result page | `Models/BookSearchPage.swift` | `models/BookSearchPage.kt` |
| Service and add request | `Services/BookSearchService.swift` | `services/BookSearchService.kt` |
| Search state | `Store/SearchViewModel.swift` | `store/SearchViewModel.kt` |

`BookDescriptionFormatter.swift` is a separate iOS model helper; Android currently computes the
same description from `BookSearchItem.readableDescription`. This is a source decomposition gap,
not a framework requirement. iOS `CommunityRating.swift` is under Search Models, while Android
currently imports `CommunityRating` from the Core Community Notes package; this is also a source
slot mismatch to reconcile. `CommunityNote` and `CommunityNotesPage` belong to Community Notes on
both platforms.

## Component pairing (iOS <-> Android)

Machine-readable file inventory checked by `scripts/architecture/check_component_parity.py`.

```parity
ios: Features/Search
android: feature/search
SearchView <-> SearchView
BookSearchDetailRouteView <-> BookSearchDetailRouteView
BookSearchDetailView <-> BookSearchDetailView
SearchResultRow <-> SearchResultRow
SearchLoadingState <-> SearchLoadingState
SearchDetailHeader <-> SearchDetailHeader
SearchDetailFact <-> SearchDetailFact
SearchDetailLine <-> SearchDetailLine
SearchDetailAddButton <-> SearchDetailAddButton
AuthorBooksSheet <-> AuthorBooksSheet
BookSourceAttribution <-> BookSourceAttribution
BookSearchItem <-> BookSearchItem
BookSearchPage <-> BookSearchPage
BookSearchService <-> BookSearchService
SearchViewModel <-> SearchViewModel
ios-only: SearchAuthorSelection - SwiftUI Identifiable sheet-selection value; Android currently stores the selected author as nullable route-local state, which is a source/type-shape difference rather than a Compose requirement
ios-only: formattedRating - iOS helper is in its own file; Android formats the value through the shared BookclubRatingBadge
ios-only: BookDescriptionFormatter - iOS helper has a dedicated model file; Android currently computes the description in BookSearchItem, a source decomposition difference
android-only: SearchOwnership - currently unreferenced helper file; not a platform adapter and should be removed or reconciled during the strict source cleanup
```

## Verification status

The inventory is paired at the current view, model, service, and state file level. The input and
source-slot differences above remain explicit migration work; this manifest does not classify
those differences as framework exceptions or claim runtime parity from the checker result.
