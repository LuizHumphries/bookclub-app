# Clubs native parity

The current iOS `Features/Clubs` source is authoritative. Android now mirrors its nine direct hosts, feature models, typed services, coordinator concerns and component folder slots. `LibraryStore` owns personal books and Club summaries; `ClubService` owns detail snapshots, accepted mutation overlays/tombstones and request generations. Host-local state replaces the historical `BookclubUiState`/`BookclubActions` draft and presentation projection. The old `feature/clubs/state`, global Club sheet/router and ownership-placeholder trees are retired, rather than accepted as platform differences.

## Host boundaries

| Host | Public product inputs |
| --- | --- |
| `ClubsView` | `store`, `invitationCoordinator`, `onRequiresAuthentication`, `onEntered` |
| `CreateClubView` | `store`, optional `onCreated` |
| `EnterClubView` | `store`, `initialToken`, optional `expectedIntentID`, `invitationCoordinator`, `onCancelled`, `onRequiresAuthentication`, `onEntered` |
| `ClubDetailView` | `clubID`, `store`, `service`, `bookSearchService`, `onOpenClubBook`, `onOpenMembers`, `onDeparted` |
| `ClubVaultView` | `clubID`, `clubBookID`, `store`, `service`, `bookSearchService`, optional `initialSharedEntries` |
| `ClubMembersView` | `clubID`, `service`, `onDeparted`, `onMemberCountChanged` |
| `ClubSettingsView` | `club`, `service`, `onSaved`, `onInvitationsClubUpdated`, `onDeleted` |
| `ClubInvitationsView` | `clubID`, `service`, `onClubUpdated` |
| `ClubOwnershipTransferView` | `coordinator`, `copy` |

`Detail/ClubDetailView+{Actions,Observers,SharedReadingLoading,SharedReadingActions}` and `Vault/ClubVaultView+{Loading,Library,Shelf,Observers}` own their matching Swift concerns. Compose's internal ViewState classes store the Swift view's fields and expose the same methods to those concern extensions; they do not introduce a session or canonical Library owner. Book/member/management/leave sheets are host-local components with matching values and callbacks. No global `ProductSheet` exception remains for them.

`Books/Models/SharedReadingClubBooksPresentation` owns current-round/open-poll resolution on both platforms. The SharedReading route/model and its components are documented in [shared-reading.md](shared-reading.md). The source-owned `Vault/ClubReactionsCard` also supplies the personal-book reactions link, as it does in Swift; its artwork ratio/focal point are real inputs and the native resource ID maps Swift's asset name.

## Data and request contracts

The typed Club contract decodes with `Json(client.json) { explicitNulls = true }`, preserving required nullable keys under the app client's otherwise additive-response configuration. Missing `description`, `closedAt`, nested viewer `blockedAt`, and Safety receipt `closedAt` are malformed responses; explicit null remains supported. Genuine optional fields retain defaults. Canonical API models normalize restricted profiles/notes and forward-compatible raw actions without inventing capabilities. `ClubRequests` contains the actual create/update/book/invitation/command bodies consumed by production service methods. `NullableUpdate` represents Swift's double optional for settings omission versus explicit removal.

`ClubContractService+Invitations` owns leaderboard, report submission/receipt reads and invitation create/list/accept/revoke methods, matching the Swift concern. Invitation status presentation is a typed model used by the actual row. Its timestamp sorting/localized-date helpers remain attached to the invitation source concern. App-wide Intent handling stages a single `App/Links/AppLinkCoordinator` intent; the native adapter owns neither queued invitation tokens nor a second acceptance state.

Admission is authoritative on the server. Effective Entitlement account maximums only explain accepted server refusals; a client does not infer create/join capacity from list counts. Roster/book policies govern non-owner usage-sensitive surfaces. Missing maximums retain neutral copy, and there is no purchase/upsell surface or fixed 2/4 admission gate.

## Required native adapters

