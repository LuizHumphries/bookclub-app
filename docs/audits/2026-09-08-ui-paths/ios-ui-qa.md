# iOS live UI QA — 2026-09-08

Environment: Staging `Bookclub` scheme, `Staging` configuration, iPhone 17 Pro simulator (iOS 26.5), bundle `com.bookclub.app.staging`.

All test actions below were performed through the rendered iOS UI. No API calls were used to create or mutate test data. Existing simulator data was treated as read-only.

## Run data

- Disposable QA account: `luiz@aedit.com`, display name `QA UI 20260908`.
- Verification: Bookclub email opened in the user-provided mailbox UI and verified through the rendered `Verify my email` page. The verification token was not recorded.
- Password: intentionally not recorded.
- Existing signed-in state before QA: pre-existing user and club; no mutations or deletions performed against them.
- The initial two-account pass used the disposable accounts
  `luiz@aedit.com` and `gustavo.frota@oowlish.com`; both were deleted after
  the member, transfer, and destructive-account checks.

## Follow-up pass

- Disposable QA account: `gustavo.frota@oowlish.com`; password and all
  verification material intentionally not recorded.
- Follow-up account was recreated through the rendered signup and mailbox
  verification flow. The traversal used only the rendered iOS UI and the
  mailbox UI for verification.
- Additional disposable clubs used for shared-reading controls:
  `QA Schedule Club` and `QA Shared Controls`.
- Follow-up state: `gustavo.frota@oowlish.com` was recreated for the second
  pass. `QA Schedule Club`, `QA Shared Controls`, and the later `QA Poll Club`
  were deleted through the rendered UI; the Clubs tab showed `Nenhum clube
  ainda`. The final account deletion then succeeded through the rendered UI,
  and the simulator returned to the signed-out landing (`Leia junto.` with
  `Criar conta` and `Entrar`). The replacement password submission and sign-in
  were completed through a user-assisted reset handoff; no password or reset
  material was recorded.

## Evidence log

- Build/run: PASS — Staging build succeeded and launched on the selected simulator.
- Signed-out landing: PASS — landing rendered in Portuguese with Create account, Log in, legal links, and support.
- Signup: PASS — invalid password state was shown and corrected; valid form submitted to email-instructions view.
- Verification email: PASS — resend showed cooldown and neutral confirmation; mailbox delivered email; browser page reported `Email verified`.
- Sign-in: PASS — new account entered the shell with empty-library Home state.
- Shared-reading manager controls: PASS — `QA Shared Controls` was created in
  `Leitura compartilhada` mode, two books were added through the rendered
  picker, and the manager exposed `Escolher manualmente`, `Sortear um livro`,
  and `Iniciar votação` once two eligible books existed.
- Shared-reading manual selection: PASS — the manual picker listed both books;
  selecting `The Hobbit` opened the duration sheet with 14, 30, and 60-day
  choices plus `Começar agora` and `Agendar` tabs. The sheet was dismissed
  without creating a round.
- Shared-reading random selection: PASS — `Uma dose de sorte literária`
  rendered a selected book with `Escolher este livro` and `Sortear novamente`;
  `Sortear novamente` returned another selection, and `Escolher este livro`
  committed `Clean Code` as the selected round book.
- Shared-reading poll and vote: PASS — the poll setup listed both books,
  `Abrir votação` created an open poll, selecting `Clean Code` rendered
  `1 voto` and `Seu voto`, changing the vote to `The Hobbit` saved the new
  choice, and the owner menu's `Cancelar votação` returned to manager
  selection.
- Shared-reading scheduling: PASS for create/edit/cancel — a manual selection
  was scheduled for a future date, edited to a later date, and cancelled;
  the club returned to `Nenhuma rodada agendada`. The scheduled round's
  enabled `Começar agora` action then returned the English error `The Shared
  Reading Round deadline has not passed.` and remained scheduled; this is
  recorded as a FAIL in the matrix below.
- Invite revoke: PASS — a one-use invite was created and revoked through the
  rendered UI; the invite row became `Revogado` and showed `Este convite não
  funciona mais.`. No invite token was recorded.
