# Reading goal parity manifest (Phase 2.11)

This is a free yearly reading goal (`Meta de leitura`) and an account-local planned year for
Want-to-read books. iOS is the product authority. Android mirrors the same behavior, public
component APIs, file stems, and folder slots. The transport contract is API 2.7: `GET`/`PUT
/v1/reading-goals/{year}` and `PATCH /v1/user-books/{id}` with `plannedYear`. Goal years follow the
account time zone and calendar date; they are never derived from UTC instants.

## Goal behavior

The current year through current year +10 is editable. Earlier years are read-only; a save is
refused locally and the API answers `409 READING_GOAL_YEAR_READ_ONLY`. A goal consists of up to 500 selected library books; its total is the number selected. Removing the last book removes the goal. Until
the reader explicitly chooses a year, the selection follows the account-local current year after
foreground and time-zone refresh. If that year changes while a goal request is in flight, the store
loads the new current year and retains a year the reader explicitly chose. A failed refresh keeps the last good snapshot. Only a first load shows failure (Home hides the card;
the goal view offers Try again). Selected goal books appear under the Goals / Livros heading with equal-width To read and Read tabs spanning the section, using each book’s goal-year finish state. The section has no subtitle. The progress card displays the count once in the ring and a single status; adding an unfinished book changes a reached goal back to in progress. The picker exposes library loading and a retry when the empty library could not load. iOS uses a large native sheet; Android skips the partially expanded state so the selection and save actions remain reachable. Refresh occurs on
foreground, time-zone change and badge-affecting mutations. Session loss clears the snapshot and
invalidates in-flight completions. Only selected books completed in the goal year count, including selections made after completion; each selected book counts once. Creating a first goal earns the first-reading-goal badge. Reaching the target uses calm copy. The feature has no entitlement or feature flag.

An editable goal has one book-management action. Its library picker also offers catalogue search, which adds a chosen title to the library and saves the displayed year's goal with the editor's in-progress selection. The search explains when adding will also save pending edits and enforces the 500-book limit against that draft. Existing library matches are reused. A library book also offers an action to add it to the account-local current year's goal; that shortcut reloads the selection before saving. Both paths report failures; if the library addition succeeded but the goal save failed, the reader can retry.

The picker starts with a full-width tonal Add book action with a plus, followed by a scrollable library list; Save goal and Cancel sit together in a bottom action area on both platforms. Each selected book appears on a raised primary-fixed surface, with a gently tilted cover, display title and cobalt bookmark with a check. Both platforms use `components.readingGoalSelection` for the geometry and the same level-2 shadow; an unselected row has a clear background. Native check glyphs are equivalent. The entire row remains a selectable accessibility element and its draft/save behavior is unchanged.

## Mirrored files

