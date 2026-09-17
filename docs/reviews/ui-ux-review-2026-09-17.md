# Bookclub UI/UX Review — iOS & Android

Date: 2026-09-17 · Reviewer pass over native views (`app-ios/Bookclub/*.swift`,
`app-android/app/src/main/java/com/bookclub/app/ui/*.kt`).

## How to use this document

Each row is a **small, self-contained change**. Fix them one at a time. Every row has:
a **Change**, a **Reason**, the **Theory/decision** behind it, and a **Fix prompt** written for a
cheap model — literal, with token names, numbers, and file paths, no taste required.

All spacing/radius/color/motion values below are the repo's existing design tokens. Never hardcode a
raw number in a screen; use the token named. iOS mirrors live in
[`BookclubTheme.swift`](../../app-ios/Bookclub/BookclubTheme.swift); Android mirrors in
[`Theme.kt`](../../app-android/app/src/main/java/com/bookclub/app/ui/theme/Theme.kt); the contract is
[`design-tokens.json`](../../design-system/design-tokens.json).

Token quick reference used throughout:
`space` micro=4 · s1=8 · stackXs=10 · stackSm=12 · s2=16 · containerMargin=20 · s3=24 · s4=32 ·
s5=40 · s6=48 · `radius` small=8 · reactionMessage=12 · card=24 · input=32 · squircle=36 · pill=999 ·
`motion` pressScale=0.98 · pressDuration=120 · colorDuration=200 · completionDuration=600 ·
accent families: cobalt, sunset, amber, clay, lagoon, moss.

---

## Answers to the four evaluation questions

**a) Does the system design make sense?** Mostly yes. There is a real token contract, a shared
`BookclubEmptyState`/`BookclubCard`/`BookclubSectionHeader` component vocabulary, and iOS is a clean
authoritative source with Android mirroring it. That is the right spine. The weak parts are (1) a
**dual full golden suite** across both platforms that duplicates the same 90-ish screens and taxes
every visual change, and (2) an accent-color system that exists but is barely used, so the app looks
more monochrome than it is designed to be.

**b) Too bland / generic / bad UX?** The app is clean, not broken — but it is under-using its own
design system. Every empty state is the same glyph-in-a-rounded-square card; categories/genres are
not color-coded even though six accent families exist; celebration is wired for two moments (badge
award, personal book finish) and absent from every other peak (club finishes a shared read, invite
accepted, first reaction posted). That is what reads as "no life." See sections 1–3.

**c) Parity pictures bloating CI/repo?** Yes, materially. 177 committed PNGs (91 iOS at ~24 MB +
86 Android) with **1:1 identical slugs** across platforms, pixel-compared on every PR at a tight
threshold. This is the direct cause of the "redundant reviews every time" pain. See section 4.

**d) Good decisions to keep:** solid token architecture; iOS-authoritative model; genuinely good
copy in places ("Make room for a maybe", "Your next chapter is waiting"); the badge-award and
book-finish celebrations are well-choreographed and should be the template for the missing ones;
accessibility coverage (Dynamic Type, high-contrast, reduce-motion) is real and should not be lost.

---

## Section 1 — The reactions card (the specific complaint)

The `ClubReactionsCard` is a full-bleed 168pt artwork banner with a single "See all" pill, wrapped
in a navigation target on both platforms
([iOS `ClubVaultView.swift:436`](../../app-ios/Bookclub/ClubVaultView.swift),
component [`:1416`](../../app-ios/Bookclub/ClubVaultView.swift);
[Android `ClubScreens.kt:3170`](../../app-android/app/src/main/java/com/bookclub/app/ui/ClubScreens.kt),
component [`ClubReactionsCard.kt:42`](../../app-android/app/src/main/java/com/bookclub/app/ui/ClubReactionsCard.kt)).
It navigates as one unit, but the artwork depicts reaction-like content and the lone pill reads like
"the button," so users cannot tell the whole card is the tap target and that the depicted reactions
are not individually selectable.