- Safety report: PASS — a report for the QA-owned club was submitted with the
  `Outro motivo` choice and disposable QA-only explanation; the rendered
  `Denúncia enviada` confirmation appeared. No real person or report reference
  was involved.
- Free-choice ClubBook management: PASS — in `QA Shared Controls`, the owner
  archived `Clean Code`, made it available again, and deleted the ClubBook.
  The delete confirmation explicitly stated that the personal book,
  ReadingRecord, pages, notes, ratings, and personal status remain; the club
  returned with only `The Hobbit`.
- Free-choice ClubReading withdrawal: PASS — started `The Hobbit` from its
  existing personal reading (page 10/287) and added `QA withdraw note`. The
  vault exposed `Retirar a leitura do clube`; its confirmation explained that
  Club progress becomes `Retirado` while the personal book, ReadingRecord,
  page, note, rating, and status remain. After confirmation the club row read
  `Retirado`, the withdrawal action disappeared, and the vault still showed
  3%, page 10/287, and the saved note.
- Password recovery: PASS — signed out, opened `Esqueci a senha`, submitted
  the verified QA email, and received the privacy-preserving confirmation
  (`Se existir conta para este endereço, o link de redefinição está a
  caminho.`). Gmail delivered `Reset your Bookclub password`; its secure link
  opened the rendered `Choose a new password` form. No reset token was
  recorded.
- Password reset submission and new-password sign-in: PASS (user-assisted) —
  the replacement password was submitted through the rendered reset form and
  the account signed in successfully. The credential was not recorded.

## Domain path matrix

Coverage count after the follow-up pass: **53 paths — 51 PASS, 1 FAIL, and 1
BLOCKED**. The remaining blocked item is the older leave-after-transfer gap;
the scheduled `Começar agora` behavior is recorded as a confirmed FAIL.