- Root-provided `LocalAppSettings`, `LocalAuthService`, `LocalNavigation`, `LocalDismiss`, `LocalBookclubToasts` and account-capacity values represent SwiftUI environments. AuthService remains the single account/session authority. Private asynchronous results are fenced by the captured account/generation and request owner before publication.
- `rememberBookclubRouteState` uses the native per-entry ViewModelStore to retain Detail/Vault/List state through a child push and configuration recreation. Root prunes entries on pop/tab/auth changes. This maps NavigationStack view-state retention; plain composition-local remember would lose drafts on child navigation.
- `MutableState` represents Swift bindings, and composable content slots represent ViewModifier content. ModalBottomSheet/AlertDialog and a per-presentation dismissal preference map `.sheet`, `.confirmationDialog` and `.interactiveDismissDisabled`. The shared task scope preserves accepted command follow-up after sheet disposal; it does not own tokens or feature data.
- Android dates, SAF/photo pickers, share intents, Uri/resource IDs and Material icons adapt Foundation/UIKit/SF Symbols. Native navigation chrome preserves the inline title/back slot and the same action order. Android's accessibility target remains at least48dp while the visible source control geometry stays matched.
- `ClubRuleVisibility` maps Swift implicit show/hide transitions with system animator settings. `NotesOnlyMark` draws the unavailable SF `star.slash` glyph. The two small native presentation files contain the system-motion and number/color-formatting adapters; no legacy Core Club projection remains in those helpers.

Club creation and past-read decisions outlive navigation or sheet dismissal on both platforms.
Android uses the session host task scope for these writes.

## Restricted display identity

Restricted Club avatars on Home and detail use the localized placeholder instead of a Club ID as their color seed. Restricted member avatars use the shared placeholder identity instead of a user ID as their color seed in rosters, leaderboards, Vault, ownership transfer, and Reactions on both platforms. The original IDs remain available for membership operations.

Paired `APIClub.visibleName(restrictedFallback:)` and `ClubSummary.visibleName(restrictedFallback:)` project a localized, read-only identity without changing the raw transport name. Club rows/headers, connected-Club labels on personal books, Home cards/reopen confirmation, joined toasts, management/leave/delete/ownership and Vault confirmation labels all use that projection. Invitation sharing receives the projected name before constructing either native share payload. Settings continue to keep their existing empty restricted-field drafts and explicit-edit semantics; a neutral display value is never written back as a Club name.

The audience-option store checks the fetched snapshot's restriction as well as the cached summary's restriction, so a newer restricted detail cannot expose a previously cached name through a reaction picker. This is a privacy rule on both source platforms, not a native adapter. The new real HTTP LibraryStore, rendered-root Reactions and native share-Intent regressions are authored; execution and controlled pre-fix failures must be recorded separately before claiming runtime proof.

## Verification scope

At the integration checkpoint, selected actual production sources passed10/10 owner tests (six real ApiClient HTTP tests and four management-coordinator tests), as recorded in the saved owner-tests.log. A real-source mutation changing strict `explicitNulls` to false compiled and failed exactly the missing-description assertion. That checkpoint includes the Safety receipt transport case. The later Long-page HTTP case and final typed component/runtime deltas still require the integrated gate; their result is not inferred from the earlier ten tests. Full app compile/lint/native regressions and cross-platform affected Maestro flows remain integration gates. Evidence is outside the repository under `_phase2-evidence/legacy-host-migration-2026-10-26/clubs/`.

The pairing checker validates inventory: file presence, unique stems and declared pairs/exceptions. It does not inspect public inputs, state ownership, order/layout, semantics, text, serialization or runtime behavior. The rows below include service/model concerns to make their source slots reviewable; they are not a claim that all app features are globally identical.

## Source pairing

