# iOS-derived screen and state matrix

Reviewed against the SwiftUI sources on 2026-09-03. The iOS type named in each row is the
authoritative implementation. Android parity is accepted when the same observable state and
decision are reachable with a native Compose/Material presentation.

## Route topology

```text
launch/session restore
├── signed out
│   ├── account landing
│   │   ├── sign in ── password-reset request
│   │   └── create account ── email-verification instructions
│   └── inbound auth link ── verify-email or choose-new-password
└── signed in shell
    ├── Home
    ├── Library
    ├── Clubs ── create club / club detail ── Shared Reading / vault / invitations
    ├── Search
    └── Account
         └── shared personal-book destination can be pushed over any originating tab

inbound invite ── queued until signed in ── Enter Club sheet ── Clubs / club detail
```

The signed-in shell owns one path and a persistent five-item tab bar. Club routes select the Clubs
tab first. Personal-book routes preserve the originating tab. Leaving/removal tombstones that
Club's pending routes until an authoritative rejoin or a newly accepted invite.

## Shared state vocabulary

Every data-backed surface distinguishes these states when its iOS view does:

| State | Required result |
| --- | --- |
| Initial | Skeleton shaped like the eventual content; never an empty-state flash. |
| Loading mutation | Keep the current projection visible, disable only conflicting actions, preserve control geometry. |
| Populated | Render server projection plus the explicit local derivations named below. |
| Empty | Use the exact `BookclubCopy` empty title/body and only actions the current user can take. |
| Refreshing | Keep valid content visible; do not return to the initial skeleton after a successful load. |
| Recoverable failure | Name the next move and expose the same retry target. Preserve valid rows. |
| Access/session loss | End private presentation or hand off to authentication exactly as iOS does. |
| Unknown enum/action | Preserve the raw value in transport, fail closed for mutations, keep readable content. |

## Signed-out and authentication screens

| ID | iOS source and entry | Observable states and content | Actions / transport | Exit and Android requirement |
| --- | --- | --- | --- | --- |
| `auth.launch` | `BookclubLaunchView`, app launch while session restoration is unresolved | Reading-room hero artwork, launch title/subtitle, and progress; no false landing flash | `getSession` when a token exists | Success enters shell; absent/expired token shows landing. Android splash/session gate must make the same decision before rendering auth content. |
| `auth.landing` | `AccountLandingView`, signed out with no auth link | Reading-room artwork, title, subtitle, Create account and Log in | Local navigation only | Push create or sign-in. English/Portuguese comes from resolved app language; no pre-auth language control. |
| `auth.sign-in` | `SignInView` | Empty, editing, field validation, submitting, known auth error, transport error | `signIn`; Forgot password; Create account; Back | Captures `Set-Auth-Token`, loads user, then shell. Each edited field clears only its own error. |
| `auth.create-account` | `CreateAccountView` | Name/email/password/confirmation; mismatch and API errors; submitting | `signUp` with name/email/password | Success stores session and shows verification instructions. Terms sentence is visible; password visibility is independently accessible. |
| `auth.reset-request` | `PasswordResetView` from sign in | Email validation, submitting, non-enumerating success, recoverable failure | `requestPasswordReset` | Success never reveals whether an account exists. Back returns to sign in. |
| `auth.email-instructions` | `EmailVerificationView` after sign-up | Destination email, instructions, resend/result state where invoked | `requestEmailVerification`; return to sign in | The address is information, not an editable field. |
| `auth.verify-link` | `AuthLinkView`, verify-email deep link | Confirming, confirmed, expired/invalid, connectivity failure | `confirmEmailVerification` with token only | Success refreshes authenticated user when a session exists; otherwise offers return to app/login. Replacement link owns a fresh lifetime and stale callbacks are ignored. |
| `auth.reset-link` | `AuthLinkView`, password-reset deep link | New password/confirmation, validation, submitting, success, invalid/expired, connectivity failure | `resetPassword` | Successful reset offers login with the new password. A replacement token invalidates the previous screen task/result. |

## Signed-in root and pushed screens

