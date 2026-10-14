# Shared reading controller (Android)

`SessionViewModel` delegates shared reading round and poll loading and mutations (`loadSharedReadingRounds`, create/patch/action on rounds, create/vote/cancel on polls) to `feature/sharedreading/SharedReadingController`.

- Moved verbatim with the same private member names; `sharedReadingLoadGenerations` and `sharedReadingJobs` moved with it. The ViewModel keeps one-line delegates, so the public API and the single `BookclubUiState` flow are unchanged.
- `loadProduct`, `markClubBookPastRead` and `updateClubsState` stay in the ViewModel and reach the controller through `SharedReadingHost`.
- The ViewModel's `updateClubsState` delegate gained an explicit `: Unit` return type, which Kotlin needs to break a type-inference cycle between the host objects. No behavior effect.
- verify_split against `HEAD` (`--ignore-visibility`): 1 removed (that delegate line, retyped); added lines are only constructor, delegate and wiring declarations.
