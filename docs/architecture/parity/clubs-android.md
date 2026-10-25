# Clubs (Android, remaining screens)

Verbatim split (verify_split: 0 removed, 0 added) of `ClubScreens`, `ClubVaultScreen`, `ClubBookSections`, `ClubInvitationsAndOwnership`, `ClubLeaderboardAndReadings`, `ClubLoadingStates` and `ClubReactionsCard` into feature packages, one composable per file (58 files).

| Package | Contents |
| --- | --- |
| `feature/clubs` | `ClubPresentation.kt` (display/label helpers), `ClubCapabilities.kt` |
| `feature/clubs/list` | `ClubsScreen`, `ClubsFloatingActions`, `ClubListRow`, `ClubsLoadingState` |
| `feature/clubs/create` | `CreateClubScreen`, `ClubAvatarPicker`, `ClubPolicyPicker`, rule choice grid/choice/visibility, `EnterClubScreen`, `EnterClubContent` |
| `feature/clubs/detail` | `ClubDetailScreen` (composition root), `ClubDetailSection`, `ClubDetailMissingState`, `ClubDetailStatusNotices`, `ClubDetailFloatingActions`, `ClubDetailBooksSection`, `ClubDetailSharedReadingSetup`, `ClubDetailSharedReadingDialogs`, `ClubDetailTopBar`, `ClubMembersScreen`, `ClubIdentity`, `ClubStats`, participation types, loading states |
| `feature/clubs/vault` | `ClubVaultScreen` (state, effects, composition only) plus `ClubVaultBookUnavailable`, `ClubVaultManageMenu`, `ClubVaultBookHeader`, `ClubVaultLibraryRetry`, `ClubVaultProgressCard`, `ClubVaultReaderActions`, `ClubVaultPersonalRating`, `ClubVaultVerdictSection`, `ClubVaultNotesSection`, `ClubVaultSharedEntries`, `ClubVaultReactionsLink`, entries sheet, verdict, vault review and marks, loading states |
| `feature/clubs/books` | `ClubBooksSection`, `ClubBookDeckCard`, `ClubBookDeckArtwork`, `ClubBookRowCard` |
| `feature/clubs/invitations` | `ClubInvitationsScreen`, `ClubInvitationRow`, invitation presentation |
| `feature/clubs/ownership` | `OwnershipTransferScreen`, `OwnershipCandidateRow`, `OwnershipPolicyLine`, loading state |
| `feature/clubs/leaderboard`, `members`, `readings` | `ClubLeaderboard` (+row, projection), `ClubMembersSection`, `ClubReadingsSection`, `ClubEmptyRow` |
| `feature/reactions` | `ClubReactionsCard`, `StaticClubReactionLabel` |
| `feature/sharedreading` | `SharedReadingBooksLoadingCard`, `SharedReadingLoadingDetails` |

## Known size exceptions
None. `ClubVaultScreen` keeps the state holders and effects and hands hoisted values and callbacks to stateless section components (the two duplicated note-editor request lambdas became one `requestNoteEditor`). Mirrors iOS `ClubVaultView+{Body,Entries,Library,Loading,Sections}`.

No behavior, copy, layout or accessibility change.
