# Clubs (Android, remaining screens)

Verbatim split (verify_split: 0 removed, 0 added) of `ClubScreens`, `ClubVaultScreen`, `ClubBookSections`, `ClubInvitationsAndOwnership`, `ClubLeaderboardAndReadings`, `ClubLoadingStates` and `ClubReactionsCard` into feature packages, one composable per file (58 files).

| Package | Contents |
| --- | --- |
| `feature/clubs` | `ClubPresentation.kt` (display/label helpers), `ClubCapabilities.kt` |
| `feature/clubs/list` | `ClubsScreen`, `ClubsFloatingActions`, `ClubListRow`, `ClubsLoadingState` |
| `feature/clubs/create` | `CreateClubScreen`, `ClubImagePicker`, `ClubPolicyPicker`, rule choice grid/choice/visibility, `EnterClubScreen`, `EnterClubContent` |
| `feature/clubs/detail` | `ClubDetailScreen`, `ClubDetailTopBar`, `ClubMembersScreen`, `ClubIdentity`, `ClubStats`, participation types, loading states |
| `feature/clubs/vault` | `ClubVaultScreen`, entries sheet, verdict, vault note and marks, loading states |
| `feature/clubs/books` | `ClubBooksSection`, `ClubBookDeckCard`, `ClubBookDeckArtwork`, `ClubBookRowCard` |
| `feature/clubs/invitations` | `ClubInvitationsScreen`, `ClubInvitationRow`, invitation presentation |
| `feature/clubs/ownership` | `OwnershipTransferScreen`, `OwnershipCandidateRow`, `OwnershipPolicyLine`, loading state |
| `feature/clubs/leaderboard`, `members`, `readings` | `ClubLeaderboard` (+row, projection), `ClubMembersSection`, `ClubReadingsSection`, `ClubEmptyRow` |
| `feature/reactions` | `ClubReactionsCard`, `StaticClubReactionLabel` |
| `feature/sharedreading` | `SharedReadingBooksLoadingCard`, `SharedReadingLoadingDetails` |

## Known size exception
- `ClubVaultScreen.kt` (one ~560-line composable) stays baselined; splitting it needs state hoisting, which is a logic change.

No behavior, copy, layout or accessibility change.