| Responsibility | iOS | Android |
| --- | --- | --- |
| Snapshot, pace, list page and book models | `app-ios/Bookclub/Features/ReadingGoal/Models/ReadingGoalSnapshot.swift` | `app-android/app/src/main/java/com/bookclub/app/feature/readinggoal/models/ReadingGoalSnapshot.kt` |
| Service protocol and implementation | `app-ios/Bookclub/Features/ReadingGoal/Services/ReadingGoalService.swift` | `app-android/app/src/main/java/com/bookclub/app/feature/readinggoal/services/ReadingGoalService.kt` |
| Store and request/session lifecycle | `app-ios/Bookclub/Features/ReadingGoal/Store/ReadingGoalStore.swift` | `app-android/app/src/main/java/com/bookclub/app/feature/readinggoal/store/ReadingGoalStore.kt` |
| Screen | `app-ios/Bookclub/Features/ReadingGoal/Views/ReadingGoalView.swift` | `app-android/app/src/main/java/com/bookclub/app/feature/readinggoal/views/ReadingGoalView.kt` |
| Home card | `app-ios/Bookclub/Features/ReadingGoal/Components/ReadingGoalHomeCard.swift` | `app-android/app/src/main/java/com/bookclub/app/feature/readinggoal/components/ReadingGoalHomeCard.kt` |
| Goal-book picker | `app-ios/Bookclub/Features/ReadingGoal/Components/ReadingGoalBooksSheet.swift` | `app-android/app/src/main/java/com/bookclub/app/feature/readinggoal/components/ReadingGoalBooksSheet.kt` |
| Book lists | `app-ios/Bookclub/Features/ReadingGoal/Components/ReadingGoalBookSection.swift` | `app-android/app/src/main/java/com/bookclub/app/feature/readinggoal/components/ReadingGoalBookSection.kt` |
| Progress ring | `app-ios/Bookclub/Features/ReadingGoal/Components/ReadingGoalRing.swift` | `app-android/app/src/main/java/com/bookclub/app/feature/readinggoal/components/ReadingGoalRing.kt` |
| Summary | `app-ios/Bookclub/Features/ReadingGoal/Components/ReadingGoalSummaryCard.swift` | `app-android/app/src/main/java/com/bookclub/app/feature/readinggoal/components/ReadingGoalSummaryCard.kt` |
| Year switcher | `app-ios/Bookclub/Features/ReadingGoal/Components/ReadingGoalYearSwitcher.swift` | `app-android/app/src/main/java/com/bookclub/app/feature/readinggoal/components/ReadingGoalYearSwitcher.kt` |
| Goal and planned-year copy | `app-ios/Bookclub/Core/Copy/BookclubCopy+ReadingGoal.swift` | `app-android/app/src/main/java/com/bookclub/app/core/copy/BookclubCopy+ReadingGoal.kt` |
| Copy tests | `app-ios/BookclubTests/ReadingGoalTests/ReadingGoalCopyTests.swift` | `app-android/app/src/test/java/com/bookclub/app/feature/readinggoal/ReadingGoalCopyTests.kt` |
| Snapshot tests | `app-ios/BookclubTests/ReadingGoalTests/ReadingGoalSnapshotTests.swift` | `app-android/app/src/test/java/com/bookclub/app/feature/readinggoal/ReadingGoalSnapshotTests.kt` |
| Service API contract tests | `app-ios/BookclubTests/ReadingGoalTests/ReadingGoalServiceTests.swift` | `app-android/app/src/test/java/com/bookclub/app/feature/readinggoal/ReadingGoalServiceTests.kt` |
| Store lifecycle and pagination tests | `app-ios/BookclubTests/ReadingGoalTests/ReadingGoalStoreTests.swift` | `app-android/app/src/test/java/com/bookclub/app/feature/readinggoal/ReadingGoalStoreTests.kt` |

Android also exercises app-resume dependency between streak date and goal year in
`app-android/app/src/androidTest/java/com/bookclub/app/app/StreakMonthPagingAndroidRuntimeTest.kt`:
the test holds refreshed stats before confirming the goal request uses the returned year. This
host lifecycle test lives alongside Android's instrumented streak refresh tests; the shared store
lifecycle contract remains in the paired store test files above.

## Component API parity

| Component | Shared public inputs |
| --- | --- |
| `ReadingGoalView` | `store`, `library`, `onOpenBook` |
| `ReadingGoalHomeCard` | `store`, `copy`, `onOpen` |
| `ReadingGoalYearSwitcher` | `year`, `isCurrent`, `canShowPrevious`, `canShowNext`, `copy`, `onPrevious`, `onNext` |
| `ReadingGoalSummaryCard` | `snapshot`, `isEditable`, `copy`, `onEdit` |
| `ReadingGoalRing` | `fraction`, `isCompact`, `center` |
| `ReadingGoalBookSection` | `books`, `copy`, `onOpen` |

Android supplies app-wide `copy`, `language`, and the editor dismiss action through Compose
`CompositionLocal`s; SwiftUI reads the corresponding environment values. These are stack-native
environment adapters. Android `coverURL` is `String?`; iOS uses `URL?`. The year stepper keeps
iOS's44pt layout circle and14pt glyph geometry, using the corresponding Material glyph.
Compose's native clickable expands its hit bounds to48dp without reserving48dp layout. The
ring uses the shared token geometry. Copy, tags, ordering and behavior still require the
source/native gates described below; the file inventory does not prove them. The summary card uses the same button
variant and size (`tonal`/`md` and `Tonal`/`Medium`), resolving to each platform's `labelBold`
style at 14/20 and weight 700. Its card uses the shared level-1 shadow token on both platforms: 8% primary/cobalt,
15pt/dp radius and 10pt/dp vertical offset. Compose renders the explicit shape shadow with
`dropShadow`/`DropShadowPainter`, rather than substituting native elevation. Static and pressed
shadows share the same color/radius/y model and token values; only native rasterization differs.

