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
| `Lifecycle/OwnershipTransfer/` | `ClubOwnershipTransferView`, `ClubOwnershipTransferCoordinator` + `+Selection`, `+Commit`, `+Refresh` | candidate, resolver, state, failure | `OwnershipTransferCandidateRow`, `ClubOwnershipTransferConfirmationView` |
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
BookclubMemberLoadingRows <-> BookclubMemberLoadingRows
ClubBookDeckArtwork <-> ClubBookDeckArtwork
ClubBookDeckCard <-> ClubBookDeckCard
ClubBookLimitExplanation <-> ClubBookLimitExplanation
ClubBookManagementSheet <-> ClubBookManagementSheet
ClubBookRow <-> ClubBookRow
ClubBooks <-> ClubBooks
ClubBooksDrawer <-> ClubBooksDrawer
ClubCompetition <-> ClubCompetition
ClubCreationLimitSheet <-> ClubCreationLimitSheet
ClubDetailEmptyRow <-> ClubDetailEmptyRow
ClubDetailFloatingActions <-> ClubDetailFloatingActions
ClubDetailLoadingState <-> ClubDetailLoadingState
ClubDetailSection <-> ClubDetailSection
ClubDetailTopBar <-> ClubDetailTopBar
ClubEntriesSheet <-> ClubEntriesSheet
ClubIdentityHeader <-> ClubIdentityHeader
ClubImagePicker <-> ClubImagePicker
ClubInvitationRow <-> ClubInvitationRow
ClubInvitationsLoadingState <-> ClubInvitationsLoadingState
ClubInviteSheet <-> ClubInviteSheet
ClubLifecycleStatus <-> ClubLifecycleStatus
ClubMemberActionsSheet <-> ClubMemberActionsSheet
ClubMembersSection <-> ClubMembersSection
ClubReadingSetupSheet <-> ClubReadingSetupSheet
ClubReadingsSection <-> ClubReadingsSection
ClubRow <-> ClubRow
ClubRuleChoiceGrid <-> ClubRuleChoiceGrid
ClubRulePicker <-> ClubRulePicker
ClubRulesInfoSheet <-> ClubRulesInfoSheet
ClubStatsStrip <-> ClubStatsStrip
ClubVaultBookHeader <-> ClubVaultBookHeader
ClubVaultLibraryRetry <-> ClubVaultLibraryRetry
ClubVaultManageMenu <-> ClubVaultManageMenu
ClubVaultNotesSection <-> ClubVaultNotesSection
ClubVaultPersonalRating <-> ClubVaultPersonalRating
ClubVaultReactionsLink <-> ClubVaultReactionsLink
ClubVaultReaderActions <-> ClubVaultReaderActions
ClubVaultVerdictSection <-> ClubVaultVerdictSection
ClubsLoadingState <-> ClubsLoadingState
OwnershipTransferCandidateRow <-> OwnershipTransferCandidateRow
PastReadReviewSheet <-> PastReadReviewSheet
SafetyReportSheet <-> SafetyReportSheet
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
ClubVaultLoadingViews <-> ClubVaultLoadingState
ios-only: ClubAvatarSlot - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubBookCollectionDrawerContent - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubBookCollectionTabs - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubBookPickerSearchSection - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubBookPickerSheets - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubBookPickerToolbar - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubBookSearchLoading - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubBookSearchRow - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubBookSheets - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubBookSignal - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubCloseSheet - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubCompetitionRow - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubCreateFields - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubCreateHeader - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubCreateRulesSection - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubDeleteSheet - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubDetailErrorState - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubDetailHeader - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubDurationField - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubEntriesPager - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubInvitationRevokeSheet - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubInvitationsAccessLost - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubInvitationsEmptyState - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubInvitationsList - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubInvitationsSheets - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubLeaveSheet - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubLeaveSheetModifier - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubManagementSheets - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubMark - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubMemberActionRow - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubMemberConfirmSheet - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubMemberRow - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubMemberSheets - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubMembersList - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubMembersSheets - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubOpenedReviewSheet - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubOwnershipTransferConfirmationView - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubPastReadReviewBanner - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubPastReadReviewError - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubPhotoPickerLabel - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubReactionsCard - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubReadOnlyNotice - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubReadingRow - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubReadingWithdrawalSheet - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubRulesFields - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubRulesInfoBlock - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubSettingsDeleteAction - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubSettingsFields - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubSettingsInvitationsLink - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubSettingsNotices - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubSettingsRulesSection - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubSettingsSheets - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubSettingsToolbar - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubSharedReadingSheets - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubVaultAddToLibrary - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubVaultConfirmations - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubVaultCoordinatorSheets - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubVaultEntryList - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubVaultEntrySheets - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubVaultLoadError - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubVaultNoteSheet - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubVaultNotesHeader - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubVaultPersonalSheets - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubVaultSafetyReportSheet - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
ios-only: ClubVaultToolbar - iOS keeps this as its own file (SwiftUI sheet modifier, sub-view or toolbar split); Android renders it inline inside its paired screen
android-only: ClubDetailBooksSection - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: ClubDetailMissingState - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: ClubDetailSharedReadingDialogs - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: ClubDetailSharedReadingSetup - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: ClubLifecycleSheets - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: ClubRuleChoice - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: ClubRuleVisibility - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: ClubSheet - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: ClubSheetComponents - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: ClubVaultBookUnavailable - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: ClubVaultLoadingRows - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: ClubVaultProgressCard - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: ClubVaultSharedEntries - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: ClubVaultVerdictLoading - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: ClubVerdict - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: ClubsFloatingActions - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: EnterClubContent - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: NotesOnlyMark - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: OwnershipPolicyLine - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: OwnershipTransferLoadingState - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: RatingMark - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: SharedVaultCard - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
android-only: VaultNote - Android keeps this inline or in a multi-composable file (Compose dialog/sheet scaffold or loading helper); iOS expresses it through the paired SwiftUI view
```