```parity
ios: Features/Clubs
android: feature/clubs
APIClub <-> APIClub
APIClubBook <-> APIClubBook
APIClubBookAnnotation <-> APIClubBookAnnotation
APIClubBookShared <-> APIClubBookShared
APIClubInvitation <-> APIClubInvitation
APIClubListResponses <-> APIClubListResponses
APIClubMembership <-> APIClubMembership
APIClubReading <-> APIClubReading
APIClubSuccessResponse <-> APIClubSuccessResponse
APIClubViewerMembershipResponse <-> APIClubViewerMembershipResponse
APICreateClubResponse <-> APICreateClubResponse
BookclubMemberLoadingRows <-> BookclubMemberLoadingRows
ClubAccess <-> ClubAccess
ClubAvatarPicker <-> ClubAvatarPicker
ClubAvatarSlot <-> ClubAvatarSlot
ClubBookCollectionDrawerContent <-> ClubBookCollectionDrawerContent
ClubBookCollectionPresentation <-> ClubBookCollectionPresentation
ClubBookCollectionTabs <-> ClubBookCollectionTabs
ClubBookDeckArtwork <-> ClubBookDeckArtwork
ClubBookDeckCard <-> ClubBookDeckCard
ClubBookErrorMessages <-> ClubBookErrorMessages
ClubBookLimitExplanation <-> ClubBookLimitExplanation
ClubBookManagementCapability <-> ClubBookManagementCapability
ClubBookManagementCoordinator <-> ClubBookManagementCoordinator
ClubBookManagementCoordinator+Execution <-> ClubBookManagementCoordinator+Execution
ClubBookManagementCoordinator+Failures <-> ClubBookManagementCoordinator+Failures
ClubBookManagementCoordinator+Intents <-> ClubBookManagementCoordinator+Intents
ClubBookManagementSheet <-> ClubBookManagementSheet
ClubBookManagementState <-> ClubBookManagementState
ClubBookParticipationPresentation <-> ClubBookParticipationPresentation
ClubBookPickerSearchSection <-> ClubBookPickerSearchSection
ClubBookPickerSheets <-> ClubBookPickerSheets
ClubBookPickerToolbar <-> ClubBookPickerToolbar
ClubBookPickerView <-> ClubBookPickerView
ClubBookPickerView+Add <-> ClubBookPickerView+Add
ClubBookPickerView+Search <-> ClubBookPickerView+Search
ClubBookRow <-> ClubBookRow
ClubBookSearchLoading <-> ClubBookSearchLoading
ClubBookSearchRequestGate <-> ClubBookSearchRequestGate
ClubBookSearchRow <-> ClubBookSearchRow
ClubBookSheets <-> ClubBookSheets
ClubBookSignal <-> ClubBookSignal
ClubBookState <-> ClubBookState
ClubBooks <-> ClubBooks
ClubBooksDrawer <-> ClubBooksDrawer
ClubBooksResult <-> ClubBooksResult
ClubCloseSheet <-> ClubCloseSheet
ClubCloseSheetPolicy <-> ClubCloseSheetPolicy
ClubCompetition <-> ClubCompetition
ClubCompetitionRow <-> ClubCompetitionRow
ClubContractExtensions <-> ClubContractExtensions
ClubContractRequests <-> ClubContractRequests
ClubContractService <-> ClubContractService
ClubContractService+Invitations <-> ClubContractService+Invitations
ClubContractService+Lifecycle <-> ClubContractService+Lifecycle
ClubContractService+PastReads <-> ClubContractService+PastReads
ClubContractService+ReadingSelection <-> ClubContractService+ReadingSelection
ClubContractService+SharedReadingPolls <-> ClubContractService+SharedReadingPolls
ClubContractService+SharedReadingRounds <-> ClubContractService+SharedReadingRounds
ClubContractValues <-> ClubContractValues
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
ClubDetailProjection <-> ClubDetailProjection
ClubDetailSection <-> ClubDetailSection
ClubDetailSurfaceCapabilities <-> ClubDetailSurfaceCapabilities
ClubDetailTopBar <-> ClubDetailTopBar
ClubDetailView <-> ClubDetailView
ClubDetailView+Actions <-> ClubDetailView+Actions
ClubDetailView+Lifecycle <-> ClubDetailView+Lifecycle
ClubDetailView+Observers <-> ClubDetailView+Observers
ClubDetailView+SharedReadingActions <-> ClubDetailView+SharedReadingActions
ClubDetailView+SharedReadingLoading <-> ClubDetailView+SharedReadingLoading
ClubDurationField <-> ClubDurationField
ClubEntriesPager <-> ClubEntriesPager
ClubEntriesSheet <-> ClubEntriesSheet
ClubIdentityHeader <-> ClubIdentityHeader
ClubInvitationRevokeSheet <-> ClubInvitationRevokeSheet
ClubInvitationRow <-> ClubInvitationRow
ClubInvitationStatusPresentation <-> ClubInvitationStatusPresentation
ClubInvitationsAccessLost <-> ClubInvitationsAccessLost
ClubInvitationsCoordinator <-> ClubInvitationsCoordinator
ClubInvitationsCoordinator+Loading <-> ClubInvitationsCoordinator+Loading
ClubInvitationsCoordinator+Revoke <-> ClubInvitationsCoordinator+Revoke
ClubInvitationsEmptyState <-> ClubInvitationsEmptyState
ClubInvitationsList <-> ClubInvitationsList
ClubInvitationsLoadingState <-> ClubInvitationsLoadingState
ClubInvitationsSheets <-> ClubInvitationsSheets
ClubInvitationsState <-> ClubInvitationsState
ClubInvitationsView <-> ClubInvitationsView
ClubInviteSharePayload <-> ClubInviteSharePayload
ClubInviteSheet <-> ClubInviteSheet
ClubJoinFeedback <-> ClubJoinFeedback
ClubLeaderboard <-> ClubLeaderboard
ClubLeaderboardProjection <-> ClubLeaderboardProjection
ClubLeaveCoordinator <-> ClubLeaveCoordinator
ClubLeaveCoordinator+Actions <-> ClubLeaveCoordinator+Actions
ClubLeaveCoordinator+Convergence <-> ClubLeaveCoordinator+Convergence
ClubLeaveSheet <-> ClubLeaveSheet
ClubLeaveSheetModifier <-> ClubLeaveSheetModifier
ClubLeaveState <-> ClubLeaveState
ClubLifecycleCoordinator <-> ClubLifecycleCoordinator
ClubLifecycleCoordinator+Mutations <-> ClubLifecycleCoordinator+Mutations
ClubLifecycleCoordinator+Refresh <-> ClubLifecycleCoordinator+Refresh
ClubLifecycleState <-> ClubLifecycleState
ClubLifecycleStatus <-> ClubLifecycleStatus
ClubManagementSheets <-> ClubManagementSheets
ClubMemberActionRow <-> ClubMemberActionRow
ClubMemberActionsSheet <-> ClubMemberActionsSheet
ClubMemberChange <-> ClubMemberChange
ClubMemberConfirmSheet <-> ClubMemberConfirmSheet
ClubMemberRow <-> ClubMemberRow
ClubMemberSheets <-> ClubMemberSheets
ClubMembersList <-> ClubMembersList
ClubMembersSection <-> ClubMembersSection
ClubMembersSheets <-> ClubMembersSheets
ClubMembersView <-> ClubMembersView
ClubMembershipsResult <-> ClubMembershipsResult
ClubOpenedReviewSheet <-> ClubOpenedReviewSheet
ClubOwnershipTransferConfirmationSheet <-> ClubOwnershipTransferConfirmationSheet
ClubOwnershipTransferCoordinator <-> ClubOwnershipTransferCoordinator
ClubOwnershipTransferCoordinator+Commit <-> ClubOwnershipTransferCoordinator+Commit
ClubOwnershipTransferCoordinator+Refresh <-> ClubOwnershipTransferCoordinator+Refresh
ClubOwnershipTransferCoordinator+Selection <-> ClubOwnershipTransferCoordinator+Selection
ClubOwnershipTransferView <-> ClubOwnershipTransferView
ClubPastReadReviewBanner <-> ClubPastReadReviewBanner
ClubPastReadReviewError <-> ClubPastReadReviewError
ClubReactionsCard <-> ClubReactionsCard
ClubReadOnlyNotice <-> ClubReadOnlyNotice
ClubReading <-> ClubReading
ClubReadingRequests <-> ClubReadingRequests
ClubReadingRow <-> ClubReadingRow
ClubReadingSetupSheet <-> ClubReadingSetupSheet
ClubReadingWithdrawalCoordinator <-> ClubReadingWithdrawalCoordinator
ClubReadingWithdrawalCoordinator+Actions <-> ClubReadingWithdrawalCoordinator+Actions
ClubReadingWithdrawalCoordinator+Refresh <-> ClubReadingWithdrawalCoordinator+Refresh
ClubReadingWithdrawalSheet <-> ClubReadingWithdrawalSheet
ClubReadingWithdrawalState <-> ClubReadingWithdrawalState
ClubReadingsSection <-> ClubReadingsSection
ClubRequests <-> ClubRequests
ClubReviewDisplay <-> ClubReviewDisplay
ClubRow <-> ClubRow
ClubRuleChoice <-> ClubRuleChoice
ClubRuleChoiceGrid <-> ClubRuleChoiceGrid
ClubRulePicker <-> ClubRulePicker
ClubRulesFields <-> ClubRulesFields
ClubRulesInfoBlock <-> ClubRulesInfoBlock
ClubRulesInfoSheet <-> ClubRulesInfoSheet
ClubService <-> ClubService
ClubService+BookManagement <-> ClubService+BookManagement
ClubService+Books <-> ClubService+Books
ClubService+Commands <-> ClubService+Commands
ClubService+Invitations <-> ClubService+Invitations
ClubService+Lifecycle <-> ClubService+Lifecycle
ClubService+Members <-> ClubService+Members
ClubService+Overlays <-> ClubService+Overlays
ClubService+Reactions <-> ClubService+Reactions
ClubService+Snapshots <-> ClubService+Snapshots
ClubServiceError <-> ClubServiceError
ClubSettingsDeleteAction <-> ClubSettingsDeleteAction
ClubSettingsFields <-> ClubSettingsFields
ClubSettingsInvitationsLink <-> ClubSettingsInvitationsLink
ClubSettingsNotices <-> ClubSettingsNotices
ClubSettingsRulesSection <-> ClubSettingsRulesSection
ClubSettingsSheets <-> ClubSettingsSheets
ClubSettingsToolbar <-> ClubSettingsToolbar
ClubSettingsView <-> ClubSettingsView
ClubSharedReadingSheets <-> ClubSharedReadingSheets
ClubSnapshot <-> ClubSnapshot
ClubSnapshotSupport <-> ClubSnapshotSupport
ClubState <-> ClubState
ClubStatistics <-> ClubStatistics
ClubStatsStrip <-> ClubStatsStrip
ClubSummary <-> ClubSummary
ClubVaultAccessibilityFocus <-> ClubVaultAccessibilityFocus
ClubVaultAddToLibrary <-> ClubVaultAddToLibrary
ClubVaultBookHeader <-> ClubVaultBookHeader
ClubVaultConfirmations <-> ClubVaultConfirmations
ClubVaultCoordinatorSheets <-> ClubVaultCoordinatorSheets
ClubVaultEntry <-> ClubVaultEntry
ClubVaultEntryList <-> ClubVaultEntryList
ClubVaultEntrySheets <-> ClubVaultEntrySheets
ClubVaultErrorMessages <-> ClubVaultErrorMessages
ClubVaultLibraryRetry <-> ClubVaultLibraryRetry
ClubVaultLoadError <-> ClubVaultLoadError
ClubVaultLoadingRows <-> ClubVaultLoadingRows
ClubVaultLoadingState <-> ClubVaultLoadingState
ClubVaultManageMenu <-> ClubVaultManageMenu
ClubVaultNotesHeader <-> ClubVaultNotesHeader
ClubVaultNotesSection <-> ClubVaultNotesSection
ClubVaultPersonalRating <-> ClubVaultPersonalRating
ClubVaultPersonalSheets <-> ClubVaultPersonalSheets
ClubVaultProgress <-> ClubVaultProgress
ClubVaultReactionsLink <-> ClubVaultReactionsLink
ClubVaultReaderActions <-> ClubVaultReaderActions
ClubVaultReview <-> ClubVaultReview
ClubVaultSafetyReportSheet <-> ClubVaultSafetyReportSheet
ClubVaultSpread <-> ClubVaultSpread
ClubVaultToolbar <-> ClubVaultToolbar
ClubVaultVerdict <-> ClubVaultVerdict
ClubVaultVerdictLoading <-> ClubVaultVerdictLoading
ClubVaultVerdictSection <-> ClubVaultVerdictSection
ClubVaultVerdicts <-> ClubVaultVerdicts
ClubVaultView <-> ClubVaultView
ClubVaultView+Library <-> ClubVaultView+Library
ClubVaultView+Loading <-> ClubVaultView+Loading
ClubVaultView+Observers <-> ClubVaultView+Observers
ClubVaultView+Shelf <-> ClubVaultView+Shelf
ClubsFloatingActions <-> ClubsFloatingActions
ClubsLoadingState <-> ClubsLoadingState
ClubsView <-> ClubsView
CreateClubView <-> CreateClubView
EnterClubView <-> EnterClubView
InvitationIssueCoordinator <-> InvitationIssueCoordinator
OwnershipPolicyLine <-> OwnershipPolicyLine
OwnershipTransfer <-> OwnershipTransfer
OwnershipTransferCandidate <-> OwnershipTransferCandidate
OwnershipTransferCandidateResolver <-> OwnershipTransferCandidateResolver
OwnershipTransferCandidateRow <-> OwnershipTransferCandidateRow
OwnershipTransferFailure <-> OwnershipTransferFailure
OwnershipTransferState <-> OwnershipTransferState
PastReadModels <-> PastReadModels
PastReadReviewSheet <-> PastReadReviewSheet
PastReadSetupSheet <-> PastReadSetupSheet
SafetyReport <-> SafetyReport
SafetyReportSheet <-> SafetyReportSheet
SharedReadingClubBooksPresentation <-> SharedReadingClubBooksPresentation
SharedReadingModels <-> SharedReadingModels
SharedReadingRequests <-> SharedReadingRequests
android-only: ClubPresentation - native system animator/accessibility reads for the Swift reduce-motion environment
android-only: ClubRuleVisibility - Compose AnimatedVisibility adapts Swift implicit conditional transitions and animator settings
android-only: ClubVaultPresentation - native number formatting and grade-color lookup used by the corresponding Vault components
android-only: NotesOnlyMark - native drawing adapter for the unavailable SF star.slash glyph
```

