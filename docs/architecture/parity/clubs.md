# iOS Clubs componentization

Scope: every `Club*.swift`, `CreateClubView.swift` and `ClubDetailView.swift` file at the root of `app-ios/Bookclub/` now lives under `app-ios/Bookclub/Features/Clubs/<Area>/`. No behavior, copy, layout, animation or accessibility change; no type renames. Shared Reading is documented in `shared-reading.md`; Vault and Contract were already split. Android counterpart: see the clubs Android doc.

## Layout

| Area | Screens / coordinators | Models | Components |
| --- | --- | --- | --- |
| `Overview/` | `ClubsView`, `EnterClubView`, `ClubDetailView` (state, init, computed; thin composition in `+Body`) with state-holder extensions `+Observers`, `+Actions` | `ClubSnapshot`, `ClubSnapshotSupport`, `ClubRequests`, `ClubDetailProjection`, `ClubDetailSurfaceCapabilities`, `ClubLeaderboardProjection`, `ClubFreePolicy` | `ClubRow`, `ClubsLoadingState`, `ClubCreationLimitSheet`, `ClubBookLimitExplanation`, `ClubIdentityHeader`, `ClubMark`, `ClubStatsStrip`, `ClubCompetition`, `ClubCompetitionRow`, `ClubAvatarSlot`, `ClubReadingRow`, `ClubDetailLoadingState`, `ClubDetailEmptyRow`, `Components/`: `ClubDetailTopBar` (toolbar), `ClubDetailHeader` (+ `ClubLifecycleStatus` slot, `ClubReadOnlyNotice`, `ClubPastReadReviewBanner/Error`), `ClubDetailSection` (slot), `ClubMembersSection`, `ClubReadingsSection`, `ClubDetailFloatingActions`, `ClubDetailErrorState`, sheet modifiers `ClubBookSheets`, `ClubSharedReadingSheets`, `ClubMemberSheets`, `ClubManagementSheets`, `ClubLeaveSheetModifier`; `Models/ClubStatistics` |
| `Books/` | `ClubBooks`, `ClubBookPickerView` (state, init; thin composition in `+Body`, state-holder extensions `+Search`, `+Add`) | `ClubBookState`, presentation types, `ClubBookSearchRequestGate`, error-message helpers | `ClubBookRow`, `ClubBookDeckCard`, `ClubBookDeckArtwork`, `ClubBookCollectionTabs`, `ClubBookCollectionDrawerContent`, `ClubBooksDrawer`, `ClubBookSignal`, `ClubBookSearchRow`, `ClubBookSearchLoading`, `ClubBookPickerSearchSection`, `ClubBookPickerToolbar`, `ClubBookPickerSheets` (+ `ClubBookPickerDetailDestination`), `PastReadReviewSheet`, `PastReadSetupSheet` |
| `Books/Management/` | `ClubBookManagementCoordinator` + `+Intents`, `+Execution`, `+Failures` | capability, state enums, `ClubService+BookManagement` | `ClubBookManagementSheet` |
| `Vault/` | `ClubVaultView` (state, init, derived props; thin composition in `+Body`) with state-holder extensions `+Observers`, `+Shelf`, `+Library`, `+Loading` | `ClubVaultVerdicts`, `ClubVaultNoteContext`, `OpenedClubReview` | `Components/`: `ClubVaultBookHeader`, `ClubVaultReaderActions`, `ClubVaultAddToLibrary`, `ClubVaultLibraryRetry`, `ClubVaultManageMenu`, `ClubVaultToolbar`, `ClubVaultPersonalRating`, `ClubVaultVerdictSection`, `ClubVaultNotesSection` (+ `ClubVaultNotesHeader`, `ClubVaultEntryList`), `ClubVaultReactionsLink`, `ClubVaultLoadError`, `ClubEntriesSheet` (+ `ClubEntriesPager`), `ClubOpenedReviewSheet`, `ClubVaultSafetyReportSheet`; modifiers `ClubVaultPersonalSheets`, `ClubVaultEntrySheets`, `ClubVaultCoordinatorSheets`, `ClubVaultConfirmations`. Replaces `+Sections` and `+Entries`; same names as Android `ClubVault*` |
| `Members/` | `ClubMembersView` (state, init, refresh; composition in `+Body`) | `ClubMemberChange` | `ClubMemberRow`, `ClubMemberActionsSheet`, `ClubMemberActionRow`, `ClubMemberConfirmSheet`, `BookclubMemberLoadingRows`, `ClubMembersList`, `ClubMembersSheets` |
| `Invitations/` | `ClubInvitationsView` (state, init, confirmation reconcile; composition in `+Body`), `ClubInvitationsCoordinator` + `+Loading`, `+Revoke`, `InvitationIssueCoordinator` | `APIClubInvitation`, `ClubInvitationStatusPresentation`, `ClubInvitationsState`, `ClubInviteSharePayload` | `ClubInviteSheet`, `ClubInvitationRow`, `ClubInvitationRevokeSheet`, `ClubInvitationsLoadingState`, `ClubInvitationsList`, `ClubInvitationsEmptyState`, `ClubInvitationsAccessLost`, `ClubInvitationsSheets` |
| `Settings/` | `ClubSettingsView` (state, init, save/image actions; thin composition in `+Body`) | none | `Components/`: `ClubSettingsNotices`, `ClubSettingsFields`, `ClubSettingsRulesSection`, `ClubSettingsInvitationsLink`, `ClubSettingsDeleteAction`, `ClubSettingsToolbar`, `ClubSettingsSheets`; `ClubRulesFields` and `ClubRulePicker` live in `Create/Components/` and are shared with Create; plus `ClubReadingSetupSheet`, `ClubDeleteSheet` |
| `Create/` | `CreateClubView` (state, save/image actions; composition in `+Body`) | none | `ClubCreateHeader`, `ClubCreateFields`, `ClubCreateRulesSection`, `ClubRulesFields` + `ClubRulePicker` (shared with Settings), `ClubImagePicker`, `ClubDurationField`, `ClubPhotoPickerLabel`, `ClubRuleChoiceGrid`, `ClubRulesInfoSheet`, `ClubRulesInfoBlock` |
| `Lifecycle/` | `ClubLifecycleCoordinator` + `+Mutations`, `+Refresh`; `ClubDetailView+Lifecycle` (ownership/leave entry points) | `ClubLifecycleState`, `ClubCloseSheetPolicy` | `ClubCloseSheet` |
| `Lifecycle/Leave/` | `ClubLeaveCoordinator` + `+Actions`, `+Convergence` | `ClubLeaveState` | `ClubLeaveSheet` |
| `Lifecycle/OwnershipTransfer/` | `ClubOwnershipTransferView`, `ClubOwnershipTransferCoordinator` + `+Selection`, `+Commit`, `+Refresh` | candidate, resolver, state, failure | `OwnershipTransferCandidateRow`, `ClubOwnershipTransferConfirmationSheet` |
| `Lifecycle/Withdrawal/` | `ClubReadingWithdrawalCoordinator` + `+Actions`, `+Refresh` | `ClubReadingWithdrawalState` | `ClubReadingWithdrawalSheet` |

