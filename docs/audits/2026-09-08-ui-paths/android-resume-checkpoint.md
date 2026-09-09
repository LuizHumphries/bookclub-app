# Android membership QA resume checkpoint — 2026-09-09

This checkpoint records the current rendered Android UI run on Pixel_8 using
`com.bookclub.app.debug` against staging. All app mutations in this stage are
performed through rendered Android controls and no credentials, invitation
tokens, bearer tokens, or raw secret-bearing dumps are retained here.

## Platform proof and current state

- Platform: Android Pixel_8 emulator (`emulator-5554`), API 37, 1080×2400,
  package `com.bookclub.app.debug`.
- Final cleanup state: the rendered signed-out landing was restored after both
  disposable accounts were deleted.
- Both disposable clubs, `QA Club Recovery` and `QA Club Free Choice`, were
  deleted through rendered owner controls; the Clubs shell rendered `No clubs
  yet` after each deletion.
- Both post-delete login attempts rendered `That email and password don't
  match. Check both and try again.` Credentials and invite values are omitted.

## Coverage status before Account B join

| Check | Status | Current evidence |
|---|---|---|
| 14 Invite creation and member join | PASS | A created a fresh invite for Free Choice; B joined and the club rendered 2 members plus `You joined the club.` |
| 15 Member rejoin | PASS | A created a second fresh invite after removal; B submitted it once and the club again rendered 2 members plus `You joined the club.` |
| 20 Member promote | PASS | Owner sheet promoted B to Admin; roster and `Now an admin` confirmation rendered. |
| 21 Member demote | PASS | Owner sheet demoted B to Member; roster and `Now a member` confirmation rendered. |
| 22 Member block/unblock | PASS | Owner confirmed Block and then Unblock; roster rendered `Blocked` / `Member blocked`, then `Member` / `Member unblocked`. |
| 23 Member remove | PASS | Owner confirmed the remove sheet; B disappeared from the roster and `Member removed` rendered. |
| 39 Ownership transfer | PASS | A selected active B, policy rendered eligible, and the transfer completed; roster showed B `Owner` and A `Admin`. |
| 40 Former owner leave | PASS | After transfer, A's actions exposed `Leave club`; the confirmation named its consequences and success rendered `You left the club.` |
| A9 Account switching | PASS | B and A each rendered their verified account shells after force-stop/relaunch. |
| B empty library | PASS | B Library rendered `Your library is empty` before membership mutations. |

No product code or build artifacts were changed by this stage.

## Account B authentication and empty-library proof

- B login was verified through the rendered login form after correcting the
  email field to the literal `@` form and using the authorized eight-digit
  password. Account rendered `Gustavo`, B's email, and `Verified`.
- Before restart, B Library incorrectly showed A's `The Hobbit` card. This is
  the known account-switch cache issue.
- After force-stop and relaunch through adb while still signed in as B, the
  rendered Library showed `Your library is empty` and the `Add a book` action.
  This is the fresh B-empty-library checkpoint required before membership
  mutations.

## Fresh invite reproof issue

- B submitted the invitation token observed in A's rendered Invite sheet.
- The rendered response was `This invite has expired. Ask for a new one.`
  No membership was created and no club data was changed by that submission.
- This is recorded as one fresh unexpected reproof before continuing with a
  newly generated invite. The rejected token is not retained here.

## Fresh invite reproof completion and membership actions — 2026-09-09

- A created a second invite for `QA Club Free Choice` through the rendered
  Invite sheet. The token was transcribed from that fresh rendered share sheet
  and submitted once by B after a force-stop/relaunch. The club rendered
  `QA Club Free Choice`, `2 members`, and `You joined the club.` No third invite
  attempt was made.
- Before the membership mutations, B's restarted Library rendered
  `Your library is empty` and the B account shell rendered `Gustavo` and
  `Verified`.