## Typed lifecycle owners (source inventory)

The reversible lifecycle, departure and ClubReading-withdrawal owners mirror the Swift files. Their Android primary files hold state/constructor inputs; Kotlin concern extensions carry the matching methods. `ClubDetailView+Lifecycle` wires ownership/departure; `detail/ClubDetailView+Observers` owns lifecycle/leave presentation observers.

| Swift / Kotlin owner | Matching files and responsibility |
| --- | --- |
| `Lifecycle/State/ClubLifecycleCoordinator` / `lifecycle/state/ClubLifecycleCoordinator` | Club state, operation, phase, failure, pending/last mutation IDs, retry target, generation and publication callbacks |
| `ClubLifecycleCoordinator+Mutations`, `+Refresh` | Confirmation, close/reopen, semantic authoritative-GET recovery, refresh staging, cancellation and adoption |
| `Lifecycle/Models/ClubLifecycleState`, `ClubCloseSheetPolicy` / `lifecycle/models/...` | Operations, phases, failures, retry targets, events; accepted-close dismissal marker |
| `Lifecycle/Leave/State/ClubLeaveCoordinator` / `lifecycle/leave/state/...` | One departure intent and its convergence state |
| `ClubLeaveCoordinator+Actions`, `+Convergence` | Leave command, stable-ID explicit transport retry, GET-only semantic recovery and ordered route/cache removal |
| `Lifecycle/Leave/Models/ClubLeaveState` / `lifecycle/leave/models/...` | Leave phase/failure/retry/event types |
| `Lifecycle/Withdrawal/State/ClubReadingWithdrawalCoordinator` / `lifecycle/withdrawal/state/...` | Matching ClubReading target, returned terminal reading, IDs and refresh state |
| `ClubReadingWithdrawalCoordinator+Actions`, `+Refresh` | Returned-identity validation, accepted installation, stale/omitted response merge and refresh-only recovery |
| `Lifecycle/Withdrawal/Models/ClubReadingWithdrawalState` / `lifecycle/withdrawal/models/...` | Withdrawal phase/failure/retry/event types and stateless `ClubReadingWithdrawalAction` |

