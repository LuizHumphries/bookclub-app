# Shared Reading (iOS and Android)

This is the source inventory for the typed Shared Reading migration. iOS authority is `app-ios/Bookclub/Features/SharedReading/`; Android is `app-android/app/src/main/java/com/bookclub/app/feature/sharedreading/`. The route, state owner, component names and product input names now match. Runtime validation is recorded separately below.

## Files and ownership

| Responsibility | iOS | Android |
| --- | --- | --- |
| Route | `SharedReadingView.swift` | `SharedReadingView.kt` |
| State, binding and derived projections | `State/SharedReadingModel.swift` | `state/SharedReadingModel.kt` |
| Load and mutations | `State/SharedReadingModel+Actions.swift` | `state/SharedReadingModel+Actions.kt` |
| Dates and import-record projections | `State/SharedReadingModel+Support.swift` | `state/SharedReadingModel+Support.kt` |
| Setup/schedule/participation presentation | `Components/SharedReadingSheets.swift` | `components/SharedReadingSheets.kt` |
| Completion presentation | `Components/SharedReadingCompletionOverlay.swift` | `components/SharedReadingCompletionOverlay.kt` |
| Choice styling | `Components/SharedReadingChoiceButtonStyle.swift` | `components/SharedReadingChoiceButtonStyle.kt` |
| Pure rules and values | `Models/SharedReadingRules`, `SharedReadingCompletion`, `SharedReadingDrawPlan`, `SharedReadingPollSelection`, `SharedReadingSetupEntryMode` | Same names under `models/` |
| Model concern extensions | `Models/APISharedReadingRound+Replacing`, `APIClubBook+PastRead`, `LibraryBook+SharedReadingImport` | Same names under `models/` |

`SharedReadingScreen`, `state/SharedReadingController` and `state/SharedReadingHost` are retired. `SharedReadingClubBooksPresentation` belongs to `Features/Clubs/Books/Models` and `feature/clubs/books/models`, with `currentRound`, `openPoll` and `resolve` on that type. Its source pairing is owned by `clubs.md`.

Club detail owns its separate overview state in `ClubDetailView+SharedReadingLoading` / `+SharedReadingActions`. `ClubDetailBooksSection` and `ClubSharedReadingSheets` pass typed values, callbacks and bindings into this feature. Their files are paired under `clubs.md`.

## Product interfaces

| Owner / component | Product inputs, in source order |
| --- | --- |
| `SharedReadingView` | `clubID`, `club`, `books`, `store`, `service` |
| `SharedReadingModel` | Constructor: `clubID`, `store`, `service`; `bind(club, books, copy, locale)` |
| Model mutation methods | `createRound(bookID, startsAt, duration)`, `updateSchedule(round, startsAt, duration)`, `perform(command, round)`, `extend(round, days)`, `cancel(round)`, `select(reading, selection, recordID)` |
| Model load/support methods | `load`, `beginLoadGeneration`, `presentParticipantSelectionIfNeeded`, `replaceRound`, `presentCompletionIfNeeded(previousRounds, updatedRounds)`, `presentCompletion(round)`, `eligibleImportRecords(round, deadlinePassed)`, `preferredImportRecordID(round)`, `hasDeadlinePassed(round)`, `formattedDate(value)`, `isoString(date)` |
| `SharedReadingCurrentRound` | `model`, `round`, `copy` |
| `SharedReadingSetupSheet` | `books`, `defaultDuration`, `entryMode = Manual`, `isSubmitting`, async `onConfirm(bookID, startsAt, duration) -> Bool` |
| `SharedReadingScheduleSheet` | `round`, `isSubmitting`, async `onConfirm(startsAt, duration) -> Bool` |
| `SharedReadingPollSetupSheet` | `books`, `isSubmitting`, async `onConfirm(bookIDs) -> Bool` |
| `SharedReadingParticipantSelectionSheet` | `book`, `records`, `preferredRecordID`, `deadlinePassed`, `isSubmitting`, `errorMessage`, async `onSelect(selection, recordID) -> Bool`, optional `onSelectionSucceeded` |
| `SharedReadingParticipantSelectionOptions` | `records`, `preferredRecordID`, `deadlinePassed`, `isSubmitting`, `errorMessage`, `copy`, async `onSelect`, optional `onSelectionSucceeded` |
| `SharedReadingRoundActions` | `state`, `canStart`, `isSubmitting`, `copy`, `onEditSchedule`, `onStart`, `onCancel`, `onExtend`, `onFinalize` |
| `SharedReadingSelectedBookCard` | `round`, `book`, `totalBookCount`, `copy`, `showsPendingParticipantAction = false`, `onOpenBook`, `onOpenPendingParticipantSelection`, `onViewBooks` |
| `SharedReadingSelectedBookDetails` | `title`, `author`, `stateLabel`, `timingLabel`, optional `pendingHint`, `titleLineLimit = 3` |
| `SharedReadingHistoryRow` | `title`, `finishedText` |
| `SharedReadingToolbar` | `libraryBookID`, `copy` |
| Manual/random choice | `SharedReadingManualPicker(books, selectedBookID, copy, onChoose)`; `SharedReadingRandomDraw(books, copy, onChoose)`; both callbacks carry the selected book ID |
| Duration | `SharedReadingDurationPicker(duration binding, copy)`; `SharedReadingDurationPreset(days, title, isSelected, copy, onSelect)` |
| `SharedReadingChoiceButton` | `title`, `detail`, `systemImage`, `tone`, `isLoading`, `action` |
| `SharedReadingChoiceButtonStyle` | `tone`, `isLoading`; native label/action/enabled arguments represent Swift `ButtonStyle.Configuration` and `isEnabled` |
| `SharedReadingCompletionOverlay` | `completion` binding, `copy`, `reduceMotion` |