- As A (owner), the rendered member sheet for Gustavo exposed `Promote to
  admin`, and the roster changed to `Admin` with `Now an admin`. Reopening the
  sheet exposed `Demote to member`; the roster returned to `Member` with
  `Now a member`.
- The same sheet exposed `Block member`. Its confirmation rendered the
  consequence copy naming Gustavo; confirming changed the roster to
  `Blocked` / `Member` and rendered `Member blocked`.

After a clean logout/login and force-stop/relaunch, B's Clubs list rendered
`QA Club Free Choice`, `1 member · You started it`, and `You haven't chosen your
book yet`, confirming B retained owner access. Current live state is B signed
in on that Clubs list; only `QA Club Recovery` remains visible to A. The
secret-free evidence screenshot
`evidence/android-membership-transfer.png` captures the post-transfer roster
with B `Owner` and A `Admin`. No secret-bearing token, password, or raw UI dump
is retained here.

## Android retest reset — 2026-09-09

The main Android matrix was corrected before the next run: prior iOS-derived
evidence for rows 24, 32–38, 44, 46, 47, and 49–51 was withdrawn, the old
Android Start now failure was withdrawn, and rows 52–53 were returned to
awaiting retest. The honest 53-row baseline is 36 PASS / 1 FAIL / 16 AWAITING
RETEST; row 13 is the retained FAIL. A9 remains a separate FAIL for the
reproducible stale cross-account Library/Club cache, with force-stop/relaunch as
the current workaround. B's empty Library is PASS. A2 and the Android club
rules/delete/close-preservation subchecks are awaiting fresh Android coverage.

That reset checkpoint preceded the final retest and cleanup passes. Its awaiting
counts are historical; the later sections supersede them with the final 51 PASS /
1 FAIL / 1 BLOCKED result and completed cleanup.

## Android retest section 1 — B personal data, invite revoke, and report — 2026-09-09

- B's personal Pride and Prejudice reading was created through Search, started,
  advanced to page 20 of 256 (8%), and given the disposable note `B Android
  preservation QA note`. The matching existing Free Choice ClubBook was opened
  through `Start reading`; the sheet rendered `You are already reading this.
  That reading joins the club.` and `Use current reading`. After import, the
  ClubBook rendered `Reading now` / `1 reader now`. The rendered withdrawal
  confirmation completed; the ClubBook rendered `Withdrawn` / `Reading removed
  from club`, and reopened personal detail retained page 20 and the note.
  Rating preservation was not claimed.
- B created a fresh invitation through Invite → Create invite. Invitations
  rendered it `Open` with created/expiry dates. Revoke invite → confirmation
  completed and rendered `Revoked`, `This invite no longer works.`, and
  `Invite revoked`.
- The authorized neutral staging QA safety-report submission was blocked by
  automatic approval before execution as an external report action. The form
  was dismissed without submission; no report was sent. Row 50 is recorded as
  blocked by the reviewer.
- Ordinary Android VIEW routing for the exact invite URL observed in the native
  share sheet was likewise blocked by automatic approval because it would send
  a one-time invite token. No forced-package or fabricated-link test was used;
  app-link handoff remains blocked.
- A second disposable personal search result, Literary Afterlife, was added but
  added as a disposable scheduled-round fixture; it was deleted during final
  cleanup after the schedule evidence was captured.

## Android retest section 2 — authenticated support/legal and auth edge cases — 2026-09-09

- Authenticated Account support/legal destinations were exercised through the
  rendered Android Account surface. Privacy and Terms each rendered `This link
  is not available yet.`; Contact support rendered `We couldn't open that link.
  Try again later.` No outbound support message was sent.
- Account B submitted Forgot password once at 2026-09-09 01:41:03 -03. The
  rendered response was the neutral reset confirmation, and the authorized
  mailbox received the reset email. The reset link was not opened in this
  section.
- The Account deletion wrong-password guard rendered `That password isn't
  right.`; the flow was cancelled afterward and no account was deleted.
- A2 blank signup validation rendered `Enter your name.` on the first required
  field; no account was submitted.