## Planned-year parity

The book detail row appears only for Want-to-read books. It offers current year through +10 and a
clear action, disables while the book is mutating, and uses `book.planned-year` for automation and
accessibility. Library offers the same `Read in…` choices only for Want-to-read books. The planned
year filter (Any, None, or a year) is hidden until a planned year exists and filters locally on
`userBook.plannedYear`. Its year choices come only from Want-to-read books and appear in ascending
order.

| Responsibility | iOS | Android |
| --- | --- | --- |
| API user-book model with `plannedYear` | `Features/UserBook/Models/APIUserBook.swift` | `feature/userbook/models/APIUserBook.kt` |
| Library projection model | `app-ios/Bookclub/Features/Library/Models/LibraryBook.swift` | `app-android/app/src/main/java/com/bookclub/app/feature/library/models/LibraryBook.kt` |
| Library query and planned-year filter | `app-ios/Bookclub/Features/Library/Models/LibraryQuery.swift` | `app-android/app/src/main/java/com/bookclub/app/feature/library/models/LibraryQuery.kt` |
| Book detail planned-year control | `app-ios/Bookclub/Features/UserBook/Components/PersonalBookPlannedYearSection.swift` | `app-android/app/src/main/java/com/bookclub/app/feature/userbook/components/PersonalBookPlannedYearSection.kt` |
| Library planned-year menu | `app-ios/Bookclub/Features/Library/Components/LibraryPlannedYearMenu.swift` | `app-android/app/src/main/java/com/bookclub/app/feature/library/components/LibraryPlannedYearMenu.kt` |
| Library planned-year view | `app-ios/Bookclub/Features/Library/LibraryView.swift` | `app-android/app/src/main/java/com/bookclub/app/feature/library/LibraryView.kt` |
| Library planned-year tests | `app-ios/BookclubTests/LibraryTests/LibraryPlannedYearTests.swift` | `app-android/app/src/test/java/com/bookclub/app/feature/library/LibraryPlannedYearTests.kt` |
| Home goal host | `app-ios/Bookclub/Features/Home/HomeView.swift` | `app-android/app/src/main/java/com/bookclub/app/feature/home/HomeView.kt` |
| User-book planned-year view | `app-ios/Bookclub/Features/UserBook/UserBookView.swift` | `app-android/app/src/main/java/com/bookclub/app/feature/userbook/UserBookView.kt` |
| Transport and persistence owners | `app-ios/Bookclub/Features/UserBook/Services/UserBookService+Library.swift` | `app-android/app/src/main/java/com/bookclub/app/core/product/userbook/UserBookApi.kt`, `UserBookRepository.kt` |

ReadingGoalStore now owns its observable snapshot; it neither writes SessionStore/ProductUiState nor reads a global Streak projection. Constructor inputs are the typed service, CalendarDay today provider and timezone preparation callback. Root wires profile-local today from StreakStore and performs ordered lifecycle refresh. All source async methods are suspend; native button callbacks launch in LocalBookclubTaskScope and task/refresh handlers await them. ReadingGoalList lives in the Store file on both platforms. Separate request/load generations preserve the accepted save against held GETs while still clearing the held read's busy marker. Session loss cannot republish old data or clear a newer save/page marker. selectedFailed requires both no selected snapshot and an authoritative failed year; transient refresh failure retains valid content.

The retained owner suite now uses real typed owner calls, fake calendar-day providers and session clearing rather than a whole-app preferences fixture. Held HTTP GET/PUT and controlled page requests preserve the save/session/year regressions; a real404 case distinguishes first failure from retained valid data. Final execution belongs to the integration gate.