| ID | iOS source and entry | Observable states and content | Actions / transport | Exit and Android requirement |
| --- | --- | --- | --- | --- |
| `tab.home` | `HomeView`, Home tab | Initial skeleton matching the four stat cells, large section headings, reading cover/title/progress dial, and Club card; greeting; four local stats; active-reading card or empty prompt; current Club card. Stat values and labels are centered in their equal-width cells. An open Club with no current book is text-only. A closed Club replaces every book/empty presentation with a lock and closed message. | `listUserBooks`, `listReadingRecords`, `listClubs`; edit page; open book; open search/library/club/create Club; active owner with exact `reopen_club` opens reopen confirmation | Stats are one local pass: reading, want-to-read, completed, pages. A Club card routes through the Clubs tab. Closed non-owners have no lifecycle CTA. Root partial-domain failures do not add banners that iOS does not render. |
| `tab.library` | `LibraryView`, Library tab or Home shortcut | Initial skeleton matching the selected grid/list mode, filter row, cover insets, title/author, and status slots; grid/list toggle; populated; whole-library empty; filter-empty; recoverable load failure. Grid covers and their skeletons have 12pt horizontal insets within each tile, about 15% smaller at standard width; list covers retain their size. | Same library loads; select All/Reading/Paused/Want to read/Finished; switch grid/list; open book; search shortcut | Reading contains status `reading` plus unknown-live fallback so a future server state does not disappear from every focused filter. Preferred filter follows live-state priority. Grid/list choice changes layout, not filtering or sorting. |
| `tab.clubs` | `ClubsView`, Clubs tab | Initial cover/title/member-count/current-book row skeletons; Club cards without trailing chevrons; no-Clubs empty; retained accepted-invite overlay; create and enter floating actions. Empty reading copy says the viewer has not chosen their book, and can wrap. | `listClubs`; open Club; create; Enter Club sheet | Accepted and previously loaded Clubs remain visible through eventual-consistency/refresh failures without a root error banner. Create is prominent; Enter is compact tonal. No public directory/search. |
| `tab.search` | `SearchView`, Search tab | Idle prompt; debounced query; skeleton; results; no results; error; result already in library; serialized add in flight | `searchBooks`; `createUserBook`; open result detail; open existing/add then personal book | Search by title/author only. HTML is removed from provider description. Add attempts get mutation IDs and hand the created book to the shared store before another add. |
| `tab.account` | `AccountTabView`, Account tab | Identity/avatar, vivid primary verification badge with seal icon when verified, memory-only-session error, Profile/Security/Preferences/Danger groups, inline operation messages. Security exposes the password-reset-link flow; it does not advertise 2FA. | `updateAccount`, `requestEmailVerification`, `requestPasswordReset`, `signOut`, `deleteAccount`; photo picker; language/theme | Sign out starts on first tap and clears local session even if already gone. Delete requires sheet/password. Account name and image are server-backed. |
| `book.personal` | `UserBookView`, opened from Home/Library/Search or Club-related projection | Missing/error or a matching cover/title/progress/rating/notes skeleton while the initial Library load is unresolved; cover/title/author; Club tape when eligible; personal status; a single pale-mint page-progress card; private rating/notes; chronological history. Progress fills move through sunset, amber, cobalt, and mint at 25/50/75%. Completion says Reading complete, with a 1.2s burst that arcs down and fades entirely. The completed card has full-width medium Reread book and outlined Undo completion actions. The interactive five-star rating uses the prominent 30pt iOS visual size. | `getUserBook`, reading-record loads; update rating/notes; confirm note deletion and report success/failure; set page; start/pause/resume/complete/abandon/reset; reread; delete eligible history; delete user book | Club tape matches all viewer Club readings by catalogue/provider identity. Only personal `reading` animates; inactive eligible tape is static at 45% saturation. Reduce Motion shows the completed card without the burst. Failed note saves retain the note and draft. Connected destructive actions are absent/fail closed. Android compensates for Material glyph bounds while preserving the same rendered star proportions. |
| `club.create` | `CreateClubView`, Clubs create action or Home shortcut | Form, optional image, Free Choice/Shared Reading choice, shared duration and late-join choice when applicable, import/point rule choices and info, validation, submitting, error. Free Choice is the default. Image/name/description/rules/policy labels share label-bold styling; label/control gaps are 8pt and field-group gaps are 24pt, without empty validation rows. | One atomic `createClub` with all selected rules and a new mutation ID | Success replaces path with the created Club detail. No follow-up rules PATCH is allowed. Image reference uses the same normalized portable format as profile image. |
| `club.detail` | `ClubDetailView`, Club card/Home/invite acceptance | Initial skeleton; identity/stats; a mode-aware Books section; shared 28/34 Fraunces Books, Leaderboard, Members, and reading-history headers; activity signals; leaderboard filters; roster; reading history for manager; partial failures; closed/unknown read-only. Free Choice preserves the existing zero-book empty card, single full row, and multi-book cover deck; the original large Club section-heading style also applies throughout Home, personal books, vault, and Account. Shared Reading has no separate section or summary route card: an active/scheduled selection becomes one compact neutral card with a prominent 28/34 book title, 16pt vertical padding, no forced height or redundant active-reading label, normal text colors, large unframed cover art fading across the right side and bottom, and a full-width text footer that opens all Club books without a chevron. With no selection, active Owner/Admin sees three spacious icon-led manual, random, and poll action rows; an active Member sees the open poll or an animated waiting card. An open advisory poll can remain visible below an active/scheduled book. | `getClub`, `listClubBooks`, `listClubMemberships`, `listClubReadings`; Shared Reading also loads `listSharedReadingRounds` and `listSharedReadingPolls`. Server-action-gated menu; add book only while policy has capacity; Free Choice start reading; Shared Reading manager `createSharedReadingRound`, `createSharedReadingPoll`, `cancelSharedReadingPoll`; active member `castSharedReadingPollVote`; open vault/member actions/settings/close/reopen/leave/transfer. Tapping the selected-book body opens detailed round participation; its footer or the Free Choice multi-book deck is the sole inline collection entry. The top overflow supplies View all club books only when neither exists, including zero/single collections. There is no collection-only Books ellipsis. | Content stays readable when closed; mutation controls fail closed. Polls are advisory: a vote may be changed while open, and direct manual/random round creation closes the open poll through the server transaction. Every related stacked control occupies the same full width. Loading keeps the eventual card geometry; errors preserve valid round/poll data and expose retry. The selected-book card stacks full-width text above its artwork and reflows the footer for large text; its waiting motion stops under Reduce Motion/system animation settings. At full capacity, Add Book is absent while archive/delete remain. Most-active book, counts, Home current-book projection, and non-placeholder leaderboard rows use only each member's latest lifecycle-`active` ClubReading; pending/suspended rows never count. Leaderboard filters retain every ClubBook, including zero-reader choices. Terminal outcomes map exactly (`read`, `abandoned`, `withdrawn`, `not_read`); a resolved row never offers a second Club use. Departing removes every route and cached round/poll projection for the Club. |
| `club.shared-reading` | `SharedReadingView`, selected-book body on Club detail | Detailed round schedule/participation with a matching round-card skeleton before the first response, last-valid refreshing, recoverable failure, no round, scheduled, active, finalized history, no eligible books, manager setup, viewer pending selection, and viewer suspended guidance. The pushed page always owns the full viewport with the canonical 20pt/dp content inset; sparse lifecycle content never exposes side gutters from the navigation host. Round history retains finalized books and dates. The next-book summary and poll live in Club detail rather than forming another visual section here. | `listSharedReadingRounds`; manager `createSharedReadingRound`, `patchSharedReadingRound`, `startSharedReadingRound`, `cancelSharedReadingRound`, `extendSharedReadingRound`, `finalizeSharedReadingRound`, `reopenSharedReadingRound`; pending viewer `selectPendingClubReading` | Only Owner/Admin manage rounds. Eligible random/manual pool is available ClubBooks absent from every retained round. Manual chooses one book card. Random opens a local carousel and winner celebration, with a secondary Draw again below Use this book to repeat the draw; Use this book advances to a separate start-now/future and illustrated-duration step. Only explicit final confirmation creates the round. Pending selection offers start fresh or an eligible explicit Reading/Paused/Completed import; after the deadline only Completed import remains valid. Suspended rows are read-only here because `activateClubReading` conflicts with Shared Reading mode; after return to Free Choice, the ClubBook card offers Resume. Unknown states remain readable and fail closed. |
| `club.vault` | `ClubVaultView`, tap a Club book | Initial skeleton matching the 116pt cover, title, verdict, and member-note cards; missing-book retry; book identity; own editable progress if owned in the same pale-mint progress card as personal book; verdict summary; spread from 2+ ratings; own verdict; member notes; shared-read error with valid shared rows retained | `listClubBookShared`; personal page update; withdraw own Club reading; manage Club book when permitted | Average adds the viewer's own rating because shared endpoint omits it. Personal fields remain private. Member notes use writer accent; own note is neutral. A failed refresh preserves existing rows and exposes its error without replacing them. The management ellipsis belongs in the navigation header opposite Back, not beside the book title. |
| `club.invitations` | `ClubInvitationsView`, Club management menu | Initial; loaded rows; loaded empty; refreshing with rows; recoverable failure preserving rows; access lost; open/closed/terminal/unknown status presentations | `listClubInvitations`; revoke exact-open invite | Only active owner/admin with server capability enters. Unknown status is readable but not revocable. Club close disables open invitation action without a POST. |
| `club.transfer` | `ClubOwnershipTransferView`, owner management route or ownership-required leave recovery | Loading candidates; none; selection; previewing; eligible/ineligible with policy reason; confirming; commit; semantic recovery; access loss | `listClubMemberships`, `previewClubOwnershipTransfer`, `transferClubOwnership` | Candidate must be another active member with the exact action. Mutation ID is created only on confirmation. Connectivity retry reuses it; semantic recovery refreshes/preview without reposting. |
| `search.detail` | private `BookSearchDetailView`, tap a provider search result | Cover/metadata/description/rating; available or already-owned action; add progress/error | `getBook` when needed; `createUserBook` | Existing book opens personal book. Successful add immediately hands off to the shared projection. |