Shared-reading logic extracted from `ClubDetailView` lives in `SharedReading/ClubDetailView+SharedReadingLoading.swift` and `+SharedReadingActions.swift`.

`Models/` holds the former `ClubModels.swift` (one file per API type group: `ClubState`, `ClubAccess`, `ClubServiceError`, `APIClub`, memberships, books, shared, annotations, readings, `ClubImageCache`). `Services/` (with `Services/Contract`) holds `ClubService` (stored state, init) with extensions by concern: `+Commands`, `+Snapshots`, `+Overlays`, `+Lifecycle`, `+Books`, `+Reactions`, `+Invitations`, `+Members`, plus `ClubReadingRequests`. Service/model moves rely on the existing unit tests (no UI to snapshot). `private(set)` state on `ClubService` is internally settable so the extensions can mutate it.

Parity pass layout: iOS `Services/`, `Models/` (join feedback, reading, summary) and `State/` subfolders (coordinators) are non-component folders. Android mirrors them with `feature/clubs/state/` (controllers, hosts, projection writers) and `models/` subpackages (presentation and projection types). Android Overview/list/leaderboard/readings/members composables were regrouped into `detail/`, with `ClubReadingSetupSheet` under `settings/`.

## Large types split by extension

`ClubDetailView` and the six coordinators keep stored properties, typealiases, nested types and initializers in the primary file; methods and computed views moved to `extension` files grouped by concern. Access changes required by the split, all widened from `private`/`private(set)`/`fileprivate` to internal: members of those types, plus the types listed in the Models column that were file-private. Coordinator `private(set)` state became internally settable inside the module; callers still only mutate it through the coordinator methods.

## Props of reusable leaves

Leaves take value inputs plus closures (rows: model value plus `onTap`/action closures; sheets: model, `isSubmitting`/phase value, `onConfirm`/`onCancel`; `ClubBookRow`: book, readings, flags, callbacks). The large screens (`ClubDetailView`, `ClubSettingsView`, `ClubMembersView`, `ClubInvitationsView`, `ClubBookPickerView`) remain stateful containers that own services.

## Verification

- Throwaway before/after snapshot test (en-US/pt-BR, light/dark, PNG plus accessibility dump) over header, members, limits, create, invitations, book rows and past-read sheets: 56 files byte-identical (the book deck snapshots that contain randomized ordering are excluded; the book view snapshot covers the same component).
- Screens needing a live `ClubService` (`ClubDetailView`, coordinators) are covered by compilation and the existing coordinator unit tests, which are untouched.
- Full `xcodebuild test` matches the known baseline; product parity and file-size checks pass.

