# Club books controller (Android)

`SessionViewModel` delegates adding club books, past-read import and review resolution, the club book picker search, `mutateClubBook`, finish, extend-grace and delete to `feature/clubs/ClubBooksController`.

- Moved verbatim with the same private member names; `clubBookSearchJob`, `clubBookSearchGeneration`, `bookPickerMutationGeneration`, `bookPickerMutationIntent` and `clubBookSearchGate` moved with it. The ViewModel keeps one-line delegates, so the public API and the single `BookclubUiState` flow are unchanged.
- Sheet, product, club, badge and past-read loading, club state, mutation and failure helpers, the accepted-mutation refresh and `replaceClubBook` reach the controller through `ClubBooksHost`.
- Three ViewModel delegates gained explicit `Unit` return types to break Kotlin type-inference cycles. No behavior effect.
- verify_split against `HEAD` (`--ignore-visibility`): 3 removed (those retyped delegate lines); added lines are only constructor, delegate and wiring declarations.