## Sheets and full-height modal surfaces

| ID | iOS source / presenter | State and decision contract |
| --- | --- | --- |
| `sheet.page` | `BookPageSheet`; Home, personal book, vault | Numeric absolute page bounded by the record/book snapshot; save writes `recordReadingProgress`; cancel makes no request. Quick increments, finished action, slider and Save form one compact content-driven stack without a flexible spacer. The sheet dismisses when the async save finishes, including failure; the presenting surface owns the recoverable error. |
| `sheet.enter-club` | `EnterClubView`; shell deep link or Clubs compact action | Deep link pre-fills and disables the visible token field; manual token remains editable and is validated before POST. Accept serializes requests, handles one auth handoff, ignores stale replacements, and reuses mutation ID only for ambiguous connectivity retry. |
| `sheet.edit-name` | `EditNameSheet`; Account | Persistent name field, validation, saving/error; `updateAccount`; dismiss only after success or explicit cancel. |
| `sheet.change-password` | `ChangePasswordSheet`; Account | Shows verified email and sends `requestPasswordReset`; success/failure remains in a compact content-driven sheet with no flexible gap before the action. No authenticated new-password endpoint is invented. |
| `sheet.delete-account` | `DeleteAccountSheet`; Account | Names permanent loss, requires current password, maps wrong-password and Club-ownership errors to product copy; `deleteAccount`; success clears session. |
| `sheet.club-rules-info` | `ClubRulesInfoSheet`; Create/Settings | Read-only explanation of import counting and imported-reading point policy, localized and scrollable. Its only dismissal is semantically Close, not Cancel, because no decision or editable state is being abandoned. |
| `sheet.club-reading-setup` | `ClubReadingSetupSheet`; Free Choice Club detail book action | Shows exactly one valid path: import an open personal reading or start new when no open record exists. Shared Reading pending selection is owned by `club.shared-reading`, not this sheet. The utility dismissal is an X in the header, not a bottom Cancel row. `createClubReading`; fresh-user-book creation is best effort; success reloads shelf. |
| `sheet.shared-reading-setup` | `SharedReadingSetupSheet`; Shared Reading manager action | A native animated modal opens a manual one-book card picker or a dedicated random carousel over the same eligible pool. Manual has no random controls. Random freezes its pool, chooses a local winner, accelerates/decelerates over 4.8s, stops on that cover, and shows a 600ms celebration. Draw again appears below Use this book and resets the result to repeat the draw over the same pool; both actions are hidden until it finishes. A sole candidate or Reduce Motion skips travel. Choosing a card / Use this book advances to start-now/future and illustrated 14/30/60-day presets plus a custom 1–365-day control. Only the fixed footer confirmation calls `createSharedReadingRound`; selection, animation, editing, and cancel make no request. In-flight controls cannot duplicate submissions; failure keeps the draft open. |
| `sheet.shared-reading-poll` | `SharedReadingPollSetupSheet`; Shared Reading manager action on Club detail | Preview the first four distinct eligible ClubBooks in stable collection order, or all if fewer; only these visible cards enter the poll. No checkboxes, manual/random switches, or timing fields. One fixed Open voting footer calls `createSharedReadingPoll`; failure stays open and dismissal makes no request. A Club needs at least two eligible books. The live ballot always accepts one replaceable vote per reader; manager override/cancel lives in its overflow. |
| `sheet.club-settings` | `ClubSettingsView`; Club menu | Current name/image, reading mode, shared duration/late-join settings, import/point rules; the same label hierarchy and 8pt/24pt field spacing as Create Club; field/image validation; `updateClub`; delete opens nested destructive sheet. Availability follows exact server `edit`/`delete` actions. |
| `sheet.club-delete` | `ClubDeleteSheet`; Club settings | Names Club and permanent consequences; `deleteClub`; success removes/tombstones Club and dismisses its routes. |
| `sheet.club-book-picker` | `ClubBookPickerView`; Add-book floating action | Search/idle/loading/result/empty/error/already-added/capacity; `searchBooks`, then `createClubBook` with new mutation ID; success refreshes Club projection. Known-full capacity replaces the add flow with explicit Club-full guidance; a raced `CLUB_BOOK_LIMIT_REACHED` uses the same guidance rather than the generic add failure. |
| `sheet.club-invite` | `ClubInviteSheet`; Invite floating action | Creating, issued share URL, share action, retry/error; `createClubInvitation`. When the issued content replaces the compact create state, the presented sheet expands with it instead of requiring an immediate internal scroll. Capacity does not suppress issuing; acceptance enforces it. Never display/log raw token except as the server-provided share URL handed to the native share sheet. |
| `sheet.member-actions` | `ClubMemberActionsSheet`; roster row | A compact, content-sized surface with a fully visible title/name and only server-provided promote/demote/unblock/block/remove actions. Promote/unblock are primary, demote neutral, block is destructive, and remove is a full-width `error-container` row in the same action card. It does not bounce or scroll while its content fits; overflow remains available for accessibility. Ownership transfer remains the Club-level transfer route. Empty action sets do not open a sheet. |
| `sheet.member-confirm` | `ClubMemberConfirmSheet`; block/remove | Names member and consequences. Cancel makes no request. Each explicit confirm calls the current iOS member service; a failed attempt remains in the sheet and can be confirmed again. |
| `sheet.club-close` | `ClubCloseSheet`; Club lifecycle menu | Close operation, named read-only consequences, accepted projection, refresh recovery. Closing preserves active ClubReadings, their ReadingRecord links, pages, notes and outcomes; it never converts them to `withdrawn`. Confirmation alone never posts. A successful response installs before reload/toast. Retry after accepted mutation performs refresh only. |
| `sheet.home-club-reopen` | `HomeClubReopenSheet`; closed Home Club card for an active owner with exact `reopen_club` | Names the Club and consequences. Reopening exposes the same preserved ClubReadings; it does not synthesize replacements. Opening or cancelling makes no request. Confirmation creates the mutation ID, reuses it only for an ambiguous connectivity retry, installs the returned open Club before reload/toast, and dismisses after completion. |
| `sheet.club-leave` | `ClubLeaveSheet`; Club menu | Names five permanent consequences. Owners cannot leave until transfer. Cancel creates no mutation ID/request. `leaveClub` 204 removes projection/routes before reload; ambiguous retry keeps the same ID. |
| `sheet.book-management` | `ClubBookManagementSheet`; vault menu | Archive/unarchive/delete state machine with exact capability. Delete only without Club-reading history; in-use delete offers archive. Accepted mutation is never reposted when refresh fails. |
| `sheet.reading-withdrawal` | `ClubReadingWithdrawalSheet`; vault | Clarifies that Club removal does not abandon/delete personal reading. `withdrawClubReading`; cancel no request; conflict converges by refresh without repost. |
| `sheet.invite-revoke` | `ClubInvitationRevokeSheet`; invitations row | Names invitation creation date; only exact `open`; cancel no request; returned row replaces only matching identity; race codes converge by refresh. |
| `sheet.transfer-confirm` | `ClubOwnershipTransferConfirmationView`; transfer preview | Restates candidate, Club, role/policy consequence. Commit is enabled only for the still-selected eligible preview; duplicate confirm is ignored. |