The model owns `rounds`, load/submission state, `showingSetup`, `editingRound`, `participantSelectionRound`, deferred participant selection, selection mutation IDs, refresh revisions, finalized-book dates and completion deduplication. Containers read that owner and leaves receive its typed projections. Loading generations reject older responses; accepted participant selection invalidates older loads and preserves one request ID across explicit retry. Successful responses install before follow-up refreshes.

The setup and poll sheets keep their local saving/failure state until their async callback returns. Their success closes the corresponding binding. Participant options preserve the failed choice for explicit retry. A four-option poll shortlist and duration range 1...365 are existing protocol/UI bounds.

## Native adapters

- `ui.rememberBookclubRouteState("shared-reading.$clubID")` retains the route model through the root's per-entry `ViewModelStore` registry. `ui.LocalBookclubTaskScope` represents Swift unstructured `Task` lifetime through sheet disposal. `LocalDismiss` is supplied by the presentation wrapper for its binding.
- Android model callbacks compare the captured presentation generation with the session-owned `ClubService` generation before/after awaits. Authentication invalidation remains owned by the shell/service; no token or user cache lives in this model.
- Kotlin `MutableState` arguments represent `@Binding`; native content slots represent Swift `ViewModifier.Content`. Native `Modifier` and enabled inputs represent attached Swift view modifiers/environment. `ImageVector`/`SelectionGlyph` select native equivalents of SF Symbols.
- `Instant` represents Foundation `Date`; `isoString` emits whole-second ISO8601 like the Swift formatter. Date/time dialogs, timestamp parsing and localized formatting are Android framework adapters in `SharedReadingPresentation.kt`. `SharedReadingDurationControl` implements the native Stepper used by `ClubDurationField`.
- Kotlin's nullable `SharedReadingDrawPlan.create(bookIDs, winnerID)` replaces the Swift failable initializer; constructors cannot return null. The properties and lookup are `bookIDs`, `landingIndex`, `winnerID` and `bookID(index)`.
- Android's asset-backed copy catalog is supplied through `bind` before the route task runs. `BookclubCopy` remains the typed input to components; sheets read it through the shared environment.

## Component and source pairing

The checker inventories source presence. These rows do not certify runtime behavior.