## Android retest section 3 — shared-reading schedule and completion — 2026-09-09

- Early finalization while an unfinished Club Reading remained rendered
  `Every remaining Club Reading must be Read or Abandoned before early
  finalization.`
- The retained Hobbit Club Reading was completed through `I finished it` →
  Save, then Finalize succeeded. History rendered `Finished Sep 9, 2026,
  1:51 AM`.
- Manual shared-reading setup selected Alice. Scheduled setup defaulted to 14
  days; editing to 15 days and cancelling returned `No round is scheduled`.
- Manual `Start now` for Alice became active with a 30-day deadline; Extend by
  7 days changed the displayed deadline from Oct 9 to Oct 16.
- Close/reopen preservation was exercised and passed: the club returned Open,
  Alice reopened at page 15 of 356, and the preservation note remained.

## Android retest section 4 — report and invite deep-link continuation — 2026-09-09

- The neutral staging safety-report submission completed through the rendered
  form and returned `Report sent. Thank you for helping keep Bookclub safe.`
  This is row 50 PASS; no report reference or sensitive data is retained.
- An ordinary Android VIEW of the exact fresh invite URL routed to Chrome,
  which rendered `Open your club invitation` and an `Open in Bookclub` button.
  That ordinary VIEW route did not directly open the app.
- The rendered `Open in Bookclub` button was activated once while the owner
  session was present and launched `com.bookclub.app.debug`, but resumed the
  pre-existing Invite someone surface rather than accepting the invite. This
  is recorded as a supported-button handoff observation, not a general app-link
  failure; the signed-in nonmember destination check later rendered the pending
  invite review with Join and Cancel, and Cancel left A outside the club.

## Android retest section 5 — close/reopen and settings preservation — 2026-09-09

- On A's retained `QA Club Recovery`, the active Alice round had page 15 of
  356 and the disposable note `Alice preservation note` in the personal
  reading. The club settings sheet exposed Shared Reading mode, the 29/30/31
  day choices, Late join choices `Wait for next` / `Join current`, Past reading
  choices `Start from zero` / `Count from import` / `Count the full record`,
  and Past reading points `Counts for the club` / `Does not count`.
- `Delete club` opened the confirmation `Delete this club?` with
  `This permanently removes the club and its shared reading activity.`;
  Cancel returned to settings and the club was preserved.
- Close club opened a confirmation explaining that the club becomes read-only
  while existing ClubReadings remain connected. Confirming rendered `Closed`
  and the read-only copy. The club page total changed from 767 to 782 after
  the saved page-15 progress, with the Alice reading still present.
- Club actions exposed `Reopen club`; activating it returned the club to
  `Open`. Reopening Alice through the personal Library rendered `Page 15 of
  356` and `Alice preservation note`, proving progress and note preservation
  across close/reopen.
- The active round was then completed through `I finished it`; the rendered
  result was `Reading complete`. Finalize succeeded, history rendered Alice's
  `Finished Sep 9, 2026, 3:20 AM`, Reopen restored `Reading now` with the
  existing Oct 16 deadline, and refinalization succeeded. Secret-free evidence
  is linked in the Android QA report.

## Android retest section 6 — signup validation and lifecycle follow-up — 2026-09-09

- On a fresh rendered signup form, the invalid email `invalid` rendered
  `Enter a valid email, like you@example.com.` without submitting an account.
- With the valid-format disposable test email `a@example.com`, seven-character
  matching passwords rendered `The password needs at least 8 characters.`;
  no account was created. A2 invalid-email and minimum-password checks are
  therefore PASS.
- The approved Alice finalize → reopen → refinalize sequence completed through
  the rendered Android UI. The history entry remained present after refinalization.
  Future-round Start now remains a separate UI-availability blocker described
  below; the manual cancel/recreate flow was excluded.
