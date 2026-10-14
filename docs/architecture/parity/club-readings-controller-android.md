# Club readings controller (Android)

`SessionViewModel` delegates club reading creation and withdrawal, pending-reading selection and activation, the returned-reading install, marking a club book past-read and the accepted-mutation club refresh to `feature/clubs/ClubReadingsController`.

- Moved verbatim with the same private member names. The ViewModel keeps one-line delegates, so the public API and the single `BookclubUiState` flow are unchanged.
- Sheet, product and club loading, club state, mutation and failure helpers, shared reading loading, library `insertUserBook`, the projection refresh and `productHasLoaded` reach the controller through `ClubReadingsHost`.
- A few ViewModel delegates (`loadSharedReadingRounds`, `insertUserBook`, `refreshClubProjectionsAfterLibraryMutation` and the matching host overrides) gained explicit `Unit` return types to break Kotlin type-inference cycles. No behavior effect.
- verify_split against `HEAD` (`--ignore-visibility`): 4 removed (those retyped delegate lines); added lines are only constructor, delegate and wiring declarations.
