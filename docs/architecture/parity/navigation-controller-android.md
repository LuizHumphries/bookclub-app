# Navigation and sheets controller (Android)

`SessionViewModel` delegates `navigate`, `openDetail`, `closeDetail`, `selectBadge`, `showSheet`, the sheet dismissals, `closeAllSheets`, `abandonMutationForSheet`, `clearAcceptedClubFeedback` and the settings-return club id to `app/NavigationController`. `reportSafetyConcern`, `submitSafetyReport` and `clearSafetyReportError` live in `app/SafetyReportController` (host: `SafetyReportHost`, which `NavigationHost` extends so the ViewModel reuses one host object).

- Moved verbatim with the same private member names. The ViewModel keeps one-line delegates, so the public API and the single `BookclubUiState` flow are unchanged.
- Loads that belong to other features (badges, club, shared reading, invitations, reactions, hydrate), the queued-invitation presenter, book-picker abandonment, the auth-screen generation, password-reset flag, search jobs and generations, the club book search gate and the invitation handoff set reach the controller through `NavigationHost`.
- `showSheet`, `openDetail`, `closeAllSheets` delegates, the `authorSearchJob` and `settingsReturnClubId` properties gained explicit types to break Kotlin type-inference cycles. No behavior effect.
- verify_split against `HEAD` (`--ignore-visibility`): 1 removed (the retyped `authorSearchJob` property); added lines are only constructor, delegate and wiring declarations.

## Session lifecycle and links (Android)

`SessionViewModel` also delegates the session lifecycle to types in `app/`. Bodies moved verbatim; the ViewModel keeps one-line delegates and the `AccountHost` wiring.

| Type | Owns |
| --- | --- |
| `AuthSessionLifecycle` | `restoreSession`, `signOut`, `invalidateSession`, `applyAuthResult`, `installAuthenticatedUser`; reaches feature loads and resets through `AuthSessionHost` |
| `SessionSignOutReset` | the per-feature cancel and generation-clear block that ran on `AuthResult.SignedOut` (composition-root collaborator, not a controller) |
| `AppLinkCoordinator` | `handleIntent`, `openInvitation`, `presentQueuedInvitationIfPossible`, `openPush`; reaches account and navigation through `AppLinkHost` |
| `AppLinkState` | pending push, pending and queued invitation tokens, authentication hand-offs (plain shared state) |
| `PushController.acknowledgeChangelog` | moved next to the other engagement and changelog logic |

Reordering note: on sign-out the feature reset now runs as one block before the queued-token, hand-off and mutation-intent clears; those are synchronous and unobservable between each other.