```parity
ios: Features/SharedReading
android: feature/sharedreading
APIClubBook+PastRead <-> APIClubBook+PastRead
APISharedReadingRound+Replacing <-> APISharedReadingRound+Replacing
LibraryBook+SharedReadingImport <-> LibraryBook+SharedReadingImport
SharedReadingBlendedCover <-> SharedReadingBlendedCover
SharedReadingBookOption <-> SharedReadingBookOption
SharedReadingBooksLoadingCard <-> SharedReadingBooksLoadingCard
SharedReadingChoiceButton <-> SharedReadingChoiceButton
SharedReadingChoiceButtonStyle <-> SharedReadingChoiceButtonStyle
SharedReadingChoiceTone <-> SharedReadingChoiceTone
SharedReadingChooseAction <-> SharedReadingChooseAction
SharedReadingClubBooks <-> SharedReadingClubBooks
SharedReadingCompletion <-> SharedReadingCompletion
SharedReadingCompletionCard <-> SharedReadingCompletionCard
SharedReadingCompletionCelebration <-> SharedReadingCompletionCelebration
SharedReadingCompletionFact <-> SharedReadingCompletionFact
SharedReadingCompletionOverlay <-> SharedReadingCompletionOverlay
SharedReadingCurrentRound <-> SharedReadingCurrentRound
SharedReadingDrawPlan <-> SharedReadingDrawPlan
SharedReadingDrawStage <-> SharedReadingDrawStage
SharedReadingDurationPicker <-> SharedReadingDurationPicker
SharedReadingDurationPreset <-> SharedReadingDurationPreset
SharedReadingHeader <-> SharedReadingHeader
SharedReadingHistoryRow <-> SharedReadingHistoryRow
SharedReadingLoadingDetails <-> SharedReadingLoadingDetails
SharedReadingLoadingState <-> SharedReadingLoadingState
SharedReadingManagerAction <-> SharedReadingManagerAction
SharedReadingManagerSelectionCard <-> SharedReadingManagerSelectionCard
SharedReadingManualPicker <-> SharedReadingManualPicker
SharedReadingModel <-> SharedReadingModel
SharedReadingModel+Actions <-> SharedReadingModel+Actions
SharedReadingModel+Support <-> SharedReadingModel+Support
SharedReadingNoRoundCard <-> SharedReadingNoRoundCard
SharedReadingParticipantSelectionOptions <-> SharedReadingParticipantSelectionOptions
SharedReadingParticipantSelectionSheet <-> SharedReadingParticipantSelectionSheet
SharedReadingPollCard <-> SharedReadingPollCard
SharedReadingPollSelection <-> SharedReadingPollSelection
SharedReadingPollSetupSheet <-> SharedReadingPollSetupSheet
SharedReadingRandomDraw <-> SharedReadingRandomDraw
SharedReadingRoundActions <-> SharedReadingRoundActions
SharedReadingRoundCard <-> SharedReadingRoundCard
SharedReadingRules <-> SharedReadingRules
SharedReadingScheduleSheet <-> SharedReadingScheduleSheet
SharedReadingSelectBookCard <-> SharedReadingSelectBookCard
SharedReadingSelectedBookCard <-> SharedReadingSelectedBookCard
SharedReadingSelectedBookDetails <-> SharedReadingSelectedBookDetails
SharedReadingSetupEntryMode <-> SharedReadingSetupEntryMode
SharedReadingSetupSheet <-> SharedReadingSetupSheet
SharedReadingSheets <-> SharedReadingSheets
SharedReadingToolbar <-> SharedReadingToolbar
SharedReadingUnavailableState <-> SharedReadingUnavailableState
SharedReadingView <-> SharedReadingView
SharedReadingWaitingCard <-> SharedReadingWaitingCard
android-only: SelectionIcon - Native glyph painter for the SF Symbol values used by the matched components
android-only: SelectionSurface - Native rim-and-fill primitive corresponding to the shared Swift BookclubSelectionSurface
android-only: SelectionGlyph - Native symbol identifiers used by SelectionIcon; Swift uses SF Symbol string values
android-only: SharedReadingSelectionSheet - ModalBottomSheet chrome and interaction-dismissal adapter for the matched Swift sheet content
android-only: SharedReadingDurationControl - Native Stepper primitive used by ClubDurationField; Swift uses its framework Stepper
android-only: SharedReadingPresentation - Android DatePicker/TimePicker, timestamp and locale formatting adapters
```

## Verification status

Current source has a dedicated HTTP owner test file, `feature/sharedreading/state/SharedReadingModelTests.kt`, for a held older GET versus newer state, former-session response fencing and same-wire-ID retry after503. Existing `SharedReadingSelectionTest` and `SharedReadingClubBooksPresentationTest` assertions have been ported to canonical owners. These tests and the integrated Shared Reading UI compile are pending at this checkpoint. Historical snapshot notes for the former global-controller implementation are not evidence for this migration. Root owns final native and integrated verification.
