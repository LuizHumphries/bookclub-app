# iOS native tour — 2026-09-22

This tour records native iOS simulator work against a Debug/Staging build and
a local HTTP fixture. It is a route and state sample, not a claim that every
failure path was exercised. The evidence is cross-referenced in
[`flow-audit.md`](flow-audit.md).

## Evidence and limits

- The local fixture used the app's API-base override at
  `http://localhost:4317`. Auth, club, badge, safety-report, and reaction
  mutations marked synthetic were UI/state observations; they are not live
  backend durability evidence.
- No production credentials, store account, mailbox, bearer token, invitation
  token, purchase, restore, or live staging authorization was used. Account
  deletion was exercised only against the synthetic local fixture, including
  controlled `400`/`409` responses and a final `204` session-clearing path.
- The valid error-path reproduction for password reset used a closed local
  port. The button re-enabled with no visible error or success notice; the
  source projection is documented as P1 in [`flow-audit.md`](flow-audit.md).
  A separate Debug deep-link run confirmed local mismatch validation and a
  matching synthetic reset confirmation; that does not close the request-email
  failure finding.
- A safe synthetic Reactions header capture is retained at
  [`ios-reactions-header.jpg`](ios-reactions-header.jpg). It is visual
  evidence for the center hit-target reproduction and contains no credentials
  or user data.
- The fresh Remove Reading medium-sheet capture is retained at
  [`ios-reading-withdrawal-initial.jpg`](ios-reading-withdrawal-initial.jpg);
  it shows the clipped initial title/action and offscreen Cancel before a
  content swipe. It is synthetic evidence only.
- The closed-port reset reproduction is retained at
  [`ios-reset-failure.jpg`](ios-reset-failure.jpg); it shows the settled form
  without a visible error notice.
- The installed Staging expired-verification-link reproduction is retained at
  [`ios-auth-link-expired.jpg`](ios-auth-link-expired.jpg); it is synthetic and
  contains no token.
- Durable Debug captures for the normal confirmation and the controlled wrong
  status are retained at [`ios-auth-verify-success.jpg`](ios-auth-verify-success.jpg)
  and [`ios-auth-verify-202-accepted.jpg`](ios-auth-verify-202-accepted.jpg).
- The controlled Library load-error capture is retained at
  [`ios-library-error-copy.jpg`](ios-library-error-copy.jpg); it contains only
  synthetic fixture data.
- The pre-existing deterministic-tour proposal is the local file
  `docs/plans/maestro-luna-implementation-prompt.md`; it is outside this QA
  pack and is not implemented by this audit.

## Journeys reached