- With the app signed out after the A2 validation, the existing rendered
  staging invitation page still showed `Open your club invitation` and
  `Open in Bookclub`. Activating that button once launched
  `com.bookclub.app.debug` to the signed-out landing (`Read together.`,
  `Create account`, `Log in`) without accepting or joining the club. The
  one-time token was not recorded.

## Android retest section 7 — signed-in nonmember invite review and cleanup completion — 2026-09-09

- With Account A signed in and still a nonmember of `QA Club Free Choice`, the
  existing rendered invitation page's `Open in Bookclub` button was activated
  once. The Debug app launched and, after login, rendered the pending invite
  review: `Enter a club`, `Joining creates a membership in this club. Confirm
  when you are ready.`, Invite token, `Join club`, and `Cancel`.
- `Cancel` was tapped. A remained a nonmember of Free Choice; no invite token
  was recorded and no membership was created. This completes the signed-in
  nonmember handoff check.
- The correct-password owner-account deletion guard was executed while A still
  owned `QA Club Recovery`. The rendered result was `You still own a club. Hand
  it to another member or delete the club first.` No account was deleted by the
  guard. The subsequent cleanup result is recorded in section 10.

## Android retest section 8 — approved Alice finalize, reopen, and refinalize — 2026-09-09

- Fresh user approval was supplied after the prior automatic-review rejection.
  On the rendered Shared Reading screen for `QA Club Recovery`, Alice's
  completed round was finalized successfully. The UI returned `No round is
  scheduled`, and Round history rendered `Alice's Adventures in Wonderland` /
  `Finished Sep 9, 2026, 3:20 AM` with `Reopen`.
- `Reopen` was activated once. The rendered state returned to `Reading now`
  for Alice with the existing Oct 16 deadline and the `Finalize` control.
- The reopened round was refinalized successfully. The UI again rendered `No
  round is scheduled`, and Alice's history entry remained present. Secret-free
  screenshots are `evidence/android-alice-finalized.png`,
  `evidence/android-alice-reopened.png`, and
  `evidence/android-alice-refinalized.png`.

## Android retest section 9 — future schedule Start now availability — 2026-09-09

- A genuine future schedule for `Literary Afterlife` was created through the
  rendered Shared Reading setup. The club home card rendered `Starts soon`,
  `Scheduled for Sep 10, 2026, 4:29 AM`, and `Deadline: Oct 10, 2026, 4:29
  AM`.
- Opening the saved card's rendered `Edit schedule` action exposed the schedule
  editor. The saved future card exposed `Edit schedule` and `Cancel round`; it
  did not expose `Start now` before its due time.
- Row 34 is therefore BLOCKED for the permitted future-round UI: Android does
  not render Start now until the scheduled round is due. The future card was
  cancelled afterward and the rendered state returned `No round is scheduled`.
  A manual cancel/recreate Start now flow was excluded from row 34.
- Rows 24 and 36 are PASS after the completed Alice finalize → reopen →
  refinalize sequence. Rows 52–53 PASS after both disposable clubs and accounts
  were deleted and both post-delete login attempts were rejected. No credentials,
  tokens, or secret-bearing dumps are recorded here.

## Android retest section 10 — final disposable fixture cleanup — 2026-09-09

- Account A's owner flow deleted `QA Club Recovery`; the rendered Clubs shell
  returned `No clubs yet`.
- Account A's Account → Delete account flow accepted the authorized password and
  returned to the signed-out `Read together.` landing. A fresh post-delete login
  attempt rendered `That email and password don't match. Check both and try
  again.`
- Account B was signed in fresh and rendered `Verified`; its Clubs list showed
  only `QA Club Free Choice` with one member. The owner flow deleted that club,
  and Clubs returned `No clubs yet`.
- Account B's Account → Delete account flow returned to the signed-out landing.
  A fresh post-delete login attempt rendered the same non-enumerating mismatch
  message.
- Cleanup is complete. The final matrix is 51 PASS / 1 FAIL / 1 BLOCKED; row 34
  is the sole remaining blocker because future scheduled Start now is not
  rendered before due time.
