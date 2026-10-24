# Age gate and minor defaults parity manifest (iOS <-> Android)

Phase 2.2 (iOS) and 2.3 (Android). Android ports this 1:1 with the same component names, props, testTags and copy keys. Age logic stays on
the server (API 2.1): the client renders `age` and never computes eligibility.

## UI components

| Type | File | Props |
| --- | --- | --- |
| `BirthDatePicker` | `Auth/Components/BirthDatePicker.swift` | `month: Int?`, `year: Int?`, `idPrefix` |
| `CreateAccountView.birthStep` | `Auth/CreateAccountView.swift` | `model.birthMonth`, `model.birthYear`, `model.completeBirthStep()` |
| `UnderAgeView` | `Auth/UnderAgeView.swift` | `onBackToStart` |
| `AgeConfirmationView` | `Age/AgeConfirmationView.swift` | `model: AgeConfirmationModel`, `onSignOut` |
| `AgeConfirmationModel` | `Age/AgeConfirmationModel.swift` | `birthMonth`, `birthYear`, `isSubmitting`, `errorCode`, `isUnderMinimum`, `canSubmit`, `submit()` |
| `AgeGateModifier` | `App/AppShellView+Age.swift` | `authService`, `onSignOut` |
| `AgeSignalProviding` / `DeclaredAgeRangeProvider` | `Age/AgeSignalProvider.swift` | `requestAdultSignal() -> AgeSignalResult?` |
| `AgeSignalCoordinator` | `Age/AgeSignalProvider.swift` | `shouldAsk(age:userID:)`, `run(authService:)` |
| `ProtectionsGroup` | `Account/Components/ProtectionsGroup.swift` | `settings: EngagementSettings` |

Behaviour:

- Sign-up opens on the birth-date step. Month and year wheels start on an empty "Select" row (no preselected age);
  Continue stays disabled until both are chosen. `signUp` sends `birthYear` and `birthMonth` only as a pair.
- 403 `AGE_UNDER_MINIMUM` on sign-up discards the form, password, terms acceptance and birth values and shows
  `UnderAgeView`; the single action returns to the landing screen.
- The shell shows a non-dismissible full-screen cover while `currentUser != nil` and `age.ageStatus == required`.
  Sign-in responses carry no `age`, so the shell calls `GET /v1/auth/me` when `age` is unknown.
- Declared Age Range (iOS 26+, `canImport(DeclaredAgeRange)` and `#available(iOS 26.0, *)`) asks only for the 18
  boundary, once per account per launch, only for `complete` + `18_plus` + `self_declared`. Posts
  `apple_declared_age_range` with `adult` or `minor`. Decline, error or unavailable posts nothing. Android uses the
  Play Age Signals API with source `google_play_age_signals`.
- Account shows a read-only Protections group (no controls): Quiet hours and Leaderboard, from the server defaults.

## Android mapping

| iOS | Android | Notes |
| --- | --- | --- |
| `AgeConfirmationView` | `AgeConfirmationScreen` (`feature/age`) | state in `AgeUiState`, logic in `AgeController` |
| `AgeLoadFailedView` | `AgeLoadFailedScreen` (`feature/age`) | |
| `AgeGateModifier` | `BookclubApp` gate branches | shown around `SignedInApp` |
| `AgeSignalProvider` | `AgeSignalProvider.kt`: `PlayAgeSignalsProvider`, `AgeSignalCoordinator` | Play Age Signals `age-signals:0.0.4`; `ageLower >= 18` -> adult, `ageUpper < 18` -> minor, otherwise nothing |
| `BirthDatePicker` | `BirthDatePicker` (Material `DropdownMenu` selects, see `design-system/platforms/android.md`) | |
| `UnderAgeView` | `UnderAgeScreen` | |
| `ProtectionsGroup` | `ProtectionsGroup` | |

## TestTags

`auth.create-account.birth-month`, `auth.create-account.birth-year`, `auth.create-account.birth-continue`,
`auth.under-age`, `auth.under-age.back`, `account.age-confirm`, `account.age-confirm.birth-month`,
`account.age-confirm.birth-year`, `account.age-confirm.submit`, `account.age-confirm.under-minimum`,
`account.age-load`, `account.age-load.loading`, `account.age-load.error`, `account.age-load.retry`, `account.age-load.sign-out`, `account.age-confirm.error`, `account.age-confirm.sign-out`, `account.protections`,
`account.protections.quiet-hours`, `account.protections.leaderboard`.

## Copy keys