## Native dialogs and menus

| Surface | Presenter | Contract |
| --- | --- | --- |
| Personal-book overflow menu | `UserBookView` | Only valid state transitions/destructive options for the current personal and connection state. Uses platform destructive semantics. |
| Delete private note confirmation | `UserBookView` notes card | One native confirmation names permanent deletion. Cancel makes no request. Confirm removes only the selected occurrence after the notes PATCH succeeds; a changed notes snapshot invalidates confirmation. Success shows Note deleted; failure preserves notes and shows explicit toast plus inline error. |
| Delete reading history confirmation | `UserBookView` history row/container | Names the pass/date; only unconnected eligible history. Attached once near the trigger; confirm calls `deleteReadingRecord`. |
| Delete personal book confirmation | `UserBookView` | Names the book and private data affected; connected records prevent/replace destructive action according to iOS capability. |
| Reset mistaken completion confirmation | `UserBookView` | Undo completion / Desfazer conclusão names the reset to page zero, creates/replaces the active pass, and retains earlier history exactly as the iOS coordinator does. |
| Club overflow menu | `ClubDetailView` | View all club books is a read-only fallback when neither the selected-book footer nor the Free Choice deck provides collection access. Edit, invitations, lifecycle, ownership transfer, and leave remain independently gated by server actions/state. |
| Open poll overflow | `SharedReadingPollCard` | Active Owner/Admin sees Choose manually and Cancel poll; Members see the single-choice ballot without manager actions. |
| Vault overflow menu | `ClubVaultView` | Withdrawal and Club-book management appear independently from matching capabilities. |