### Product constructor and sheet inputs

| Type | Inputs, in primary source order |
| --- | --- |
| `ClubLifecycleCoordinator` | `club`, `close`, `reopen`, `fetch`, `refresh`, optional `refreshProjection`, `reloadLibrary`, `installReturnedClub`, `installRefreshedSnapshot`, `forgetAndDismiss`, `announce`, `returnedClubInstalled`, `idProvider` |
| `ClubLeaveCoordinator` | `club`, `memberships`, `leave`, `clubList`, `fullRefresh`, `installSnapshot`, `forgetSnapshot`, `removeClub`, `clearClubPresentation`, `dismissDetail`, `reloadClubs`, `routeOwnershipTransfer`, `announce`, `idProvider`; Android additionally receives the native task `scope` described below |
| `ClubReadingWithdrawalCoordinator` | `snapshot`, `clubBookID`, `withdraw`, `refresh`, `installSnapshot`, `reloadLibrary`, `refreshShared`, `announce`, `idProvider` |
| `ClubCloseSheet` | `clubName`, `copy`, `phase`, `failure`, async `onConfirm`, async `onRetry`, `onCancel` |
| `ClubLeaveSheet` | `clubName`, `copy`, `phase`, `failure`, `requiresExplicitResolution`, async `onConfirm`, async `onRetry`, `onCancel` |
| `ClubReadingWithdrawalSheet` | `bookTitle`, `clubName`, `copy`, `phase`, `failure`, `retryTarget`, `requiresExplicitResolution`, async `onConfirm`, async `onRetry`, `onCancel` |
| `ClubReadingWithdrawalAction` | `bookTitle`, `copy`, `action` |