### 1. Add a trailing chevron to the "See all" capsule
- **Change:** Append a leading-facing chevron glyph (`chevron.forward` / `Icons.AutoMirrored.Filled.KeyboardArrowRight`) inside the See-all pill, after the text, size 14pt, tinted `labelInk`, `space.micro`=4 gap.
- **Reason:** A chevron is the universal "this navigates" affordance. It disambiguates the pill from the artwork so the card reads as one link, not a picker.
- **Theory/decision:** Affordance clarity beats decoration. A chevron costs nothing and converts the pill from an ambiguous label into an unambiguous "open" control.
- **Fix prompt:** In `ClubVaultView.swift` `ClubReactionsCard` body (~line 1431) wrap the label `Text` and an SF Symbol `Image(systemName: "chevron.forward")` in an `HStack(spacing: BookclubSpace.micro)`; set the image `.font(.system(size: 14, weight: .semibold))` and `.foregroundStyle(BookclubClubReactionCardColor.labelInk)`. Mirror in `ClubReactionsCard.kt` `StaticClubReactionLabel` (~line 148): put the `Text` and `Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = BookclubClubReactionCardColor.labelInk, modifier = Modifier.size(14.dp))` in a `Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro), verticalAlignment = Alignment.CenterVertically)`. Do not change padding tokens.

### 2. Put the real reaction count in the capsule text
- **Change:** Change the label from static "See all reactions" to "See all · {count}" where `{count}` is the reaction total already available to the view; keep the copy key, add a count argument.
- **Reason:** A count turns a decorative banner into an informative summary link, and a number is a stronger, non-ambiguous "there is a list behind this" signal than artwork.
- **Theory/decision:** Emphasize the value (the number), not the label — value-first hierarchy. Also removes the temptation to read the artwork as the content.
- **Fix prompt:** Add copy entry `reactionsSeeAllCount` with EN "See all · {count}" / PT "Ver todas · {count}" in iOS `BookclubCopy` (`AppSettings.swift`) and the cross-platform catalog `fixtures/product/copy-catalog.json`. At the two call sites (`ClubVaultView.swift:436`, `ClubScreens.kt:3190`) pass the existing reaction count into the label instead of `reactionsSeeAll`. If no count is in scope, keep `reactionsSeeAll` and do only items 1, 3, 4.

### 3. Give the whole iOS card a pressed state
- **Change:** Add a pressed scale of `BookclubMotion.pressScale`=0.98 over `pressDuration`=120ms to the entire iOS reactions card when tapped.
- **Reason:** On iOS the card uses `NavigationLink` + `.buttonStyle(.plain)`, which gives **no** visual press feedback, so nothing confirms the whole surface is one button. Android already scales via `bookclubPress`.
- **Theory/decision:** The press animation is the cheapest way to prove "this entire card is the tap target." Parity with Android's existing behavior.
- **Fix prompt:** In `ClubVaultView.swift:438`, replace `.buttonStyle(.plain)` with a custom `ButtonStyle` that applies `.scaleEffect(configuration.isPressed ? BookclubMotion.pressScale : 1)` and `.animation(.easeOut(duration: BookclubMotion.pressDuration/1000), value: configuration.isPressed)`. If a shared pressable button style already exists in `BookclubTheme.swift`, use it instead of a new one.

