# Clubs controllers (Android)

`SessionViewModel` stays a facade; the former 753-line `ClubsController` is split by responsibility into `feature/clubs` types and is no longer baselined. `ClubsControllers` is the composition root the ViewModel builds once.

| Type | Owns |
| --- | --- |
| `ClubsController` | `loadClub`, past-read reviews, shared club book loads, their generation maps and jobs, `refreshClubProjectionsAfterLibraryMutation` |
| `ClubDraftsController` | create-club and settings drafts, club image select/remove and `prepareClubImage`, `createClub` |
| `ClubLifecycleController` | `updateClubSettings`, close/reopen, leave, delete |
| `ClubsProjectionWriter` | shared projection writes (not a controller; injected): `updateClubsState`, `setClubMutation`, `setClubFailure`, `upsertClub`, `installClubProjection`, `removeClubLocally`, `publishMembershipChange`, `replaceMembership`, `replaceClubBook`, plus club removal and load generations |
| `ClubLoadHost` | `ClubsHost` plus `loadClub`, so drafts and lifecycle reach the loader through the composition root instead of calling another controller |

- Members moved verbatim with the same names. The only text changes are call-site qualification (`projection.updateClubsState`, ...) and `private` to `internal` where another type now reads a member.
- The ViewModel keeps one-line delegates, so the public API and the single `BookclubUiState` flow are unchanged.
- `ClubsHost` is reused unchanged for cross-feature calls and ViewModel-owned state.
