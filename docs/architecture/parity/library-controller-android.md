# Library and UserBook controllers (Android)

`SessionViewModel` stays a facade over small feature controllers; the former 1447-line `LibraryController` is split by responsibility and no longer baselined.

| Controller | Folder | Owns |
| --- | --- | --- |
| `LibraryController` | `feature/library` | filter and grid selection, add ClubBook to library, remove book, `joinLibrary`, `preserveHydratedNotes`, `insertUserBook` |
| `UserBookController` | `feature/userbook` | note and annotation hydration, audience options, note-editor draft flag, rating, clearing operation errors |
| `UserBookNotesController` | `feature/userbook` | add note/review, review text, note audience and community sharing, delete note |
| `UserBookReactionsController` | `feature/userbook` | save, delete and hide book reactions |
| `ReadingController` | `feature/userbook` | page progress, streak-day logging, start/resume/transition reading, completion correction run, delete reading, progress history |
| `CompletionCorrectionLedger` | `feature/userbook` | pending completion-correction bookkeeping and recovery (not a controller; `ReadingController` receives it) |
| `UserBookAnnotationWriter` | `feature/userbook` | applies accepted annotation responses to cached entries (shared by notes and reactions) |

- Members moved verbatim with the same names. The only text changes are call-site qualifications (`annotationWriter.applyAnnotation`, `ledger.recoverableCompletionCorrection`, `ledger.pendingCompletionCorrections`, `ledger.syncPendingCompletionCorrectionState`) and `private` to `internal` on the shared ledger and writer members; `PendingCompletionCorrection` became a top-level internal class.
- The ViewModel keeps one-line delegates, so the public API and the single `BookclubUiState` flow are unchanged. `SessionHelpers` and `LibraryHost` are reused unchanged; no controller calls another controller (the writer and ledger are injected collaborators).