### 4. Make the artwork read as a preview, not a selectable set
- **Change:** Replace the generic reaction-like artwork with either (a) a single soft illustration with no discrete tappable-looking chips, or (b) up to 3 real recent-reaction avatars overlapped by -12pt with a "+N" trailing chip, rendered `accessibilityHidden`/decorative and at 0.9 opacity so they read as subordinate preview, not controls.
- **Reason:** The current art shows what look like individual reactions; overlapping avatars or a unified illustration signals "sample of what's inside" instead of "pick one."
- **Theory/decision:** Overlapped/clipped elements read as a summary; evenly spaced full elements read as a grid of choices. Choosing overlap removes the false affordance while keeping it "tasteful and beautiful."
- **Fix prompt:** Prefer (b) only if recent-reaction data is already loaded for this view; otherwise do (a). For (a): confirm `assets/illustration/` (or the `ClubReactionsCard` master) contains no evenly-spaced discrete emoji chips; if it does, request a replacement master that is one cohesive scene. For (b): in both `ClubReactionsCard` components add an `HStack`/`Row` of ≤3 avatar `Image`s each 40pt, `.zIndex` decreasing, offset by `-12` each, followed by a pill "+{remaining}" using `BookclubRadius.pill`; wrap all in `.accessibilityHidden(true)` and set opacity `0.9`. Keep the See-all pill from items 1–2.

### 5. Reduce card height so it reads as a banner link, not a content panel
- **Change:** Lower `BookclubClubReactionCardMetric.minimumHeight` from 168 to 120 (both platforms via the token).
- **Reason:** 168pt is content-panel scale; it invites reading the interior as browseable. 120pt reads as a navigational banner/row.
- **Theory/decision:** Height signals role. Shorter = "entry point"; taller = "here is the content."
- **Fix prompt:** In `design-tokens.json` set `components.clubReactionCard.minimumHeight` (or the matching key) to 120. Update the iOS mirror `BookclubClubReactionCardMetric.minimumHeight` (`BookclubTheme.swift:414`) and the Android `BookclubClubReactionCardMetric.minimumHeight` to `120.dp`. Re-record affected goldens after (see section 4). Do not touch `labelInset`, `labelMinimumHeight`, or shadow tokens.

---

## Section 2 — Add life without adding clutter

### 6. Give empty states a real illustration slot, not just an SF Symbol glyph
- **Change:** Add an optional illustration image slot to `BookclubEmptyState` that, when provided, renders a 160×160pt illustration above the headline instead of the 48pt glyph chip.
- **Reason:** Every empty state today is the same 48×48 glyph-in-rounded-square (`BookclubTheme.swift:3047`). Identical shape everywhere is the main source of "generic/no life."
- **Theory/decision:** Empty states are the app's first impression per screen; an illustration turns a dead end into a moment. Keep the glyph as the default so unfilled states don't regress.
- **Fix prompt:** In `BookclubEmptyState` (`BookclubTheme.swift:3047` and Android `components/BookclubComponents.kt` mirror) add an optional `illustration` parameter (iOS `Image?`, Android `@DrawableRes Int?`, default null). When non-null, render it at 160×160pt centered, `space.s3`=24 below it to the headline; when null, keep the current 48pt glyph path unchanged. No call sites change until a real asset exists.

### 7. Give the Library empty state an illustration (first candidate)
- **Change:** Use the new illustration slot from item 6 on the Library empty state.
- **Reason:** Library is the app's home base for a reader with no books; it deserves warmth. Copy is already good ("Every book you add lands here...").
- **Theory/decision:** Start illustrations where the payoff is highest (most-seen empty state) before spending art budget elsewhere.
- **Fix prompt:** Add a `library-empty` master under `assets/illustration/`, run the documented `assets/scripts/build-app-assets.swift` to emit both platforms, then pass it to `BookclubEmptyState` at `LibraryView.swift:89` and the Android Library empty. Do not hand-edit generated copies.

### 8. Fix the Clubs-tab empty state missing its CTA
- **Change:** Add a "Create" (or "Enter code") primary button to the Clubs-tab empty state.
- **Reason:** `ClubsView.swift:2897` passes `EmptyView()` as the actions slot, so the Clubs tab dead-ends with no action — while the identical Home club empty (`HomeView.swift:338`) has a Create button. Inconsistent and a dead end.
- **Theory/decision:** Every empty state must offer the one action that resolves it (turn empty into an opportunity). Match the Home behavior for consistency.
- **Fix prompt:** In `ClubsView.swift:2897`, replace the `EmptyView()` actions argument with the same primary Create action used at `HomeView.swift:338` (reuse its button + copy key). Mirror on Android's Clubs empty state. Use the existing primary `BookclubButton`; no new styles.