Android uses Material menus, dialogs, bottom sheets, pickers, share intents, keyboard actions, and
back navigation. It preserves item order, semantic/destructive roles, dismissal rules, retry
ownership, and accessibility labels; it does not reproduce iOS-specific popover arrows or sheet
chrome.

## Approved future visual contract (not a current route)

The signed-in shell remains exactly five tabs — Home, Library, Clubs, Search, and Account. A future
Badges destination is a shared pushed route entered from the Home achievement preview or the
Account Badges row; it is not a sixth tab and is not implemented by the current product contract.

Keep the current `StatusBadge` component separate from the future `AchievementMedallion`:

- A StatusBadge is the existing non-interactive 28pt pill for facts such as Verified or Read.
- An AchievementMedallion is a future round illustrated milestone object, presented inside an
  AchievementTile with title, earned/in-progress/locked state, and criterion/progress.
- Locked achievements repeat the state with an icon, text, and accessibility semantics; color or
  lowered chroma alone is not sufficient.
- Future achievement previews and tiles must not alter current Home/Account section order, Club
  behavior, rankings, or navigation. They require an iOS-led product/backend decision and new
  deterministic/accessibility coverage before the route is exposed.

## Push entry points

There is no currently active device-registration operation in OpenAPI. When the server contract
adds one, FCM data notifications may carry only the typed fields in
`fixtures/product/push-events.json`. A notification route is parsed by the same app-link policy as
a tapped HTTPS/custom link, queued across authentication when necessary, and never logs its token.
