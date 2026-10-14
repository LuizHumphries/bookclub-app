# Shared Reading (iOS and Android)

iOS `app-ios/Bookclub/Features/SharedReading/` and Android `feature/sharedreading`. One component per file with the same name on both platforms; behavior, copy, layout, animation and accessibility unchanged by the parity pass.

## Layout

| Slot | iOS | Android |
| --- | --- | --- |
| Screen | `SharedReadingView` | `SharedReadingScreen` |
| State and actions | `State/SharedReadingModel` (+`Actions`, `Support`; `@Observable`, the view owns it as `@State`, containers take it as `let`/`@Bindable`) | `state/SharedReadingController` (`SharedReadingHost` reaches back into the ViewModel) |
| Components | `Components/SharedReading*` | `components/SharedReading*` |
| Models and rules | `Models/` (`SharedReadingRules`, `SharedReadingCompletion`, `SharedReadingDrawPlan`, API extensions) | `models/` (presentations, poll candidates, draw plan, completion) |

The Club detail overview extensions (`ClubDetailView+SharedReading*`) live in `Features/Clubs/Detail`; see `clubs.md`. `SharedReadingClubBooks` is the Club detail section on both platforms.

## Props

Leaves take pre-localized values plus closures on iOS and `copy`, `language` plus lambdas on Android. `SharedReadingCurrentRound` is the container that wires the round, the viewer reading and the manager actions into `SharedReadingRoundCard`, `SharedReadingRoundActions` and `SharedReadingParticipantSelectionOptions`; on iOS it takes the `SharedReadingModel`, on Android the screen values and `BookclubActions`. Identical prop lists are not possible: Android reads state from `BookclubUiState`; iOS binds to the model.

## Component parity

```parity
ios: Features/SharedReading
android: feature/sharedreading
SharedReadingView <-> SharedReadingScreen
SharedReadingBlendedCover <-> SharedReadingBlendedCover
SharedReadingBookOption <-> SharedReadingBookOption
SharedReadingBooksLoadingCard <-> SharedReadingBooksLoadingCard
SharedReadingChoiceButton <-> SharedReadingChoiceButton
SharedReadingChoiceTone <-> SharedReadingChoiceTone
SharedReadingChooseAction <-> SharedReadingChooseAction
SharedReadingClubBooks <-> SharedReadingClubBooks
SharedReadingCompletionCard <-> SharedReadingCompletionCard
SharedReadingCompletionCelebration <-> SharedReadingCompletionCelebration
SharedReadingCompletionFact <-> SharedReadingCompletionFact
SharedReadingCurrentRound <-> SharedReadingCurrentRound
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
SharedReadingNoRoundCard <-> SharedReadingNoRoundCard
SharedReadingParticipantSelectionOptions <-> SharedReadingParticipantSelectionOptions
SharedReadingParticipantSelectionSheet <-> SharedReadingParticipantSelectionSheet
SharedReadingPollCard <-> SharedReadingPollCard
SharedReadingPollSetupSheet <-> SharedReadingPollSetupSheet
SharedReadingRandomDraw <-> SharedReadingRandomDraw
SharedReadingRoundActions <-> SharedReadingRoundActions
SharedReadingRoundCard <-> SharedReadingRoundCard
SharedReadingScheduleSheet <-> SharedReadingScheduleSheet
SharedReadingSelectBookCard <-> SharedReadingSelectBookCard
SharedReadingSelectedBookCard <-> SharedReadingSelectedBookCard
SharedReadingSelectedBookDetails <-> SharedReadingSelectedBookDetails
SharedReadingSetupSheet <-> SharedReadingSetupSheet
SharedReadingToolbar <-> SharedReadingToolbar
SharedReadingUnavailableState <-> SharedReadingUnavailableState
SharedReadingWaitingCard <-> SharedReadingWaitingCard
ios-only: SharedReadingChoiceButtonStyle - SwiftUI ButtonStyle for the pressed state; Compose applies the same press feedback through the bookclubPress modifier inside SharedReadingChoiceButton
ios-only: SharedReadingCompletionOverlay - SwiftUI presenter modifier (overlay on the host view); Compose shows SharedReadingCompletionCelebration from an if-block in SharedReadingScreen
ios-only: SharedReadingSheets - SwiftUI presenter modifier (.sheet on the host view); Compose shows the setup, schedule and participant sheets from if-blocks in SharedReadingScreen
android-only: SelectionIcon - Compose canvas glyph painter; iOS renders the same glyphs with SF Symbols
android-only: SelectionSurface - rim-and-fill surface; iOS uses the app-level BookclubSelectionSurface in BookclubTheme
android-only: SharedReadingSelectionSheet - Nook ModalBottomSheet chrome shared by the setup, poll-setup and participant sheets; iOS uses the .bookclubSheet modifier
android-only: SharedReadingDurationControl - Compose minus/plus stepper reused by the schedule sheet and clubs/create ClubDurationField; iOS uses the native Stepper inline
```

## Verification

- Throwaway before/after snapshots on both platforms (en-US/pt-BR, light/dark): the sheets and cards, and the full route with a mocked rounds endpoint on iOS (owner and member, no round, active with pending, suspended and active reading, scheduled, history, unknown state, error, closed club). The random-draw setup sheet is randomized by design and excluded.
- Dialogs and sheet bindings not reachable statically were checked by comparing attachment points, bindings and identifiers with the original code.

## Known size exceptions

None.
