# Better-interface audit

## Scope and coverage

Scope: the signed-in iOS Home, Account, Club detail, shared page/theme/tab primitives, and their
Android parity implementations. Evidence included SwiftUI and Compose source, the checked-in design
system, the product screen matrix, and deterministic Home/Account/Club baselines in English light,
Portuguese dark, and the existing large-text cases. The approved Badges direction is a future
contract, not an implemented screen.

Stack and conventions: SwiftUI with `BookclubTheme.swift` as the iOS runtime mirror of the
canonical `design-system/design-tokens.json` visual-token contract;
Jetpack Compose/Material with `Theme.kt` as the Android mirror; Fraunces plus Plus Jakarta Sans;
opaque semantic surfaces; native navigation. Project guidance inspected: root `AGENTS.md`,
`CONTEXT.md`, both platform `AGENTS.md` files, `docs/product/README.md`,
`docs/product/screen-matrix.md`, `docs/product/visual-baselines.md`, and the files under
`design-system/` relevant to foundations, components, and platform parity.

Boundary: authentication, Library, Search, API behavior, persistence, and actual gamification logic
were not changed or redesigned. They were inspected only where a shared token or navigation contract
affected this scope.

| Domain | Evidence inspected | Result |
| --- | --- | --- |
| Accessibility | Touch-target tokens, semantics in shared components, Dynamic Type/TalkBack adaptations, parity-golden matrices | 1 finding |
| Layout | Page scaffolds, Home composition, Account sheets, current and generated baselines | 2 findings |
| Writing | `BookclubCopy`, screen matrix, current Home/Account/Club labels, proposed badge copy | Clear |
| Typography | Type scale, Home name overflow on both platforms, section hierarchy | 1 finding |
| Colors | Light/dark semantic ramps, card rules, exact WCAG calculations for eight core pairs | Clear |
| UI | Theme token ownership, page-pattern API, status-badge component, generated asset set | 2 findings |

## Findings