`ClubLifecycleCoordinator` exposes `requestCloseConfirmation`, `beginCloseConfirmation`, `cancelCloseConfirmation`, `confirmClose`, `close`, `reopen`, `performReopen`, `retry`, `retryMutation`, `retryAuthoritativeFetch`, `retryRefresh`, `refresh`, `adopt`, `cancel` and the same derived state names. `ClubLeaveCoordinator` exposes `requestConfirmation`, `beginConfirmation`, `cancelConfirmation`, `cancel`, `confirm`, `confirmLeave`, `retry`, `retryMutation`, `retryClubListConvergence`, `retryFullRefresh`, `adopt`. `ClubReadingWithdrawalCoordinator` exposes `requestConfirmation`, `beginConfirmation`, `cancelConfirmation`, `cancel`, `confirm`, `withdraw`, `retry`, `retryMutation`, `retryRefresh`.

`ClubDetailProjection` records `lastLifecycleEvent` and increments `lifecycleEventRevision`; Detail observes that event and phase in the matching observer concern. An accepted close marks its sheet dismissal so disposal does not cancel accepted refresh work. The leave coordinator removes the Club cache/summary and queued presentation before dismissing detail, then launches Club-list convergence. Withdrawal keeps an accepted terminal reading through stale/omitted refresh rows and validates all three returned reading identity fields before installation.