| Key | EN | PT-BR |
| --- | --- | --- |
| `ageStepTitle` | When were you born? | Quando você nasceu? |
| `ageStepSubtitle` | Bookclub is for readers 16 and older. We only keep your birth month and year. | O Bookclub é para leitores a partir de 16 anos. Guardamos apenas o mês e o ano do seu nascimento. |
| `ageMonthLabel` | Month | Mês |
| `ageYearLabel` | Year | Ano |
| `ageSelectPlaceholder` | Select | Selecione |
| `ageContinueAction` | Continue | Continuar |
| `ageStepPrivacyNote` | We use this to set the right defaults for your account. We never show it to other readers. | Usamos isso para definir os padrões certos da sua conta. Nunca mostramos para outros leitores. |
| `ageUnderTitle` | Bookclub isn't available yet | O Bookclub ainda não está disponível |
| `ageUnderBody` | Bookclub is for readers 16 and older, so we can't create an account right now. We haven't kept anything you entered. We'd love to see you here when you're older. | O Bookclub é para leitores a partir de 16 anos, então não podemos criar uma conta agora. Não guardamos nada do que você informou. Vamos adorar te receber quando você tiver idade. |
| `ageUnderAction` | Back to start | Voltar ao início |
| `ageConfirmTitle` | Confirm your birth date | Confirme sua data de nascimento |
| `ageConfirmBody` | To keep using Bookclub we need your birth month and year. You can only set it once. | Para continuar usando o Bookclub precisamos do mês e do ano do seu nascimento. Você só pode informar uma vez. |
| `ageConfirmAction` | Confirm | Confirmar |
| `accountSectionProtections` | Protections | Proteções |
| `protectionsQuietHoursTitle` | Quiet hours | Horário de silêncio |
| `protectionsQuietHoursNote` | Notifications pause overnight. | As notificações pausam durante a noite. |
| `protectionsLeaderboardTitle` | Club leaderboard | Ranking do clube |
| `protectionsLeaderboardNote` | Whether you appear in club rankings. | Se você aparece nos rankings do clube. |
| `protectionsOnValue` | On | Ativado |
| `protectionsOffValue` | Off | Desativado |
| `protectionsVisibleValue` | Visible | Visível |
| `protectionsHiddenValue` | Hidden | Oculto |
| `apiErrorAgeRequired` | Confirm your birth date to continue. | Confirme sua data de nascimento para continuar. |
| `apiErrorAgeAlreadySet` | Your birth date is already set. | Sua data de nascimento já foi informada. |
| `apiErrorPurchaseBlocked` | Purchases aren't available for this account. | Compras não estão disponíveis para esta conta. |
## Model and transport

- `AccountAge`: `ageStatus` (`required`/`complete`), `ageBand` (`16_17`/`18_plus`/`unknown`), `ageAssurance`
  (`null`/`self_declared`/`store_signal_adult`/`store_signal_minor`/`kyc_verified`), `canPurchase`,
  `purchaseBlockReason`. `requiresBirthDate` = `ageStatus == required`.
- `GET /v1/auth/me` returns `{user, age, session}`. `PUT /v1/auth/age` (`setBirthMonth`, body `{birthYear, birthMonth}`)
  returns `{age}`; 403 `AGE_UNDER_MINIMUM`, 409 `AGE_ALREADY_SET`. `PUT /v1/auth/age-signal` (`recordAgeSignal`, body
  `{source, result}`) returns `{age}`; the signal is untrusted and can only tighten.
- Other mutations return 403 `AGE_REQUIRED` while age is required. Known codes: `AGE_REQUIRED`, `AGE_ALREADY_SET`,
  `AGE_UNDER_MINIMUM`, `PURCHASE_AGE_UNVERIFIED`, `PURCHASE_NOT_ADULT`, `PURCHASE_STORE_SIGNAL_MINOR` (Android
  registered them in `KnownValues`).
- `EngagementSettings` gains `leaderboardParticipationEnabled` (absent = true) and `quietHoursEnabled` (absent = false);
  the PATCH request never sends them.
- No purchase UI (billing is gated). The Declared Age Range entitlement (`com.apple.developer.declared-age-range`) is not
  added; the owner must enable the capability on the App ID before iOS 26 builds can receive signals.
- Maestro: `auth.signup-age-gate`, `account.age-confirm`, `helpers/birth-date.yaml` (both platforms).
  Fixture scenarios `under-16` and `age-required`.

## Failure and refresh behaviour

- While `age` is unknown (`GET /v1/auth/me` pending or failed) the shell stays blocked by `AgeLoadFailedView` (spinner while loading; after a failure a generic API error
  notice with `retryAction` and `signOutAction`, no new copy keys) until it loads. The shell is never reachable with an
  unknown age.
- After a successful birth-month confirmation (or `AGE_ALREADY_SET`), the shared engagement settings are reloaded so
  Protections and notification controls show the server-applied minor defaults.

```parity
ios: Features/Age
android: feature/age
AgeConfirmationView <-> AgeConfirmationScreen
AgeSignalProvider <-> AgeSignalProvider
AgeConfirmationModel <-> AgeController
```
