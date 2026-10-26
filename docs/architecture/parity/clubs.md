# iOS Clubs componentization

Scope: every `Club*.swift`, `CreateClubView.swift` and `ClubDetailView.swift` file at the root of `app-ios/Bookclub/` now lives under `app-ios/Bookclub/Features/Clubs/<Area>/`. No behavior, copy, layout, animation or accessibility change; no type renames. Shared Reading is documented in `shared-reading.md`; Vault and Contract were already split. Android counterpart: see the clubs Android doc.

## Layout

| Area | Screens / coordinators | Models | Components |
| --- | --- | --- | --- |
| `Overview/` | `ClubsView`, `EnterClubView`, `ClubDetailView` (state, init, computed) with state-holder extensions `+Observers`, `+Actions` | `ClubSnapshot`, `ClubSnapshotSupport`, `ClubRequests`, `ClubDetailProjection`, `ClubDetailSurfaceCapabilities`, `ClubLeaderboardProjection` | `ClubRow`, `ClubsLoadingState`, `ClubCreationLimitSheet`, `ClubBookLimitExplanation`, `ClubIdentityHeader`, `ClubMark`, `ClubStatsStrip`, `ClubCompetition`, `ClubCompetitionRow`, `ClubAvatarSlot`, `ClubReadingRow`, `ClubDetailLoadingState`, `ClubDetailEmptyRow`, `Components/`: `ClubDetailTopBar` (toolbar), `ClubDetailHeader` (+ `ClubLifecycleStatus` slot, `ClubReadOnlyNotice`, `ClubPastReadReviewBanner/Error`), `ClubDetailSection` (slot), `ClubMembersSection`, `ClubReadingsSection`, `ClubDetailFloatingActions`, `ClubDetailErrorState`, sheet modifiers `ClubBookSheets`, `ClubSharedReadingSheets`, `ClubMemberSheets`, `ClubManagementSheets`, `ClubLeaveSheetModifier`; `Models/ClubStatistics` |
| `Books/` | `ClubBooks`, `ClubBookPickerView` (state, init, state-holder extensions `+Search`, `+Add`) | `ClubBookState`, presentation types, `ClubBookSearchRequestGate`, error-message helpers | `ClubBookRow`, `ClubBookDeckCard`, `ClubBookDeckArtwork`, `ClubBookCollectionTabs`, `ClubBookCollectionDrawerContent`, `ClubBooksDrawer`, `ClubBookSignal`, `ClubBookSearchRow`, `ClubBookSearchLoading`, `ClubBookPickerSearchSection`, `ClubBookPickerToolbar`, `ClubBookPickerSheets` (+ `ClubBookPickerDetailDestination`), `PastReadReviewSheet`, `PastReadSetupSheet` |
| `Books/Management/` | `ClubBookManagementCoordinator` + `+Intents`, `+Execution`, `+Failures` | capability, state enums, `ClubService+BookManagement` | `ClubBookManagementSheet` |
| `Vault/` | `ClubVaultView` (state, init, derived props) with state-holder extensions `+Observers`, `+Shelf`, `+Library`, `+Loading` | `ClubVaultVerdicts`, `ClubVaultNoteContext`, `OpenedClubReview` | `Components/`: `ClubVaultBookHeader`, `ClubVaultReaderActions`, `ClubVaultAddToLibrary`, `ClubVaultLibraryRetry`, `ClubVaultManageMenu`, `ClubVaultToolbar`, `ClubVaultPersonalRating`, `ClubVaultVerdictSection`, `ClubVaultNotesSection` (+ `ClubVaultNotesHeader`, `ClubVaultEntryList`), `ClubVaultReactionsLink`, `ClubVaultLoadError`, `ClubEntriesSheet` (+ `ClubEntriesPager`), `ClubOpenedReviewSheet`, `ClubVaultSafetyReportSheet`; modifiers `ClubVaultPersonalSheets`, `ClubVaultEntrySheets`, `ClubVaultCoordinatorSheets`, `ClubVaultConfirmations`. Replaces `+Sections` and `+Entries`; same names as Android `ClubVault*` |
| `Members/` | `ClubMembersView` (state, init, refresh) | `ClubMemberChange` | `ClubMemberRow`, `ClubMemberActionsSheet`, `ClubMemberActionRow`, `ClubMemberConfirmSheet`, `BookclubMemberLoadingRows`, `ClubMembersList`, `ClubMembersSheets` |
| `Invitations/` | `ClubInvitationsView` (state, init, confirmation reconcile), `ClubInvitationsCoordinator` + `+Loading`, `+Revoke`, `InvitationIssueCoordinator` | `APIClubInvitation`, `ClubInvitationStatusPresentation`, `ClubInvitationsState`, `ClubInviteSharePayload` | `ClubInviteSheet`, `ClubInvitationRow`, `ClubInvitationRevokeSheet`, `ClubInvitationsLoadingState`, `ClubInvitationsList`, `ClubInvitationsEmptyState`, `ClubInvitationsAccessLost`, `ClubInvitationsSheets` |
| `Settings/` | `ClubSettingsView` (state, init, save/image actions) | none | `Components/`: `ClubSettingsNotices`, `ClubSettingsFields`, `ClubSettingsRulesSection`, `ClubSettingsInvitationsLink`, `ClubSettingsDeleteAction`, `ClubSettingsToolbar`, `ClubSettingsSheets`; `ClubRulesFields` and `ClubRulePicker` live in `Create/Components/` and are shared with Create; plus `ClubReadingSetupSheet`, `ClubDeleteSheet` |
| `Create/` | `CreateClubView` (state, save/image actions) | none | `ClubCreateHeader`, `ClubCreateFields`, `ClubCreateRulesSection`, `ClubRulesFields` + `ClubRulePicker` (shared with Settings), `ClubAvatarPicker`, `ClubDurationField`, `ClubPhotoPickerLabel`, `ClubRuleChoiceGrid`, `ClubRulesInfoSheet`, `ClubRulesInfoBlock` |
| `Lifecycle/` | `ClubLifecycleCoordinator` + `+Mutations`, `+Refresh`; `ClubDetailView+Lifecycle` (ownership/leave entry points) | `ClubLifecycleState`, `ClubCloseSheetPolicy` | `ClubCloseSheet` |
| `Lifecycle/Leave/` | `ClubLeaveCoordinator` + `+Actions`, `+Convergence` | `ClubLeaveState` | `ClubLeaveSheet` |
| `Lifecycle/OwnershipTransfer/` | `ClubOwnershipTransferView`, `ClubOwnershipTransferCoordinator` + `+Selection`, `+Commit`, `+Refresh` | candidate, resolver, state, failure | `OwnershipTransferCandidateRow`, `ClubOwnershipTransferConfirmationSheet` |
| `Lifecycle/Withdrawal/` | `ClubReadingWithdrawalCoordinator` + `+Actions`, `+Refresh` | `ClubReadingWithdrawalState` | `ClubReadingWithdrawalSheet` |