`LibraryPlannedYearMenu` takes `entry`, `copy`, `currentYear`, and `onSelect` on both platforms.
Compose also takes `content`, `onOpenBook`, and `modifier`: Android's long-press `combinedClickable`
wraps the library row to preserve its existing tap action, and the caller's grid `weight` must land
on that outer wrapper; SwiftUI's inline `Menu` modifier attaches to the row itself. The menu choices
and mutation semantics are the same. `PersonalBookPlannedYearSection`
takes `title`, `plannedYear`, `copy`, `currentYear`, and nullable `onChange` on both platforms.
Android obtains language from its copy environment, as iOS does from SwiftUI's environment.

## Tags and accessibility

- `home.reading-goal.card`: one accessible button with count and pace in one sentence.
- `reading-goal.year`, `.year.previous`, `.year.next`: selected year and bounded navigation.
- `reading-goal.edit`: edit appears only for editable years; the card exposes count and current status together.
- `reading-goal.books`, `reading-goal.tab.to-read`, and `reading-goal.tab.read`: one section with accessible completion filters. iOS attaches the section identifier to its header so it does not override the tab identifiers.
- `reading-goal.edit`, `.book.<id>`, `.books.save`: accessible selection and save.
- `reading-goal.add-book`, `.search`, `.search.add.<id>`, and `.book.add-current`: catalogue and library shortcuts into the goal.
- `book.planned-year`: localized section title and current planned year/action as value.

## Copy keys

English and Portuguese values live in `BookclubCopy+ReadingGoal.swift` / `.kt`:
`readingGoalTitle`, `readingGoalReached`, `readingGoalSetAction`, `readingGoalEditAction`,
`readingGoalSaveAction`, `readingGoalRemoveAction`, `readingGoalPace(difference:expected:)`,
`readingGoalReadIn(year)`, `readingGoalPlannedFor(year)`, `plannedYearAction`,
`plannedYearClearAction`, `plannedYearFilter*`, `apiErrorReadingGoalYearReadOnly`,
`apiErrorPlannedYearOutOfRange`, and `apiErrorUserBookNotWantToRead`. Pace language states only
facts: “N ahead of pace”, “On pace”, or “Pace so far: X books”; never “behind”.

```parity
ios: Features/ReadingGoal
android: feature/readinggoal
ReadingGoalView <-> ReadingGoalView
ReadingGoalHomeCard <-> ReadingGoalHomeCard
ReadingGoalYearSwitcher <-> ReadingGoalYearSwitcher
ReadingGoalSummaryCard <-> ReadingGoalSummaryCard
ReadingGoalRing <-> ReadingGoalRing
ReadingGoalBookSection <-> ReadingGoalBookSection
ReadingGoalBooksSheet <-> ReadingGoalBooksSheet
ReadingGoalSnapshot <-> ReadingGoalSnapshot
ReadingGoalService <-> ReadingGoalService
ReadingGoalStore <-> ReadingGoalStore
```

The Library context menu preserves iOS's `Read in…` parent row, calendar glyph, collapsible
submenu header, ascending current-year through +10 choices, selected-year accessibility state,
and separated destructive clear action. Android uses its native popup dismissal for the system
Back key; iOS has no equivalent hardware Back action. The shared flow exercises the same visible
parent/year route on both platforms, including one failed write, the local error alert and an
explicit retry. The awaited `setPlannedYear(year, forID)` returns the applied `LibraryBook?` and
throws failures; Library catches them locally just like Swift. The pre-existing personal-book
event adapter preserves its inline error and Saved-toast behavior.


Goal year arrows, editor step controls, Home card minimum and detail Back now reserve the source `tapTarget`44 layout, using Compose clickable's native48dp hit expansion rather than reserving48dp visible layout. The native Stepper remains the documented two-button control adapter. Home's remaining controls already use44 source minima; no blanket replacement of unrelated control tokens was applied.

The Home Goal entry uses a static level1 Card shadow with a scale-only clickable label, matching Swift `BookclubPressStyle`; it does not swap shadow tokens while pressed. The native inner label wrapper preserves outer background/shadow geometry and merged accessible button action.

The five Goal leaf copy inputs now use the existing canonical `BookclubCopy`; each leaf reads the passed copy's language instead of a competing ambient language. ReadingGoalView adapts the immutable catalog at its environment boundary. Canonical Goal copy functions remain in `BookclubCopy+ReadingGoal.kt`; older internal catalog consumers delegate there without passing ProductCopy through public feature component inputs.
