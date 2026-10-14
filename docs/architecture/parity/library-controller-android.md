# Library and UserBook controller (Android)

`SessionViewModel` delegates the library and user-book flows (hydration, annotations, page and streak-day logging, start/resume/transition reading, completion corrections, rating, notes, reviews, book reactions, removal, reading deletion and the apply/insert helpers) to `feature/library/LibraryController`.

- Moved verbatim with the same private member names (`mutableState`, `viewModelScope`, `sessionGeneration`, `pendingCompletionCorrections`). The ViewModel keeps one-line delegates, so the public API and the single `BookclubUiState` flow are unchanged.
- `setLibraryMutation`, `setLibraryError`, `finishLibraryMutation` stay in the ViewModel and reach the controller through `SessionHelpers`.
- Calls into other features (`loadStreak`, `closeAllSheets`, `loadSharedClubBook`, club projection refresh, mutation success hook) go through the small `LibraryHost` interface; the controller never calls another controller.
- `popDetail` and `PendingCompletionCorrection` were widened from private to internal. `LibraryController.kt` stays baselined (one cohesive state machine).
- verify_split against `HEAD` (`--ignore-visibility`): 0 removed; added lines are only constructor, delegate and wiring declarations.