### 9. Give the bare Reactions page-filter empty state the standard card
- **Change:** Wrap `ReactionsExactPageEmpty` (`ReactionsFeature.swift:2622`) in the standard `BookclubEmptyState` card (glyph + headline + body) instead of bare `Text` + text link.
- **Reason:** It is the only empty state that is bare text with no card/glyph — visually inconsistent with the rest of the app.
- **Theory/decision:** One empty-state pattern across the app; exceptions read as unfinished.
- **Fix prompt:** In `ReactionsFeature.swift:2622` replace the bare `Text`/link layout with `BookclubEmptyState(glyph:..., title:..., body:..., actions: { <the existing text link> })`, reusing the existing copy strings. Mirror on Android at `ReactionsScreen.kt`.

### 10. Celebrate when a club finishes a shared read
- **Change:** Show the existing completion burst + a short recap card when a shared read completes for the club, not just a "Finished {date}" string.
- **Reason:** A club finishing a book together is the single biggest social peak in the product, and today it "silently updates state" (`SharedReadingView.swift:427`). Personal finish already celebrates (`UserBookView.swift:1218`) — the club version is missing.
- **Theory/decision:** Peak-End rule: design the peak. Reuse the proven `BookclubCompletionBurst` so it feels native and costs little.
- **Fix prompt:** In `SharedReadingView.swift` where the shared read transitions to finished (~`:427`/`:460`), trigger `BookclubCompletionBurst` (as used in `UserBookView.swift:1218`) once per transition, above a recap card showing club name + book title + finish date. Guard with the same reduce-motion behavior as the existing burst. Mirror on Android `SharedReadingScreen.kt`.

### 11. Add a lightweight confirmation when a club invite is accepted
- **Change:** On accepting/joining via invite, show a brief success toast + a one-time scale-in of the newly joined club card.
- **Reason:** Joining a club currently only swaps a status label (`ClubInvitationsView.swift`), so the most important onboarding action feels like nothing happened.
- **Theory/decision:** First-join is a new-user peak; a small reward builds trust and confirms success without a modal.
- **Fix prompt:** In the invite-accept success path (`ClubInvitationsView.swift`), show the existing toast component with copy "You're in — welcome to {club}", and apply a `scaleEffect` from 0.96→1 over `completionDuration`=600ms to the destination club card on first appearance. Respect reduce-motion (skip the scale, keep final state). Mirror on Android.

### 12. Reward the first reaction posted
- **Change:** Replace the plain "Saved" toast for the user's *first* reaction on a book with a slightly celebratory toast + a one-shot sparkle on the submit control.
- **Reason:** Posting a reaction is the core social action; "Saved" (`ReactionsFeature.swift:982`) treats a milestone like a form submit.
- **Theory/decision:** Celebrate small wins the first time; keep subsequent posts quiet to avoid fatigue.
- **Fix prompt:** In the reaction-post success handler (`ReactionsFeature.swift:982`), branch on "is this the user's first reaction for this book" (data already tracked or derivable from the feed): if first, show copy "First reaction posted 🎉" and a single sparkle animation on the submit button using the existing sparkle asset from the badge flow; otherwise keep the "Saved" toast. Mirror on Android.