| Path | Status | Evidence / blocker |
| --- | --- | --- |
| Personal book add/search | PASS | Searched `Clean Code`; added a result to the personal library and opened its detail view. |
| Personal reading start/progress | PASS | Start-reading sheet opened; `+10` saved as `Lendo`, 2%, page 10/431. |
| Personal reading pause | PASS | Paused the active reading through its rendered action and verified the paused state. |
| Personal reading resume | PASS | Resumed the paused reading and verified the active state. |
| Personal reading completion | PASS | Completed the active reading and verified the completed card/history state. |
| Personal reading abandon | PASS | Abandoned a reading through the rendered confirmation and verified the abandoned state. |
| Personal reread | PASS | A fresh traversal created a new `Lendo` record after reread and retained the completed history row. |
| Personal reading reset/history deletion | PASS | Started a new reading after the terminal state and deleted the old history row through confirmation UI. |
| Personal lower/equal page persistence | PASS | Reopened the progress editor at page 10, lowered it to page 0, saved, reopened the editor, saved the unchanged page 0 value again, and verified page 0 persisted. |
| Personal note add | PASS | Added `QA note 2026-09-08`; the note rendered with its delete control. |
| Personal note delete confirmation | PASS | Tapped delete, saw the destructive confirmation copy, confirmed `Excluir anotação`, and saw `Anotação excluída`; the note disappeared. |
| Personal rating | PASS | Selected 3/5 and saw the saved state. |
| Club creation | PASS | Created a disposable club and reopened its detail view. |
| Invite creation and member join | PASS | Created a one-use invite and joined it from a separate disposable account by pasting the invite token through the rendered join sheet; the club reopened with `2 integrantes`. |
| Club member rejoin | PASS | After removal, the invitee rejoined through a fresh invite. |
| Club book add | PASS | Added `Clean Code`; club detail showed author, verdict, vault, note, rating, and personal progress. |
| ClubBook archive | PASS | Archived `Clean Code` in the follow-up Free Choice club and saw `Arquivado`. |
| ClubBook unarchive | PASS | Made the archived book available again and saw the available state. |
| ClubBook delete | PASS | Deleted the ClubBook after confirmation; the copy preserved personal reading data and the club returned with only `The Hobbit`. |
| Club member promote | PASS | Promoted the invitee and saw `Admin`. |
| Club member demote | PASS | Demoted the member and saw `Integrante`. |
| Club member block/unblock | PASS | Blocked and unblocked the member through confirmation UI and saw the corresponding row states. |
| Club member remove | PASS | Removed the member through confirmation UI and verified the member row disappeared. |
| Shared reading manual selection and round lifecycle | PASS | With two eligible books, manual selection opened the 14/30/60-day duration sheet. A 30-day round was started, extended by 7 days, completed, reopened, and completed again; history showed completion. |
| Shared reading random draw selection | PASS | `Uma dose de sorte literária` rendered a selected book with `Sortear novamente` and `Escolher este livro`. |
| Shared reading random draw again | PASS | `Sortear novamente` returned another selection in the rendered random-draw sheet. |
| Shared reading random draw commit | PASS | `Escolher este livro` committed `Clean Code` and opened the selected shared-reading round. |
| Shared reading poll setup | PASS | Poll setup listed both eligible books and `Abrir votação` created an open poll. |
| Shared reading poll vote | PASS | Selecting `The Hobbit` rendered `1 voto` and `Seu voto`. |
| Shared reading poll change vote | PASS | Changed the existing vote from `Clean Code` to `The Hobbit`; the new count and `Voto salvo` appeared. |
| Shared reading poll cancellation | PASS | The owner menu's `Cancelar votação` returned to manager selection. |
| Shared reading schedule create | PASS | Manual selection was scheduled for a future date and the club showed `Começa em breve`. |
| Shared reading schedule edit | PASS | `Editar agenda` changed the scheduled date and the updated deadline rendered. |
| Shared reading schedule start now | FAIL | The enabled action on a future scheduled round returned `The Shared Reading Round deadline has not passed.` and left the round scheduled. |
| Shared reading schedule cancellation | PASS | `Cancelar rodada` returned to `Nenhuma rodada agendada`. |
| Shared reading finalization guard/completion | PASS | Early finalization showed the guard requiring every remaining ClubReading to be Read or Abandoned; after completion, finalization moved the round to history. |
| Club close | PASS | Closed the disposable club and saw the read-only explanation. |
| Club reopen | PASS | Reopened the closed club and saw `Aberto`. |
| Club ownership transfer | PASS | Selected the invitee, expanded the confirmation sheet to expose `Confirmar transferência`, and completed the transfer; the former owner became `Admin` and the invitee became `Dono`. |
| Club leave after transfer | BLOCKED | After a fresh route open and fresh sign-in as the former owner/Admin, the club actions menu omitted `Sair do clube` even though the transfer confirmation stated the former owner could leave. No leave mutation was sent. |
| Account display-name edit | PASS | Edited the display name and saw the updated name in Account and Club surfaces. |
| Account language/theme/icon preferences | PASS | Switched language, light/dark theme, and app icon. |
| Account badges | PASS | Opened badges and saw the achieved badge. |
| Account legal/support links | PASS | Exercised legal/support links; unavailable legal content rendered the expected neutral message. |
| Account auth restore | PASS | Signed out and signed back into both disposable accounts; the owner account restored its library and club membership, and the invitee account restored the joined club. |
| ClubReading withdrawal and personal-data preservation | PASS | Started a Free Choice ClubReading from an existing personal reading, saved page 10 and a note, withdrew it in the ClubBook vault, and verified the Club row became `Retirado` while personal progress and note remained. |
| Forgot password and reset email | PASS | The signed-out recovery form accepted the QA email, showed the generic response, Gmail delivered the reset email, and the one-hour link opened the new-password form. |
| Password reset submission/new-password login | PASS | Completed through a user-assisted credential handoff; the replacement password and reset material were not recorded. |
| Invite revoke | PASS | Revoked an outstanding one-use invite; the row became `Revogado` and the invite showed `Este convite não funciona mais.`. |
| Safety report | PASS | Submitted a QA-owned club report with `Outro motivo` and disposable QA-only explanation; `Denúncia enviada` appeared. |
| Account deletion wrong-password guard | PASS | The account deletion sheet rejected a wrong current password with `Essa senha não confere.`. |
| Account deletion and post-delete login rejection | PASS | Disposable accounts deleted successfully with the correct password and subsequent login attempts returned `Esse e-mail e senha não conferem.`. The owner guard showed `Você ainda é dono de um clube...` until the disposable club was deleted. No pre-existing account was touched. |
| Final follow-up account deletion | PASS | `QA Schedule Club`, `QA Shared Controls`, and `QA Poll Club` were deleted, Clubs showed `Nenhum clube ainda`, and the user-assisted final deletion returned the simulator to the signed-out `Leia junto.` landing. |