Shared-reading logic extracted from `ClubDetailView` lives in `Detail/ClubDetailView+SharedReadingLoading.swift` and `+SharedReadingActions.swift`.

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
ClubsView <-> ClubsView
EnterClubView <-> EnterClubScreen
ClubDetailView <-> ClubDetailScreen
ClubMembersView <-> ClubMembersScreen
ClubInvitationsView <-> ClubInvitationsScreen
ClubVaultView <-> ClubVaultScreen
CreateClubView <-> CreateClubScreen
ClubOwnershipTransferView <-> OwnershipTransferScreen
ClubSettingsView <-> ClubSettingsSheet
ClubBookPickerView <-> ClubBookPickerView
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
ClubAvatarPicker <-> ClubAvatarPicker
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
ClubVaultNotesHeader <-> ClubVaultNotesHeader
ClubVaultNotesSection <-> ClubVaultNotesSection
ClubVaultPersonalRating <-> ClubVaultPersonalRating
ClubVaultProgress <-> ClubVaultProgress
ClubVaultReactionsLink <-> ClubVaultReactionsLink
ClubVaultReaderActions <-> ClubVaultReaderActions
ClubVaultSpread <-> ClubVaultSpread
ClubVaultVerdict <-> ClubVaultVerdict
ClubVaultVerdictLoading <-> ClubVaultVerdictLoading
ClubVaultVerdictSection <-> ClubVaultVerdictSection
ClubsFloatingActions <-> ClubsFloatingActions
ClubsLoadingState <-> ClubsLoadingState
OwnershipTransferCandidateRow <-> OwnershipTransferCandidateRow
PastReadReviewSheet <-> PastReadReviewSheet
SafetyReportSheet <-> SafetyReportSheet
OwnershipPolicyLine <-> OwnershipPolicyLine
ios-only: ClubAvatarSlot - SwiftUI-only placeholder-or-photo slot; Compose renders the same state through the shared BookclubAvatar
ios-only: ClubBookPickerSheets - SwiftUI presenter modifier (.sheet/.confirmationDialog on the host view); Compose shows these through ProductSheet in sheets/ClubSheet, driven by AppState, so there is no host-view modifier to pair
ios-only: ClubBookPickerToolbar - SwiftUI ToolbarContent for the nav bar; Compose draws the cancel action with CancelSheet inside the sheet
ios-only: ClubBookSheets - SwiftUI presenter modifier (.sheet/.confirmationDialog on the host view); Compose shows these through ProductSheet in sheets/ClubSheet, driven by AppState, so there is no host-view modifier to pair
ios-only: ClubInvitationsAccessLost - iOS pops back through dismiss(); Compose renders the lost-access state inline in ClubInvitationsScreen and leaves through system back
ios-only: ClubInvitationsSheets - SwiftUI presenter modifier (.sheet/.confirmationDialog on the host view); Compose shows these through ProductSheet in sheets/ClubSheet, driven by AppState, so there is no host-view modifier to pair
ios-only: ClubLeaveSheetModifier - SwiftUI presenter modifier (.sheet/.confirmationDialog on the host view); Compose shows these through ProductSheet in sheets/ClubSheet, driven by AppState, so there is no host-view modifier to pair
ios-only: ClubManagementSheets - SwiftUI presenter modifier (.sheet/.confirmationDialog on the host view); Compose shows these through ProductSheet in sheets/ClubSheet, driven by AppState, so there is no host-view modifier to pair
ios-only: ClubMemberSheets - SwiftUI presenter modifier (.sheet/.confirmationDialog on the host view); Compose shows these through ProductSheet in sheets/ClubSheet, driven by AppState, so there is no host-view modifier to pair
ios-only: ClubMembersSheets - SwiftUI presenter modifier (.sheet/.confirmationDialog on the host view); Compose shows these through ProductSheet in sheets/ClubSheet, driven by AppState, so there is no host-view modifier to pair
ios-only: ClubReactionsCard - iOS label card inside a NavigationLink; Compose draws the row directly in ClubVaultReactionsLink
ios-only: ClubSettingsSheets - SwiftUI presenter modifier (.sheet/.confirmationDialog on the host view); Compose shows these through ProductSheet in sheets/ClubSheet, driven by AppState, so there is no host-view modifier to pair
ios-only: ClubSettingsToolbar - SwiftUI ToolbarContent for the nav bar; Compose draws the cancel action with CancelSheet inside the sheet
ios-only: ClubVaultConfirmations - SwiftUI presenter modifier (.sheet/.confirmationDialog on the host view); Compose shows these through ProductSheet in sheets/ClubSheet, driven by AppState, so there is no host-view modifier to pair
ios-only: ClubVaultCoordinatorSheets - SwiftUI presenter modifier (.sheet/.confirmationDialog on the host view); Compose shows these through ProductSheet in sheets/ClubSheet, driven by AppState, so there is no host-view modifier to pair
ios-only: ClubVaultEntrySheets - SwiftUI presenter modifier (.sheet/.confirmationDialog on the host view); Compose shows these through ProductSheet in sheets/ClubSheet, driven by AppState, so there is no host-view modifier to pair
ios-only: ClubVaultPersonalSheets - SwiftUI presenter modifier (.sheet/.confirmationDialog on the host view); Compose shows these through ProductSheet in sheets/ClubSheet, driven by AppState, so there is no host-view modifier to pair
ClubVaultReview <-> ClubVaultReview
ios-only: ClubVaultSafetyReportSheet - iOS sheet wrapper around the report form; Compose reports through the app-level SafetyReportHost
ios-only: ClubVaultToolbar - SwiftUI ToolbarContent for the nav bar; Compose draws the back header in the route page
android-only: CancelSheet - Compose bottom sheets have no nav bar, so the cancel button is a body component; iOS uses a toolbar item
android-only: ClubConfirmationDialog - Compose AlertDialog scaffold; iOS uses the native .confirmationDialog modifier
android-only: ClubDetailMissingState - Compose route can open with no cached snapshot and draws its own empty pane; iOS ClubDetailView maps the same case to its errorMessage
android-only: ClubDetailSharedReadingSetup - Compose holder for remembered setup state; iOS keeps this in @State on ClubDetailView
android-only: ClubDialogAction - Compose AlertDialog button slot; iOS uses native confirmationDialog buttons
android-only: ClubMutationNotice - Compose reads the club mutation error from BookclubUiState in one place; iOS views place BookclubNotice inline against their own coordinator error
android-only: ClubRuleVisibility - Compose AnimatedVisibility wrapper; SwiftUI animates with implicit transitions
android-only: ClubSheet - Compose ModalBottomSheet scaffold; iOS uses the native .sheet modifier
android-only: ClubSheetColumn - Compose sheet content column with the sheet padding; iOS sheet content is laid out by BookclubPage
android-only: ClubVaultBookUnavailable - Compose route page wrapper around ClubVaultLoadError with its own back header; iOS keeps the same state inside ClubVaultView
android-only: EnterClubContent - Compose shares the enter-club body between the route page and the ProductSheet host; iOS EnterClubView serves both presentations as one view
android-only: NotesOnlyMark - Compose has no star-slash icon, so the mark is drawn by hand; iOS uses SF Symbol star.slash
android-only: OwnershipTransferLoadingState - Compose draws a skeleton while transfer candidates load; iOS ClubOwnershipTransferView shows no candidate placeholder
```

Phase 2.12 removes `ClubFreePolicy` and its inferred create/join gates from iOS. The server
accepts/refuses admission. Entitlement account maximums appear only in a neutral refusal
sheet; roster/book policies remain authoritative for members/admins. No fixed 2/4 caps,
coming-soon tag, artwork or paid-tier promises remain. `ClubsFloatingActions` takes
`copy`, `dynamicTypeSize`, `onEnterClub`; `ClubCreationLimitSheet` takes optional `limits`;
`ClubBookLimitExplanation` takes optional `maxAvailableClubBooks` on both platforms. These
three leaves occupy `Features/Clubs/List/Components` and
`feature/clubs/list/components`; Android adapts dynamic type and native modifiers while retaining
the same component responsibility, defaults, public inputs and visible behavior.

CreateClubView also reads the optional effective account limits solely to explain an authoritative
USER_CLUB_LIMIT_REACHED refusal. Missing limits retain the neutral ordinary refusal copy; they
never block local entry or become guessed counts on either platform.
