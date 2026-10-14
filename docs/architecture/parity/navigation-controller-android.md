# Navigation and sheets controller (Android)

`SessionViewModel` delegates `navigate`, `openDetail`, `closeDetail`, `selectBadge`, `showSheet`, the sheet dismissals, `closeAllSheets`, `abandonMutationForSheet`, `clearAcceptedClubFeedback` and the settings-return club id to `app/NavigationController`. `reportSafetyConcern`, `submitSafetyReport` and `clearSafetyReportError` live in `app/SafetyReportController` (host: `SafetyReportHost`, which `NavigationHost` extends so the ViewModel reuses one host object).

- Moved verbatim with the same private member names. The ViewModel keeps one-line delegates, so the public API and the single `BookclubUiState` flow are unchanged.
- Loads that belong to other features (badges, club, shared reading, invitations, reactions, hydrate), the queued-invitation presenter, book-picker abandonment, the auth-screen generation, password-reset flag, search jobs and generations, the club book search gate and the invitation handoff set reach the controller through `NavigationHost`.
- `showSheet`, `openDetail`, `closeAllSheets` delegates, the `authorSearchJob` and `settingsReturnClubId` properties gained explicit types to break Kotlin type-inference cycles. No behavior effect.
- verify_split against `HEAD` (`--ignore-visibility`): 1 removed (the retyped `authorSearchJob` property); added lines are only constructor, delegate and wiring declarations.