| Journey | Runtime observations | Boundary that remains unverified |
| --- | --- | --- |
| Launch, notification, and auth landing | Notification permission was denied; the Portuguese landing appeared. Sign-in empty/malformed errors cleared on edit. Create Account fields and full scroll were reachable; empty submit showed a name error. A synthetic 202 reached Check Your Email with a read-only destination; resend succeeded with “Request sent. Check your inbox and spam.” and disabled Try again in 48s, then Back returned to Log in. Fresh Debug auth also rendered the `403 EMAIL_NOT_VERIFIED` screen, a controlled `429 Retry-After:17` countdown, and the restored `202` resend notice. Privacy and Terms both showed unavailable feedback because the configured URLs are blank. | No delivered-email claim; the reset-request 202 was observed natively, while mailbox delivery, OS push, and live staging authorization remain unverified. |
| Password reset and confirmation links | From Log in > Forgot password, malformed input validated and Back retained the email. With `tour@example.invalid` and no local listener, Send link settled enabled with no visible error/success. A fresh Debug password link showed mismatch copy, then matching values reached “Sua senha mudou. Entre com a nova senha.” (snapshot 75). A fresh verification link with normal fixture `204` reached “E-mail confirmado” (68). | The closed-port request error remains the P1 projection defect; no mailbox delivery claim. |
| Session expiry and relogin | A synthetic expired-session response invalidated the token, presented the session-expired gate, and relogin restored the shell. The onboarding/changelog sequence advanced through five slides to Finish; a pending changelog was lower priority than an earned badge. | Live current-bearer 401, launch restore failure, late response from an older session, and invitation preservation across relogin were not all run natively. |
| Home and Library | Home showed the reading/stats surface. Saving page 128 → 138 updated Home and Library. Want to Read empty state offered Search; Search → result → detail → author sheet filtered MaraVale, Close returned to Library. With one populated book, Genre and Date appeared as peer filter submenus; Date → Custom Range opened the native date sheet, Cancel/Apply worked, Filters(1) appeared, first-level Clear Filters reset the date while retaining Reading, Grid ↔ List switched, and sort choices Latest/Date/Title A–Z/Z–A were visible. A controlled `GET /v1/user-books` 503 showed “Sua biblioteca está vazia” above “Sua biblioteca não carregou. Puxe para tentar de novo.”; Try again returned the populated library after the fault was removed. After removing the seeded A Field Guide to Wonder, Search > Field exposed Add; Add succeeded and Library > Want to read read the book back. A controlled `POST /v1/user-books` 500 showed “We couldn't complete that. Try again later.” and the route fault was removed. | The error/retry transport path passed, but the shared empty title makes the failure state ambiguous (P2 copy/state clarity). Multi-reading paging and ordering correctness with multiple books remain gaps. |
| Personal book and reading | Personal-book menu Remove opened named confirmation; dismissing outside left the item intact. After bottom scrolling, page controls clamped at 0 and 320; restoring 128 and saving left the card at “Página 128 de 320”. Rating changed from 4.5 to 2.5 and remained on reopen. “Audit note 22 Sep” was created, its audience changed to Per Club, canceling deletion preserved it, and confirmed deletion removed it. Controlled rating and annotation 500s retained the draft/state and showed “Isso não foi salvo. Tente de novo.”. On the promoted fixture, `I finished it` at page 320 showed the completion panel; Reread eventually returned the active page-0 state while retaining the completed history row, and a second finish followed by Undo completion removed that history row and returned page 0. The history Delete confirmation also removed a completed row successfully. Fresh seq195 still exposed five star targets with repeated `Favorite`/symbol labels instead of one 1–5 adjustable readout in the rs/1 hierarchy. | Completion, reread, correction, and history deletion are covered against the promoted in-memory fixture. The rating hierarchy/source discrepancy is a P2 candidate pending direct VoiceOver focus and adjustable-value confirmation. |
| Account and settings | Name draft `QA Tour` then Cancel preserved `QA Reader`. A second synthetic name save changed the account projection to `QA Reader Updated` at seq 130, and a follow-up save restored `QA Reader` at seq 133. Injected Change Password 500 showed localized error. English/Dark preferences applied and remained visible after a Debug relaunch; Privacy changed from All Clubs to Per Club and exposed the individual control. Selecting Cozy caused a SpringBoard/app-switcher transition and required relaunch, so icon readback is still open. Notification switch attempts on this simulator produced no new engagement PATCH; no OS permission/FCM delivery claim. Logout returned to public landing. Delete controls were reachable: empty password showed “Enter your password”, controlled 400 showed “That password isn’t right.”, controlled 409 showed the ownership-transfer message, and a final synthetic 204 returned to signed-out landing. The unsigned simulator showed the memory-only token warning. | Persisted signed session restore, successful password change, icon readback, OS push behavior, and live account deletion remain external or fixture-bound; the synthetic delete status branches are covered above. |
| Club owner role | With corrected fixtures, owner Settings, Invite, Add, Close, and Delete were reached. Settings could scroll to Save/Delete, then back to Free Choice and Shared Reading; Cancel discarded drafts. A fresh settings edit saved “Owner’s Reading Room Renamed” and returned the renamed detail with “Club settings saved”. Rules info opened and rendered the Free Choice/Shared Reading explanations before closing. A fresh invite was created, appeared in Invitations with created/expiry dates, and its Revoke confirmation stated the link could not be restored; confirming it changed the row to Revoked / “This invite no longer works.” Close rendered the read-only consequences, returned Closed/read-only with “Club closed”, and Reopen restored Open with “Club reopened”. The earlier current-contract pass also confirmed Delete Club: after the consequence confirmation, `DELETE /v1/clubs/{clubId}` was followed by the Clubs reload without the deleted club. Existing Admin and Member rows opened sheets exposing Report profile and Cancel only, matching the returned capability projection in this fixture. A later corrected current-contract fixture pass started from a four-row roster and exercised Promote QA Member → Admin, Block/Unblock QA Guest with visible Blocked → Member readback, Demote QA Member → Member, and Remove QA Guest with the roster changing from four to three rows. The same pass transferred ownership to active QA Member; the current bearer QA Reader remained in the Club as Admin, the candidate became Owner, and post-transfer Leave removed the Club from the Clubs list. At the largest supported accessibility text size, the club title, Open status, summary metrics, owner actions, and tab bar remained visible in the same route; the subset showed no clipping. On v4, Account Choose photo selected the small QA tile and showed the purple avatar with Remove photo/Change photo; Club Settings Add image selected the oversized tile and showed “That image is too large. Choose an image up to 3 MB.” without a Club PATCH, then the small tile saved with “Club settings saved” and the purple Club detail image read back. Creating from an account already at three Clubs opened the “Coming soon” two-Club cap/tester-promise sheet and Got it closed it. | Conflict/retry/offline and other limit states remain unverified. Media selection/upload/readback and the oversized-selection error are synthetic local-fixture evidence; backend storage durability remains unverified. |
| Club member role | Member saw Shared Reading details with deadline and Open in library. Member surface exposed Report and Leave, without manager controls. Leave confirmation showed five consequences; scrolling reached actions and Cancel worked. | Member authorization failures, report retry, leave success, and mixed lifecycle states remain gaps; the synthetic signed-out invitation acceptance is covered separately below. |
| Roster and entry flows | Roster QA Member/Guest actions showed Promote, Block, Remove, Report, and Cancel. On the corrected current-contract fixture, Promote, Block → Unblock, Demote, and Remove all committed through the native UI with refreshed roster readback; the removed row disappeared. Under-limit Create Club showed the full form and defaults; empty Create focused the name and showed the profile-oriented “Enter your name.” copy before Back. Enter Club with `invalid` showed the invalid-invite/ask-for-a-new-invite error, disabled submit, and Cancel was safe. | Role-mutation error/retry, authorization denial, created-Club persistence, and other invitation states remain gaps; valid signed-out handoff and acceptance are covered separately below. |
| Expired verification link | The installed **Staging** app (not the Debug localhost fixture) opened a synthetic invalid verification URL. “Confira seu e-mail” showed the generic “link sent to:” header with no destination; the expired/used notice, Retry, and Back rendered. Back returned to signed-out landing, where Account is unavailable even though the notice directs recovery to Account. The Debug-only rerun separately verified a normal `204` link and did not replace this terminal-copy finding. | Network retry and signed-out recovery copy remain gaps. |
| Shared reading manager and poll | After enabling Shared Reading in Club settings, Finalize on the seeded active round returned “No round is scheduled” and added a completed history row. The seeded poll opened with two options; QA Reader’s vote changed from The Quiet Atlas to A Field Guide to Wonder, with the visible total/count readback changing 0→1 then 1→0 and 0→1. Cancel Poll returned manager selection. Choose manually selected A Field Guide to Wonder, 14 days, Schedule, and the native date/time picker; Club detail read “Up next / Scheduled…”, Manage shared reading read “Starts soon”, Start now read “Reading now”, and Finalize returned no scheduled round with both history rows. Add a club book searched The Last Lighthouse and the native Add book action returned to the manager with Books 2→3 and “Book added to the club”. | Conflict, retry/offline, multi-member correctness, server refresh, and backend durability remain gaps; the fixture’s POST/readback is synthetic UI evidence. |
| Past-reading review and ownership transfer | On v4 pending-review mode, Review Past Readings showed A Field Guide to Wonder with I’ve Read/Haven’t Read. Tapping I’ve read it showed “Review saved”; the same sheet immediately read “Nothing needs your review” after the stateful GET refresh. The earlier v3 pass also exercised Haven’t read it with the same saved/readback UI, but used a temporary valid POST override and hot-forced GET, so it remains controlled UI evidence. A separate corrected current-contract pass selected active QA Member, showed eligibility/policy counts, confirmed ownership transfer, and read back the current bearer as Admin and the candidate as Owner. Opening Leave after transfer and confirming it removed the Club from the Clubs list. | Review conflict/retry/offline, authorization denial, and backend durability remain gaps; v4 stateful fixture readback is still synthetic UI evidence. |
| Club Vault and confirmation sheets | The Club Vault path reached Remove reading/withdraw, Finish Club Book, Give 7 more days, Archive, and Delete actions. On v4, Give 7 more days showed “Seven days added”; Archive showed the consequence copy, then returned “Archived” and “Book archived”; Delete showed the preservation copy for the personal book and returned Books 2→1 with “Book removed from club”. Remove The Quiet Atlas reading showed the explicit ClubReading/personal ReadingRecord preservation copy, then returned “Reading removed from club” and refreshed the v4 readings/club projections. The current v4 recapture only opened the Move Book to Past Reads popover, while an earlier current-contract pass did tap Finish Club Book and recorded `POST /v1/clubs/{clubId}/club-books/{clubBookId}/finish` followed by refresh GETs in `ios/requests.log`; that historical commit is kept separate from the v4 run. Owner Add Book opened To Read search; `QuietAtlas` returned three results, an existing result showed Already in Club, Read offered Add Past Read, and a new result opened Past Read setup. Everyone was the default audience; Not Everyone disabled Add until QA Reader was selected. Cancel unwound setup → picker → Club without importing. | The withdrawal sheet’s initial lower controls remain a P2 presentation finding; fresh catalog past-read import and v4 finish re-run, retry/offline, and backend durability remain unverified. |
| Badges and safety | Badge award opened View All, then pending changelog was shown after the award. Badges displayed partial earned/in-progress items and detail criterion/progress. Safety Report kept Submit disabled until “Something else” was selected; synthetic POST reached reference/support/Done. | Badge load failure, report network failure/retry, moderation backend durability, and push delivery remain gaps. |
| Reactions | Audience picker selected Owner only and Done. Page 999 disabled Continue; page 128 enabled it. Empty content disabled the flow; text → review → Publish produced Yours Page 128 group 2 rows. A collapsed section expanded by tapping the title or using accessibility (AX) activation, but repeated taps in the blank center did nothing. | Delete, cancel, audience changes after save, feed refresh/failure, and Android interaction parity remain unverified. |
| Invitation handoff | A signed-out Debug launch staged a synthetic invite marker. After manual login, the pending invite sheet appeared; “Entrar no clube” issued the accept request and the shell reloaded club data. The local one-club list override was used only to bypass the current client cap during this acceptance check and was removed afterward. | Real invitation delivery, duplicate accept, expired/revoked invite, and live membership authorization remain unverified. |