| Severity | Domain | Location | Before | After | Why |
| --- | --- | --- | --- | --- | --- |
| MEDIUM | Layout | `app-ios/Bookclub/BookclubTheme.swift:2158`; `app-ios/Bookclub/HomeView.swift:81`; `app-android/app/src/main/java/com/bookclub/app/ui/components/BookclubComponents.kt:678`; `app-android/app/src/main/java/com/bookclub/app/ui/ReadingScreens.kt:114` | Both generic page scaffolds impose `stackMd` (24) between every direct child, so independent Home blocks inherit form/card rhythm even though the system says page blocks use 40. | Make the scaffold spacing-neutral or give it explicit `PageFlow` (40) and `FormFlow` (24) composition; migrate Home/Account/Club call sites deliberately. | One generic gap conflates page hierarchy with form hierarchy, flattening scan order and guaranteeing future spacing drift. |
| MEDIUM | UI | `design-system/foundations.md:149`; `app-ios/Bookclub/BookclubTheme.swift:214`; `app-ios/Bookclub/AccountTabView.swift:103`; `app-ios/Bookclub/AccountTabView.swift:118`; `app-android/app/src/main/java/com/bookclub/app/ui/theme/Theme.kt:233` | The mirror defines `tight-gap` 2 and `stack-xs` 10, Android exposes both, but iOS omits them and Account uses raw 4/2 literals. | Add the missing named iOS tokens, replace feature-level literals, and enforce the “no visible literal outside theme” rule on both platforms. | The token contract currently differs by platform and cannot be mechanically verified; near-match literals are exactly the spacing failure the system is intended to prevent. |
| MEDIUM | Layout | `app-ios/Bookclub/AccountTabView.swift:389`; `app-ios/Bookclub/AccountTabView.swift:406`; `design-system/components.md:383` | The medium Change Password sheet inserts a flexible `Spacer`, manufacturing empty height between its explanation/result and actions. Android keeps the same content adjacent. | Remove the flexible spacer and let the sheet remain content-driven with `stackMd` between content and its full-width action group. | The current iOS layout violates the documented sheet rule, weakens cause/action proximity, and creates avoidable parity drift. |
| MEDIUM | Typography | `app-ios/Bookclub/HomeView.swift:145`; `app-android/app/src/main/java/com/bookclub/app/ui/ReadingScreens.kt:125` | iOS can shrink a two-line personal name to 70%; Android truncates the same name with ellipsis. | Define one cross-platform identity-title rule: standard `display-lg` up to two lines; accessibility composition uses scaled `headline-lg` and allows all required lines, without ellipsis or sub-role shrinking. | A reader's own name is the Home masthead. Hiding or materially shrinking it is both a parity defect and a hierarchy failure. |
| MEDIUM | Accessibility | `app-ios/BookclubTests/ParityGoldenTests.swift:251`; `app-ios/BookclubTests/ParityGoldenTests.swift:596`; `app-android/app/src/screenshotTest/kotlin/com/bookclub/app/ParityScreenshotPreviews.kt:402`; `app-android/app/src/screenshotTest/kotlin/com/bookclub/app/ParityScreenshotPreviews.kt:458` | Home and Account deterministic fixtures cover standard text only; their long-name, long-email, four-stat, and settings-value adaptations are not protected at accessibility sizes. | Add paired iOS/Android long-content fixtures for Home and Account at `accessibility2` / `fontScale >= 1.5`, and include Badges when implemented. | The most layout-sensitive core screens can regress without a failing visual check even though the repository already has the right golden infrastructure. |
| LOW | UI | `app-ios/Bookclub/BookclubTheme.swift:2140`; `app-ios/Bookclub/HomeView.swift:37`; `app-ios/Bookclub/AccountTabView.swift:24`; `app-android/app/src/main/java/com/bookclub/app/ui/components/BookclubComponents.kt:659` | Page decoration is a Boolean auth-pattern switch; signed-in screens opt out, so a new background would otherwise be inserted ad hoc per screen. | Add semantic `PageBackdrop` modes (`none`, `home`, `clubDetail`, `literary`, `achievements`) with top extent, fade, opacity, theme asset, hit-testing, and accessibility behavior owned by the theme. | Named decorative layers allow restrained modern art without turning contrast, cropping, and per-screen placement into vibes or collapsing distinct approved scenes into one generic asset. |

## Verification

Passed:

- Inspected current iOS Home open/closed, Account Portuguese dark, and Shared Reading selected/manager
  baselines plus their Android parity renders.
- Traced the same screen responsibilities through `HomeView`, `AccountTabView`, `ClubDetailView`,
  `AppShellView`, the Compose counterparts, and `docs/product/screen-matrix.md`.
- Calculated the eight core foreground/background contrast pairs in sRGB. Results range from 6.53:1
  to 16.26:1 in light mode and 8.29:1 to 14.32:1 in dark mode.
- Confirmed the approved direction contains eight standalone screen PNGs and eight shared backdrop
  masters under `assets/illustration/`; every asset is a valid RGB PNG and each backdrop is
  approximately 9:19.5.
- Confirmed no iOS or Android runtime source was changed by this proposal.

Not verified:

- Generated concepts were not rendered by SwiftUI or Compose, so their apparent pixel spacing is not
  implementation evidence.
- VoiceOver, TalkBack, Dynamic Type, font scaling, hit targets, scroll reachability, and platform
  material fallbacks remain to be verified after implementation.
- Background contrast must be re-measured after the chosen asset is composited in the live app.
- Platform build and screenshot suites were not run because this package changes documentation and
  image artifacts only.

## Verdict

**Approved direction.** No HIGH issue was found. The MEDIUM and LOW findings above remain
implementation work; this verdict approves the visual direction and documented scope, not an
unimplemented release or future Badges feature.
