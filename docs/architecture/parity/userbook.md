# User book / PersonalBook (iOS and Android)

iOS `app-ios/Bookclub/Features/UserBook/` and Android
`app-android/app/src/main/java/com/bookclub/app/feature/userbook/`. `LibraryStore` owns the canonical
account shelf and reading records. `UserBookModel` owns one personal-book route's state and delegates
mutations to the store and feature service.

## Layout

| Slot | iOS | Android |
| --- | --- | --- |
| Screen | `UserBookView` | `UserBookView` |
| State and actions | `State/UserBookModel` (`@Observable`; the view owns it as `@State`) | `state/UserBookModel` (route-local state retained for the navigation entry) |
| Components | `Components/PersonalBook*` | `components/PersonalBook*` |
| Models and display helpers | `Models/` (`APIUserBook`, `APIReadingRecord`, annotation and presentation types) | `models/` (`APIUserBook`, `APIReadingRecord`, annotation and presentation types) |
| Services | `Services/UserBookService.swift` and concern extensions for library, annotations and reactions | `services/UserBookService.kt` plus matching `+Library`, `+Annotations` and `+Reactions` concern files |

Shared finish components live in the app-level component folders (`Bookclub/Components/BookclubFinish*`, `BookclubNookArtBackground` on iOS; `ui/components` on Android). 

## Props

`UserBookView` receives `bookID`, canonical `LibraryStore`, account-local `plannedYearBase`, and
optional zoom namespace on both platforms. Android retains its `UserBookModel` for the navigation
entry with `rememberBookclubRouteState`; iOS retains it with `@State`. Android gets copy, dismiss,
navigation, and toast services through composition locals; these are environment adapters rather
than extra leaf props.

`PersonalBookHeader` takes `entry`, `clubName`, `hasPendingCompletionCorrection`, `copy`, `language`,
`namespace`, and `model`. The header derives the status menu actions, back action, book-details route,
cover slot, and badge slot from those values. `PersonalBookSummary` takes `title`, `author`,
`publisher`, `detailsLabel`, `detailsRoute`, `cover`, and `badges` slots. `PersonalBookBadges` takes
`statusLabel`, `isProgress`, and optional `category`. These public inputs match the iOS component
contracts; Compose resolves the details route through `LocalNavigation` and uses `ProductLanguage`
for iOS `AppLanguage`.

`PersonalBookPlannedYearSection` takes `title`, `plannedYear`, `copy`, `currentYear`, and nullable
`onChange` on both platforms.

Both platforms reconcile the account reading timezone before page-advance and completion writes.
The shared library mutation path covers Home, personal-book and Club-vault progress, including
historical `readAt` values. Partial dates and existing activity rows remain unchanged by timezone
updates; only future activity-day bucketing uses the new account zone.

Personal-book writes, including page saves, outlive navigation or dismissal on both platforms:
SwiftUI uses a button `Task`, while Android uses the session host's task scope. Android's sheet
frame supplies the scroll container for the page editor so Compose does not nest two vertical scrollers.

## Component parity

```parity
ios: Features/UserBook
android: feature/userbook
UserBookView <-> UserBookView
UserBookModel <-> UserBookModel
UserBookService <-> UserBookService
UserBookService+Library <-> UserBookService+Library
UserBookService+Annotations <-> UserBookService+Annotations
UserBookService+Reactions <-> UserBookService+Reactions
APIBook <-> APIBook
APIUserBook <-> APIUserBook
APIReadingRecord <-> APIReadingRecord
APIProgressHistory <-> APIProgressHistory
APIUserBookAnnotation <-> APIUserBookAnnotation
UserBookAnnotationKind <-> UserBookAnnotationKind
PersonalBookPlannedYearSection <-> PersonalBookPlannedYearSection
ReviewEditorSheet <-> ReviewEditorSheet
PersonalBookReviewSection <-> PersonalBookReviewSection
PersonalBookDeleteReviewDialog <-> PersonalBookDeleteReviewDialog
BookPageSheet <-> BookPageSheet
PersonalBookAnnotationFooter <-> PersonalBookAnnotationFooter
PersonalBookBadges <-> PersonalBookBadges
PersonalBookCorrectCompletionDialog <-> PersonalBookCorrectCompletionDialog
PersonalBookDeleteReadingDialog <-> PersonalBookDeleteReadingDialog
PersonalBookFinishedCard <-> PersonalBookFinishedCard
PersonalBookHeader <-> PersonalBookHeader
PersonalBookHistoryRow <-> PersonalBookHistoryRow
PersonalBookHistorySection <-> PersonalBookHistorySection
PersonalBookLoadingState <-> PersonalBookLoadingState
PersonalBookPendingImport <-> PersonalBookPendingImport
PersonalBookMenu <-> PersonalBookMenu
PersonalBookMissing <-> PersonalBookMissing
PersonalBookProgressCard <-> PersonalBookProgressCard
PersonalBookRatingSection <-> PersonalBookRatingSection
PersonalBookReactionsLink <-> PersonalBookReactionsLink
PersonalBookRemoveDialog <-> PersonalBookRemoveDialog
PersonalBookReviewEmpty <-> PersonalBookReviewEmpty
PersonalBookReviewPreview <-> PersonalBookReviewPreview
PersonalBookReviewSheet <-> PersonalBookReviewSheet
PersonalBookSummary <-> PersonalBookSummary
PersonalBookTopBar <-> PersonalBookTopBar
ios-only: PersonalBookSheets - SwiftUI presenter modifier (.sheet on the host view); Compose presents these from UserBookView with local sheet/dialog state
android-only: SheetColumn - Compose bottom-sheet column scaffold; iOS uses .bookclubSheet detents
android-only: PersonalBookSheetFrame - Nook ModalBottomSheet chrome shared by the Compose sheets; iOS uses the .bookclubSheet modifier
```

`APIUserBook`, `APIReadingRecord`, `APIBook` and annotation models now live in the paired feature
model slots. Core request adapters consume those public data types; route and feature state remain
in UserBook and Library. Android's base service composes the existing typed HTTP request adapters;
its three concern files expose the matching library, annotation and reaction operations.

## Native adapters and validation

- SwiftUI presents sheets with `.sheet` and its detent modifier; Compose uses `PersonalBookSheetFrame`
  and `SheetColumn` around `ModalBottomSheet`, plus Compose dialog primitives.
- `LibraryStore.state` is an immutable `StateFlow` snapshot for Compose; SwiftUI observes the store
  directly. Route-local models use the native navigation-entry retention adapter on Android and
  `@State` on iOS.
- `PersonalBookReactionsLink` takes `userBookID`, `title` and `seeAllLabel` on both platforms.
  Android resolves its destination through `LocalNavigation`; SwiftUI uses `NavigationLink`.
- Progress-history pagination now lives beside Android's app-level `ui/ProgressHistorySection.kt`,
  matching iOS `Bookclub/Components/ProgressHistorySection.swift`; it is outside both UserBook
  feature inventory blocks.
- The current legacy-host migration compile and runtime gates are in progress. This manifest does
  not claim that screen, sheet or dialog runtime comparison is complete.
