# Clubs controller (Android)

`SessionViewModel` delegates club loading (`loadClub`, past-read reviews, shared club book), create-club and settings drafts and images, `updateClubSettings`, close/reopen, leave and delete, and the shared club projection helpers (`updateClubsState`, `prepareClubImage`, `setClubMutation`, `setClubFailure`, `upsertClub`, `installClubProjection`, `removeClubLocally`, `publishMembershipChange`, `replaceMembership`, `replaceClubBook`, `refreshClubProjectionsAfterLibraryMutation`) to `feature/clubs/ClubsController`.

- Moved verbatim with the same private member names; the load-generation maps and shared-club-book jobs moved with it. The ViewModel keeps one-line delegates, so the public API and the single `BookclubUiState` flow are unchanged.
- `CREATE_CLUB_IMAGE_KEY` moved into the controller's companion (only the moved code used it).
- Calls into other features (`openDetail`, `closeAllSheets`, `loadProduct`, `loadSharedReadingRounds`, `refreshClubAfterAcceptedMutation`) and ViewModel-owned state (`settingsReturnClubId`, `invitationLoadGenerations`, `productHasLoaded`, `productLoadGeneration`) go through `ClubsHost`.
- verify_split against `HEAD` (`--ignore-visibility`): 0 removed; added lines are only constructor, delegate and wiring declarations.