## Role and failure conclusions

The corrected fixture confirmed the role split that matters before membership:
owner-only settings, lifecycle, invitation, and Add Book controls were visible
to the owner; a member received reading details, Report, and Leave, without
manager controls. The tour also confirmed that destructive confirmations
are cancellable, including when their long body needs scrolling.

The iOS password-reset projection is a confirmed native failure: a transport
failure leaves no visible feedback. Android also has a confirmed P1 Reactions
empty-page validation failure; the expired verification-link recovery,
wrong-success-status acceptance, and Reactions center hit zone are P2 findings. The other release gates are
configuration or verification gaps: public legal URLs are absent, the native
CI workflow omits existing suites and Android instrumentation, and six golden
cases (43 assertions) need reference triage. Club confirmation copy and
initial-sheet framing are a P2 UX defect; the action remains reachable after
scrolling.

The tour did not verify billing or entitlement behavior because neither client
contains a purchase, receipt, restore, or subscription implementation. See the
paid-membership section in [`README.md`](README.md) for the server-policy and
store-integration prerequisites.

The corrected current-contract fixture used for the role batch was
`/private/tmp/bookclub-qa-20260922/stateful-v3-current/server.py`, SHA-256
`9e4610a9abb06ef55660447adefa8bc341f4b865ab500e13443ce9e45269cdc5`. It was
promoted to the iOS listener on port 4317 with a clean `{\"faults\": {},
\"modes\": {}}` control. The native sequence and endpoint paths are retained
in `/private/tmp/bookclub-qa-20260922/ios/requests.log`; the final Clubs-list
state is captured at [`ios-role-transfer-leave-v3.jpg`](ios-role-transfer-leave-v3.jpg).