## Findings

One product defect was confirmed in the covered paths: the scheduled-round
`Começar agora` action is enabled for a future round but the server rejects it
with a deadline error, as recorded below. The missing leave action after
ownership transfer remains a separate older gap. The first reread tap in the
earlier traversal did not visibly update within the observation window; a
fresh reproduction immediately created a new `Lendo` record at 0% and
preserved the completed history row, so the path is recorded as PASS with a
timing-sensitive observation.

Reproducible scheduled-round start failure:

1. Create a shared-reading round with a future start/deadline.
2. Open the round actions while the round remains scheduled.
3. Tap the enabled `Começar agora` action.

Expected: the scheduled round starts immediately. Actual: the rendered UI
shows `The Shared Reading Round deadline has not passed.` and the round
remains scheduled. The button is offered before the scheduled start while the
operation is documented for due rounds; the exact backend condition was not
independently verified, so this is recorded as FAIL based on the rendered
reproduction.

Reproducible Leave gap after ownership transfer:

1. In a two-member open club, open the owner actions and choose ownership
   transfer.
2. Select the active member, expand the confirmation sheet, and confirm the
   transfer.
3. Verify that the former owner is now `Admin` and the invitee is `Dono`.
4. As the former owner, open the club actions from a fresh route and again
   after a fresh sign-in.
5. Inspect the actions menu.

Expected: `Sair do clube` is available, as stated by the transfer
confirmation. Actual: the former owner's menu omits `Sair do clube` in both
fresh states, so no leave mutation was sent. The source cause is unconfirmed.

During the first picker traversal, a search result did not appear until the
query was committed with Return. Pressing Return loaded the result and the
same picker then supported adding the second book. This was a resolved tester
interaction requirement, not a product defect.

The follow-up run added two eligible books to a fresh shared-reading club and
covered the previously unavailable manager controls. Random selection was
rerun and committed as `Clean Code`; the poll opened with both books, accepted
an initial vote, accepted a changed vote, and was cancelled from the owner
actions menu. An outstanding invite was revoked and a QA-owned club report
was submitted with its confirmation copy.

The shared-reading finalization guard rendered a clear error when the round was still active: `Every remaining Club Reading must be Read or Abandoned before early finalization.` After completing the personal reading, the same finalization action succeeded and the round moved to history; this behavior matched the guard text.

The ownership-transfer confirmation initially showed only the upper part of
its long sheet at the half-height detent. Expanding/scrolling the sheet exposed
`Confirmar transferência`; the transfer then completed and the former owner
became `Admin` while the invitee became `Dono`. This was a recoverable sheet
interaction state, not evidence that the transfer action was missing.

Observation — extending an active shared round by seven days changed the schedule deadline
from October 8 to October 15, 2026. Immediately after returning to the club
detail, the card briefly showed the old October 8 deadline; opening the club
actions and returning to the detail refreshed it to October 15. This is a
transient stale-render observation; no severity is assigned here.

## Coverage gaps

Do not record bearer, auth-link, invitation, or password material.

- [shared-controls-manager.jpg](evidence/shared-controls-manager.jpg) —
  owner manager surface with two eligible books and all three selection
  controls enabled.
- [club-picker-clean-code-search.jpg](evidence/club-picker-clean-code-search.jpg) —
  rendered ClubBook picker search after the query was committed with Return.
- [deleted-account-login-rejection.jpg](evidence/deleted-account-login-rejection.jpg) —
  post-deletion login rejection for a disposable account.

Remaining items:

- `Club leave after transfer` remains BLOCKED: the former owner's fresh club
  actions menu omitted `Sair do clube`, despite the transfer confirmation
  promising it.
- `Start now` for a future scheduled round is FAIL, with the reproduced
  deadline error documented above; it is not an untested gap.
- Final follow-up account deletion is PASS: all QA clubs are deleted, and the
  user-assisted submission returned the simulator to the signed-out landing.
