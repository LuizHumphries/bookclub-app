# iOS Shared Reading componentization

Scope: `SharedReadingView.swift`, `SharedReadingSelection.swift` and `ClubSharedReadingViews.swift` moved to `app-ios/Bookclub/Features/Clubs/SharedReading/` with no behavior, copy, layout, animation or accessibility change. Android counterpart: `sharedreading-android.md`.

## Models, rules and state

| File | Contents |
| --- | --- |
| `Models/SharedReadingRules.swift` | Pure helpers: error message resolution, can-start, did-finalize, needs-participant-selection, selection mutation key, eligible import records, preferred import record, deadline passed |
| `Models/LibraryBook+SharedReadingImport.swift` | `LibraryBook.sharedReadingImportRecords` |
| `Models/APISharedReadingRound+Replacing.swift` | `replacing(_:)` for a returned reading |
| `Models/APIClubBook+PastRead.swift` | `asPastRead(at:)` (file-private widened to internal) |
| `Models/SharedReadingCompletion.swift` | Completion recap value (file-private widened to internal) |
| `Models/SharedReadingSetupEntryMode.swift`, `SharedReadingDrawPlan.swift`, `SharedReadingPollSelection.swift` | Setup entry enum, local draw plan, poll selection helper |
| `SharedReadingView.swift` | Route owner: `@State` (rounds, loading generation, submission, sheets, completion), derived properties, thin `body` composed from components |
| `SharedReadingView+Content.swift` | Wiring of round data and host actions into `SharedReadingRoundCard`, `SharedReadingRoundActions`, `SharedReadingHistoryRow`; pending selection slot |
| `SharedReadingView+Support.swift` | Import-record lookup, deadline, status label and date formatting helpers |
| `SharedReadingView+Actions.swift` | load, create, update schedule, start/finalize, extend, cancel, select, completion presentation |

The view's `private` members became internal so the extensions in sibling files can reach them.

## UI components (`Components/`)

One component per file; leaves take value plus closure props.

| Component | Props |
| --- | --- |
| `SharedReadingLoadingState` | `label`, `canManage` |
| `SharedReadingHeader` | `title`, `subtitle` |
| `SharedReadingNoRoundCard` | `label` |
| `SharedReadingChooseAction` | `label`, `isSubmitting`, `onChoose` |
| `SharedReadingRoundCard` | `state`, `title`, `deadlineText`, `copy`, `content` slot |
| `SharedReadingRoundActions` | `state`, `canStart`, `isSubmitting`, `copy`, `onEditSchedule`, `onStart`, `onCancel`, `onExtend`, `onFinalize` |
| `SharedReadingHistoryRow` | `title`, `finishedText` |
| `SharedReadingToolbar` (toolbar content) | `libraryBookID`, `copy` |
| `SharedReadingCompletionOverlay` (modifier) | `completion` binding, `copy`, `reduceMotion` |
| `SharedReadingSheets` (modifier) | sheet bindings, `eligibleBooks`, `books`, `defaultDuration`, `isSubmitting`, `errorMessage`, record/deadline lookups, `onCreate`, `onUpdateSchedule`, `onSelect` |
| `SharedReadingCompletionCelebration` / `SharedReadingCompletionCard` | `completion`, `copy`, `onDismiss` |
| `SharedReadingScheduleSheet` | `round`, `isSubmitting`, `onConfirm` |
| `SharedReadingChoiceTone`, `SharedReadingChoiceButtonStyle`, `SharedReadingChoiceButton` | tone, title, detail, systemImage, isLoading, action |
| `SharedReadingParticipantSelectionSheet` / `...Options` | book, records, preferredRecordID, deadlinePassed, isSubmitting, errorMessage, onSelect, onSelectionSucceeded |
| `SharedReadingSetupSheet` | books, defaultDuration, entryMode, isSubmitting, onConfirm |
| `SharedReadingManualPicker`, `SharedReadingBookOption`, `SharedReadingRandomDraw`, `SharedReadingDrawStage`, `SharedReadingDurationPicker` | books/selection, copy, onChoose or binding |
| `SharedReadingClubBooks` | club, books, readings, rounds, currentRound, openPoll, store, copy, flags, callbacks |
| `SharedReadingSelectedBookCard`, `SharedReadingSelectBookCard`, `SharedReadingManagerSelectionCard`, `SharedReadingManagerActionButtons`, `SharedReadingPollCard`, `SharedReadingWaitingCard`, `SharedReadingBooksLoadingCard`, `SharedReadingPollSetupSheet` | as declared |

## Verification

- Throwaway before/after snapshot test (en-US/pt-BR, light/dark, PNG plus accessibility dump) over the sheets and cards: byte-identical. The random-draw setup sheet is excluded because it is randomized by design; `SharedReadingView` itself was also snapshotted with a mocked rounds endpoint (owner/member, no round, active with pending/suspended/active reading, scheduled, history, unknown state, error, closed club; 56 captures): byte-identical.
- Full `xcodebuild test` matches the known baseline; product parity and file-size checks pass.

## iOS/Android differences

None introduced. The structure now mirrors Android's one-composable-per-file `feature/sharedreading` package.