### Native lifetime and language adapters

- `ui.LocalBookclubTaskScope`, supplied by the single session ViewModel, preserves Swift unstructured Task lifetime through accepted-close/leave sheet disposal. The leave owner receives that scope for its post-dismissal list refresh. A sheet's composition-local coroutine scope would cancel this accepted follow-up.
- Detail's callbacks compare the original presentation's authoritative AuthService account ID and generation before/after awaits and before cache, navigation and toast publication. Coordinator generations reject superseded intent responses. The shell owns session/token invalidation and clears service caches.
- Compose observable state/StateFlow are native observation adapters. `MutableState` binding/content arguments represent Swift bindings/modifier content; ModalBottomSheet dismissal guards represent `interactiveDismissDisabled`.
- Swift's second label-compatible lifecycle initializer has the same parameter types as its primary initializer. Kotlin cannot overload solely by argument labels; Android retains the primary `close/reopen/fetch/refresh` constructor rather than adding a forwarding alias.
- Swift enum cases use native upper-camel Kotlin cases. `ClubDepartureCoordinator` is the same typealias present in the Swift authority.

### Verification at migration checkpoint

The bounded actual-source lifecycle owner compile/JUnit run passed12/12 tests. The real-source negative control changed only pending leave-ID reuse; it compiled and failed exactly the stable-ID assertion (`one-id-1` versus `one-id-2`). Tests use real public closure inputs of the coordinators. They cover accepted-before-refresh ordering, stale/failed refreshes, same-ID retry, cancellation of superseded results, authoritative404 proof, deterministic no-POST retries, departure ordering/lifetime and wrong returned-reading rejection. Evidence: `_phase2-evidence/legacy-host-migration-2026-10-26/clubs-lifecycle/` (outside the app repository). Whole-app integration/native verification remains root's gate; these source pair rows are inventory assertions.