### 13. Add an end-of-book stats summary to the finish card
- **Change:** On the personal book-finish celebration, add a compact stat row: pages read, days taken, and (if available) reading streak.
- **Reason:** The finish card only asks "What did you think?" (`AppSettings.swift:2922`). A stat recap makes completion feel earned and gives a shareable/rewarding "end."
- **Theory/decision:** Peak-End: the end impression should affirm progress. Numbers in monospace read as achievement.
- **Fix prompt:** In `UserBookView.swift` finish card (~`:465`), add a horizontal 3-up stat row below the title using the existing metric/typography tokens (monospace number style if defined, else `headlineMedium`): "Pages {n}", "Days {n}", "Streak {n}". Pull values from the book's reading records; hide any stat with no data. Mirror on Android `FeatureComponents.kt` completion path (~`:803`).

### 14. Warm up the two dry empty-state strings
- **Change:** Rewrite `badgesEmptyBody` and the reactions-empty body to match the warmer voice used elsewhere.
- **Reason:** "There are no badges to explore right now. Check back later." and "Shared reactions from this ClubBook will appear here." are flat, and the second leaks the internal term "ClubBook." Other copy ("Make room for a maybe") proves the voice exists.
- **Theory/decision:** One consistent voice; never leak internal domain terms to teens.
- **Fix prompt:** In `AppSettings.swift` and `fixtures/product/copy-catalog.json`: set `badgesEmptyBody` EN to "Your first badge is one book away. Keep reading." / PT equivalent; set the reactions-empty body (`:3861`) EN to "Reactions from this book will show up here." / PT equivalent (remove "ClubBook"). Keep string lengths within existing layout; do not change keys.

### 15. Color-code genre/category chips using the existing accent families
- **Change:** Tint the Library genre filter chips with the six accent families (cobalt, sunset, amber, clay, lagoon, moss) at their container opacities, one stable color per genre.
- **Reason:** Six accent families exist (`BookclubTheme.swift:155`) but categories are plain chips (`LibraryView.swift`); the app looks more monochrome than it's designed to be.
- **Theory/decision:** Color-coded categories create scanning rhythm and visual variety cheaply, using tokens already approved (no new palette, no purple).
- **Fix prompt:** Add a deterministic genre→accent map (hash genre name into the 6 families) in one helper. In the Library genre chip renderer (`LibraryView.swift`), set each chip background to `accent.container` at `opacity.primaryTint16`=0.16 and text to the accent's on-color. Keep selected-state contrast per existing chip component. Mirror on Android. Do not introduce colors outside the six families.

### 16. Replace the generic time-of-day greeting with reading-context greetings
- **Change:** Add reading-aware greeting variants (e.g. "Back to {book}?", "{n} pages to go") that fall back to the time-of-day greeting.
- **Reason:** "Good morning/afternoon/evening" (`AppSettings.swift:532`) is generic; a reading-context line gives the Home screen personality and a nudge.
- **Theory/decision:** Personalization by user stage — returning readers get routine-focused, forward-looking copy.
- **Fix prompt:** In the Home header greeting logic (`HomeView.swift`), if the reader has an active book, show a new copy string "Back to {title}?" (add key `homeGreetingResume` EN/PT); else fall back to the existing time-of-day greeting. Truncate long titles to one line. Mirror on Android `BookclubApp.kt`.

---

## Section 3 — Consistency & polish (small, low-risk)

### 17. Unify empty-state CTA presence across all screens
- **Change:** Audit every `BookclubEmptyState` call and ensure each either has a resolving CTA or a deliberate documented reason not to.
- **Reason:** Some have CTAs (Home, Library), some don't (Clubs tab item 8, Reactions, Badges); it's inconsistent.
- **Theory/decision:** Consistency is itself a quality signal; users learn "empty states offer an action."
- **Fix prompt:** Grep for `BookclubEmptyState(` in both platforms. For each with no actions, add the obvious resolving action or a code comment `// intentionally no CTA: <reason>`. Do not invent actions where none are possible (e.g. read-only "check back later" states may keep a comment).