## Reopened Debug path pass

The dedicated Debug target was verified with XcodeBuildMCP defaults set to
scheme `Bookclub`, configuration `Debug`, bundle `com.bookclub.app.debug`, and
the iPhone 17 Pro Max simulator (`ACE5FAE3-EE0C-4585-A756-15D994E75358`). The
Staging bundle was removed from this temporary simulator so the shared
`bookclub://` scheme targeted Debug. The repaired fixture at `localhost:4317`
served normal `204` verification, `204` password confirmation, controlled
`403`/`429`/`202` auth responses, a contract-valid invitation `200`, and the
stateful account/library readbacks used later in the pass.

Fresh native evidence is recorded in `ios-paths.md`: verification success
(snapshot 68), reset mismatch/success (72/75), wrong `202` verification
acceptance (76), resend recovery (80–83), invitation sign-in/acceptance
(107–109), reset-request success (117–119), account name save/readback
(127–133), and Library 503/retry (141–143). Durable screenshots include the
verification outcomes and [`ios-library-error-copy.jpg`](ios-library-error-copy.jpg).
Request logs record endpoint methods and paths only; no credentials or link
tokens are retained. The detailed path ledger, including all 122 named
behavior scenarios and the remaining causes, is [`ios-paths.md`](ios-paths.md).

The current-contract role batch added native evidence for roster mutations,
ownership transfer, and post-transfer leave (see `CLUB-06` and `CLUB-11` in
the path ledger). The final runtime state had only Admin’s Book Circle and
Member’s Quiet Shelf on the Clubs list, proving the transferred Club was
removed from the current bearer’s list after Leave.