### Exact source rows to include once in the Clubs parity block

```text
ClubLifecycleCoordinator <-> ClubLifecycleCoordinator
ClubLifecycleCoordinator+Mutations <-> ClubLifecycleCoordinator+Mutations
ClubLifecycleCoordinator+Refresh <-> ClubLifecycleCoordinator+Refresh
ClubLifecycleState <-> ClubLifecycleState
ClubCloseSheetPolicy <-> ClubCloseSheetPolicy
ClubDetailView+Lifecycle <-> ClubDetailView+Lifecycle
ClubCloseSheet <-> ClubCloseSheet
ClubLeaveCoordinator <-> ClubLeaveCoordinator
ClubLeaveCoordinator+Actions <-> ClubLeaveCoordinator+Actions
ClubLeaveCoordinator+Convergence <-> ClubLeaveCoordinator+Convergence
ClubLeaveState <-> ClubLeaveState
ClubLeaveSheet <-> ClubLeaveSheet
ClubReadingWithdrawalCoordinator <-> ClubReadingWithdrawalCoordinator
ClubReadingWithdrawalCoordinator+Actions <-> ClubReadingWithdrawalCoordinator+Actions
ClubReadingWithdrawalCoordinator+Refresh <-> ClubReadingWithdrawalCoordinator+Refresh
ClubReadingWithdrawalState <-> ClubReadingWithdrawalState
ClubReadingWithdrawalSheet <-> ClubReadingWithdrawalSheet
```

The canonical `Books/Models/SharedReadingClubBooksPresentation` / `books/models/SharedReadingClubBooksPresentation` row also belongs to the Clubs source owner, with the same `currentRound`, `openPoll`, `resolve` methods and `roundID`, `clubBookID`, `pollID` case fields. It has no remaining definition under the Shared Reading subtree.


Canonical tracked-page response paths (`APIClubListSummaryResponse.ViewerReading`, `APIClubReading`, `APIClubBookShared`, `APIClubLeaderboardEntry`) and ClubReading target/reader pages use KotlinLong for Swift64-bitInt. Review page/total-page metadata, leaderboard sums and Vault viewer-page inputs preserve that same width; pagination/capacity/count fields retain their separate boundedInt contracts. Actual ApiClient HTTP coverage exercises3,000,000,000 through summary→product, readings, merged shared Review and leaderboard responses; execution belongs to the final integrated gate. The retired Core Streak transport types/methods have no remaining production or test callers.

The remaining source44 slots in Invitations loading, Member action icon, Settings Invitations link, book search status/action, book collection tabs and Rules info icon now use `tapTarget` rather than the former48 layout reservation. Clickable controls retain Compose's48dp expanded hit bounds; noninteractive skeleton/icon geometry has no touch-target reason to diverge.


## Root invitation acceptance feedback

The authenticated root invitation-sheet callback emits the same clubJoinedToast as the source before allowing the accepted Club route and navigating. The existing account/session and invitation-identity fences remain authoritative. The manual Clubs-sheet callback continues to own its own toast, avoiding a duplicate for that path. A full rendered-root regression stages an actual native invitation Intent, accepts through the real coordinator/service/HTTP path and checks the toast and resulting Club destination; final artifact execution remains pending.