### 18. Make section headers less flat where a count adds meaning
- **Change:** Where a section has a count (clubs, current readings, past reads), show the count in the `BookclubSectionHeader` as a subordinate number.
- **Reason:** Headers are plain nouns ("Reading now", "Your club"); a count adds information and hierarchy at zero layout cost.
- **Theory/decision:** Values > labels; a number gives the eye an anchor and communicates scale.
- **Fix prompt:** In `BookclubSectionHeader`, add an optional trailing `count: Int?` rendered at 60% opacity, `space.s1`=8 after the title. Pass counts at the Home/Clubs/Past-reads section call sites. Do not add counts to headers where the count is always 1 or unknown.

### 19. Ensure tap targets on reaction rows meet 44pt
- **Change:** Verify per-reaction row action controls are ≥44×44pt hit area.
- **Reason:** `rowActionPaint`=44 but confirm the hit target (not just the paint) is ≥44 on both platforms.
- **Theory/decision:** 44pt minimum touch target is non-negotiable for reachability.
- **Fix prompt:** In `ReactionsFeature.swift` / `ReactionsScreen.kt` reaction row actions, confirm the tappable area uses `rowActionBox`=48 (not `rowActionPaint`=44) as the frame/`minimumInteractiveComponentSize`. If any action wraps only the 44pt icon, expand the tappable frame to 48pt.

### 20. Add subtle depth to `BookclubCard` on scrollable surfaces
- **Change:** Confirm cards use `elevation.level1` (tinted cobalt shadow) rather than a flat border on white.
- **Reason:** A single flat card style on a neutral page is a big contributor to "bland." The tinted-shadow tokens (`level1`=`0 10px 30px rgba(36,71,224,.08)`) already exist and match the background.
- **Theory/decision:** Soft, color-tinted shadows add depth without heaviness; they read as premium vs. hairline borders.
- **Fix prompt:** Audit `BookclubCard` usages for hardcoded borders; where a card sits on the neutral page background, ensure it uses `BookclubShadows.level1` (Android) / the `level1` iOS mirror. Do not stack shadow + heavy border; pick one (prefer shadow).

---

## Section 4 — Parity screenshots: cut the bloat and the redundant reviews

**Facts.** 177 committed golden PNGs: 91 iOS (~24 MB) in
[`docs/product/visual-baselines/ios`](../../docs/product/visual-baselines) and 86 Android in
`app-android/app/src/screenshotTestDebug/reference/...`. The slugs are **1:1 identical** across
platforms (`home-multi-card-en-light`, `club-vault-reactions-en-light`, `library-all-pt-large-text`,
…). iOS goldens are pixel-compared by `ParityGoldenTests` at threshold
`meanChannelDelta > 0.002 || changedPixelRatio > 0.01`
([`ParityGoldenTests.swift:2566`](../../app-ios/BookclubTests/ParityGoldenTests.swift)); Android by
`validateDebugScreenshotTest`. **Every deliberate visual change re-records and re-reviews dozens of
large binaries on both platforms — this is the "redundant reviews every time" cost.**

### 21. Make one platform the visual-contract source of truth
- **Change:** Keep the full golden suite on iOS only (it is authoritative per the design skill); reduce Android goldens to a small smoke set.
- **Reason:** Two full suites of the same 90 screens double the binary churn and review load for zero extra design coverage — layout logic differences are caught by unit tests, not by a second pixel suite.
- **Theory/decision:** Pixel goldens verify the *design contract*; that contract is defined once (tokens + iOS). Android only needs to prove it renders and mirrors tokens, which a handful of screens demonstrate.
- **Fix prompt:** Choose ~8 Android goldens to keep (one loading, one populated light, one populated dark, one large-text, one narrow, plus clubs/library/home). Delete the other ~78 reference PNGs under `app-android/app/src/screenshotTestDebug/reference/...` and the previews that generate them in `ParityScreenshotPreviews`. Keep Android unit tests for logic. Do not touch the iOS set in this step.