## iOS and Android differences

Unchanged by this work. Android keeps its own club screens under `feature/clubs`; the parity script now reads the backdrop evidence from `Features/Clubs/**`.

## Component parity

```parity
ios: Features/Clubs
android: feature/clubs
skip: SharedReading - iOS Clubs/SharedReading is documented in shared-reading.md; Android feature/sharedreading is a separate pending feature
ClubsView <-> ClubsScreen
EnterClubView <-> EnterClubScreen
ClubDetailView <-> ClubDetailScreen
ClubMembersView <-> ClubMembersScreen
ClubInvitationsView <-> ClubInvitationsScreen
ClubVaultView <-> ClubVaultScreen
CreateClubView <-> CreateClubScreen
ClubOwnershipTransferView <-> OwnershipTransferScreen
ClubSettingsView <-> ClubSettingsSheet
ClubBookPickerView <-> ClubBookPickerSheet
PastReadSetupSheet <-> ClubPastReadSetupPane
BookclubMemberLoadingRows <-> BookclubMemberLoadingRows
ClubBookCollectionDrawerContent <-> ClubBookCollectionDrawerContent
ClubBookCollectionTabs <-> ClubBookCollectionTabs
ClubBookDeckArtwork <-> ClubBookDeckArtwork
ClubBookDeckCard <-> ClubBookDeckCard
ClubBookLimitExplanation <-> ClubBookLimitExplanation
ClubBookManagementSheet <-> ClubBookManagementSheet
ClubBookPickerSearchSection <-> ClubBookPickerSearchSection
ClubBookRow <-> ClubBookRow
ClubBookSearchLoading <-> ClubBookSearchLoading
ClubBookSearchRow <-> ClubBookSearchRow
ClubBookSignal <-> ClubBookSignal
ClubBooks <-> ClubBooks
ClubBooksDrawer <-> ClubBooksDrawer
ClubCloseSheet <-> ClubCloseSheet
ClubCompetition <-> ClubCompetition
ClubCompetitionRow <-> ClubCompetitionRow
ClubCreateFields <-> ClubCreateFields
ClubCreateHeader <-> ClubCreateHeader
ClubCreateRulesSection <-> ClubCreateRulesSection
ClubCreationLimitSheet <-> ClubCreationLimitSheet
ClubDeleteSheet <-> ClubDeleteSheet
ClubDetailBooksSection <-> ClubDetailBooksSection
ClubDetailEmptyRow <-> ClubDetailEmptyRow
ClubDetailErrorState <-> ClubDetailErrorState
ClubDetailFloatingActions <-> ClubDetailFloatingActions
ClubDetailHeader <-> ClubDetailHeader
ClubDetailLoadingState <-> ClubDetailLoadingState
ClubDetailSection <-> ClubDetailSection
ClubDetailTopBar <-> ClubDetailTopBar
ClubDurationField <-> ClubDurationField
ClubEntriesPager <-> ClubEntriesPager
ClubEntriesSheet <-> ClubEntriesSheet
ClubIdentityHeader <-> ClubIdentityHeader
ClubImagePicker <-> ClubImagePicker
ClubInvitationRevokeSheet <-> ClubInvitationRevokeSheet
ClubInvitationRow <-> ClubInvitationRow
ClubInvitationsEmptyState <-> ClubInvitationsEmptyState
ClubInvitationsList <-> ClubInvitationsList
ClubInvitationsLoadingState <-> ClubInvitationsLoadingState
ClubInviteSheet <-> ClubInviteSheet
ClubLeaveSheet <-> ClubLeaveSheet
ClubLifecycleStatus <-> ClubLifecycleStatus
ClubMemberActionRow <-> ClubMemberActionRow
ClubMemberActionsSheet <-> ClubMemberActionsSheet
ClubMemberConfirmSheet <-> ClubMemberConfirmSheet
ClubMemberRow <-> ClubMemberRow
ClubMembersList <-> ClubMembersList
ClubMembersSection <-> ClubMembersSection
ClubOpenedReviewSheet <-> ClubOpenedReviewSheet
ClubOwnershipTransferConfirmationSheet <-> ClubOwnershipTransferConfirmationSheet
ClubPastReadReviewBanner <-> ClubPastReadReviewBanner
ClubPastReadReviewError <-> ClubPastReadReviewError
ClubReadOnlyNotice <-> ClubReadOnlyNotice
ClubReadingRow <-> ClubReadingRow
ClubReadingSetupSheet <-> ClubReadingSetupSheet
ClubReadingWithdrawalSheet <-> ClubReadingWithdrawalSheet
ClubReadingsSection <-> ClubReadingsSection
ClubRow <-> ClubRow
ClubRuleChoice <-> ClubRuleChoice
ClubRuleChoiceGrid <-> ClubRuleChoiceGrid
ClubRulePicker <-> ClubRulePicker
ClubRulesFields <-> ClubRulesFields
ClubRulesInfoBlock <-> ClubRulesInfoBlock
ClubRulesInfoSheet <-> ClubRulesInfoSheet
ClubSettingsDeleteAction <-> ClubSettingsDeleteAction
ClubSettingsFields <-> ClubSettingsFields
ClubSettingsInvitationsLink <-> ClubSettingsInvitationsLink
ClubSettingsNotices <-> ClubSettingsNotices
ClubSettingsRulesSection <-> ClubSettingsRulesSection
ClubSharedReadingSheets <-> ClubSharedReadingSheets
ClubStatsStrip <-> ClubStatsStrip
ClubVaultAddToLibrary <-> ClubVaultAddToLibrary
ClubVaultBookHeader <-> ClubVaultBookHeader
ClubVaultEntry <-> ClubVaultEntry
ClubVaultEntryList <-> ClubVaultEntryList
ClubVaultLibraryRetry <-> ClubVaultLibraryRetry
ClubVaultLoadError <-> ClubVaultLoadError
ClubVaultLoadingRows <-> ClubVaultLoadingRows
ClubVaultLoadingState <-> ClubVaultLoadingState
ClubVaultManageMenu <-> ClubVaultManageMenu
ClubVaultNote <-> ClubVaultNote
ClubVaultNotesHeader <-> ClubVaultNotesHeader
ClubVaultNotesSection <-> ClubVaultNotesSection
ClubVaultPersonalRating <-> ClubVaultPersonalRating
ClubVaultProgress <-> ClubVaultProgress
ClubVaultReactionsLink <-> ClubVaultReactionsLink
ClubVaultReaderActions <-> ClubVaultReaderActions
ClubVaultVerdict <-> ClubVaultVerdict
ClubVaultVerdictLoading <-> ClubVaultVerdictLoading
ClubVaultVerdictSection <-> ClubVaultVerdictSection
ClubsLoadingState <-> ClubsLoadingState
OwnershipTransferCandidateRow <-> OwnershipTransferCandidateRow
PastReadReviewSheet <-> PastReadReviewSheet
SafetyReportSheet <-> SafetyReportSheet
ios-only: ClubAvatarSlot - TODO-REASON
ios-only: ClubBookPickerSheets - TODO-REASON
ios-only: ClubBookPickerToolbar - TODO-REASON
ios-only: ClubBookSheets - TODO-REASON
ios-only: ClubInvitationsAccessLost - TODO-REASON
ios-only: ClubInvitationsSheets - TODO-REASON
ios-only: ClubLeaveSheetModifier - TODO-REASON
ios-only: ClubManagementSheets - TODO-REASON
ios-only: ClubMark - TODO-REASON
ios-only: ClubMemberSheets - TODO-REASON
ios-only: ClubMembersSheets - TODO-REASON
ios-only: ClubPhotoPickerLabel - TODO-REASON
ios-only: ClubReactionsCard - TODO-REASON
ios-only: ClubSettingsSheets - TODO-REASON
ios-only: ClubSettingsToolbar - TODO-REASON
ios-only: ClubVaultConfirmations - TODO-REASON
ios-only: ClubVaultCoordinatorSheets - TODO-REASON
ios-only: ClubVaultEntrySheets - TODO-REASON
ios-only: ClubVaultNoteSheet - TODO-REASON
ios-only: ClubVaultPersonalSheets - TODO-REASON
ios-only: ClubVaultReview - TODO-REASON
ios-only: ClubVaultSafetyReportSheet - TODO-REASON
ios-only: ClubVaultSpread - TODO-REASON
ios-only: ClubVaultToolbar - TODO-REASON
android-only: CancelSheet - TODO-REASON
android-only: ClubConfirmationDialog - TODO-REASON
android-only: ClubDetailMissingState - TODO-REASON
android-only: ClubDetailSharedReadingSetup - TODO-REASON
android-only: ClubDialogAction - TODO-REASON
android-only: ClubMutationNotice - TODO-REASON
android-only: ClubRuleVisibility - TODO-REASON
android-only: ClubSheet - TODO-REASON
android-only: ClubSheetColumn - TODO-REASON
android-only: ClubVaultBookUnavailable - TODO-REASON
android-only: ClubsFloatingActions - TODO-REASON
android-only: EnterClubContent - TODO-REASON
android-only: NotesOnlyMark - TODO-REASON
android-only: OwnershipPolicyLine - TODO-REASON
android-only: OwnershipTransferLoadingState - TODO-REASON
android-only: RatingMark - TODO-REASON
```