### 22. Prune duplicate accessibility/large-text/narrow variants
- **Change:** On the retained (iOS) suite, keep at most one large-text and one narrow golden per *feature area*, not per screen.
- **Reason:** Many goldens are the same layout at Accessibility 2 / 320pt; the reflow logic is identical across screens and doesn't need per-screen pixel proof.
- **Theory/decision:** A golden earns its place only if it can fail differently from an existing one. Redundant variants only add review noise.
- **Fix prompt:** List iOS goldens whose name contains `large-text`, `accessibility`, or `narrow`. Keep one representative per feature area (e.g. one Home large-text, one Reactions narrow); delete the rest from `docs/product/visual-baselines/ios` and remove their `GoldenCase` entries in `ParityGoldenTests.swift`. Update `docs/product/visual-baselines.md` table accordingly.

### 23. Collapse golden PNGs in PR diffs
- **Change:** Mark the golden directories as generated so diffs don't render dozens of images inline.
- **Reason:** The review pain is partly that every PR shows a wall of image diffs; collapsing them focuses review on code.
- **Theory/decision:** Goldens are generated fixtures, not authored source; tools should treat them as such.
- **Fix prompt:** Add to `.gitattributes`: `docs/product/visual-baselines/** linguist-generated=true` and `app-android/app/src/screenshotTestDebug/reference/** linguist-generated=true`. Verify no build step depends on these being non-generated.

### 24. Consider Git LFS for the golden PNGs
- **Change:** Track golden PNGs via Git LFS so binary history stops inflating the repo.
- **Reason:** 24 MB+ of PNGs that change frequently bloats clone size over time.
- **Theory/decision:** Binaries that churn belong in LFS; source stays lean.
- **Fix prompt:** Only if the team uses LFS-capable hosting/CI: add `*.png` under the two golden directories to `.gitattributes` with `filter=lfs diff=lfs merge=lfs -text`, migrate existing blobs with `git lfs migrate import --include="docs/product/visual-baselines/**,app-android/.../reference/**"`. Confirm CI checkout supports LFS before merging. If unsure, skip and do items 21–23 only.

### 25. Gate golden validation to UI-touching PRs
- **Change:** Run the golden jobs only when app UI paths change, not on every PR.
- **Reason:** Backend/contract/copy-only PRs currently pay for a full golden render+compare, and any incidental drift forces re-review.
- **Theory/decision:** Run expensive verification only when its inputs change.
- **Fix prompt:** In [`.github/workflows/native-parity.yml`](../../.github/workflows/native-parity.yml), add `paths:` filters to the `pull_request` trigger for the golden jobs so `ios-product-contract` (goldens) and the Android `Validate Android parity goldens` step run only when `app-ios/**` or `app-android/app/src/main/**` change. Keep functional/contract tests running on all PRs. Verify required-check names still match branch protection.

### 26. Document the one-command re-record flow at the top of the baselines doc
- **Change:** Put the exact record commands for both platforms at the top of `visual-baselines.md`.
- **Reason:** Re-recording friction adds to review pain; the iOS command already exists (`RECORD_PARITY_GOLDENS=1`) but isn't discoverable.
- **Theory/decision:** Make the sanctioned update path obvious so people don't hand-fix or over-review.
- **Fix prompt:** Add a "Re-recording goldens" section to `docs/product/visual-baselines.md` with the iOS command (`RECORD_PARITY_GOLDENS=1 xcodebuild ... -only-testing:BookclubTests/ParityGoldenTests test`) and the Android command (`./gradlew updateDebugScreenshotTest`). Note the iOS threshold values from `ParityGoldenTests.swift:2566` so authors know what counts as a change.

---

## Suggested order

1. **Reactions card** (items 1–5) — the named complaint, small, high-visibility.
2. **Parity cleanup** (items 21, 23, 25) — kills the recurring review tax before you make more visual changes.
3. **Life wins** (items 6, 8, 10, 15) — biggest personality-per-effort.
4. Everything else as capacity allows.
