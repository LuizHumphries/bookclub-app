# Club reactions card — native implementation handoff

## Purpose and status

Implement the approved **Variant A — Soft fade** as a compact, read-only `Club reactions` entry card directly below the existing personal-book Annotations editor. This document is a visual/component handoff only: production behavior remains governed by the current iOS implementation and OpenAPI contract. Variants B and C are rejected exploration, not implementation options.

| Reference | Source |
|---|---|
| Approved visual | [Variant A prototype](index.html?variant=A) |
| Current bitmap | [club-reaction-background.png](club-reaction-background.png) |
| Token contract | [design-tokens.json](../../../design-system/design-tokens.json) |
| Platform guidance | [iOS](../../../design-system/platforms/ios.md) · [Android](../../../design-system/platforms/android.md) |
| iOS host, route, copy, theme | [UserBookView.swift](../../../app-ios/Bookclub/UserBookView.swift) · [AppShellView.swift](../../../app-ios/Bookclub/AppShellView.swift) · [AppSettings.swift](../../../app-ios/Bookclub/AppSettings.swift) · [BookclubTheme.swift](../../../app-ios/Bookclub/BookclubTheme.swift) |
| Android host, route, copy, theme | [PersonalBookScreen.kt](../../../app-android/app/src/main/java/com/bookclub/app/ui/PersonalBookScreen.kt) · [AppRoute.kt](../../../app-android/app/src/main/java/com/bookclub/app/app/AppRoute.kt) · [ProductCopy.kt](../../../app-android/app/src/main/java/com/bookclub/app/core/copy/ProductCopy.kt) · [Theme.kt](../../../app-android/app/src/main/java/com/bookclub/app/ui/theme/Theme.kt) |
| Current API and generation sources | [OpenAPI](../../../contracts/current/bookclub-api-v1.openapi.json) · [asset generator](../../../assets/scripts/build-app-assets.swift) · [generated copy catalog](../../../fixtures/product/copy-catalog.json) |

## Variant A measured reference

Measurements were captured from Variant A in the current 390pt phone harness. Use leading/trailing alignment so native layouts remain correct in RTL.

| Part | Measured specification |
|---|---|
| Card | Fill the parent content column; 348px measured width; 168pt standard/min height; 24pt radius; no border; zero internal content padding; neutral shadow `0 6px 16px rgba(24,22,20,.12)`; fallback fill `#242321`. |
| Placement | Immediately after the existing notes/editor card within Annotations; 14pt gap above; stays inside the existing 20pt/dp page insets. It is not a new independent 40pt section. |
| CTA | Sole visible copy: `Club reactions`; bottom-trailing, inset 14pt from both edges; 48pt minimum height; 21pt horizontal padding; English measured width about 140.87px; Plus Jakarta Sans 14/20, weight 650; capsule; no stroke, ring, or halo. Fill `rgba(248,249,250,.96)`, ink `#242321`, shadow `0 4px 12px rgba(24,22,20,.22)`. |

## Artwork and layer order

| Layer | Specification |
|---|---|
| 1. Image | Full bleed, aspect fill, clipped to card radius. Current prototype file is 1024×1536 RGB with no alpha. Focal point x=50%, y=35%. At the 348×168 reference slot this roughly shows source y=365–859; treat that range as a QA aid, not a second crop implementation. Target the floating reactions and upper edge of the open book. Decorative: hidden from VoiceOver/TalkBack. |
| 2. Uniform veil | `rgba(24,22,20,.10)` over the full image. |
| 3. Bottom fade | Vertical gradient: transparent at 20% to `rgba(24,22,20,.68)` at 100%. |
| 4. CTA | Bottom-trailing capsule using the geometry and colors above. |

Production asset master proposal: `assets/illustration/club-reactions-card.png`. Copy/promote the bitmap there during implementation, not during this handoff. Add it to the asset generator and run the generator to emit iOS `ClubReactionsCard` in `Assets.xcassets` and Android `club_reactions_card` in `drawable-nodpi`; platform outputs are generated and never hand-edited. Keep this card neutral: no cobalt/blue treatment, Hype gradient, or blur dependency.

## Token contract before implementation

Add `components.clubReactionCard` to the token contract and mirror its metrics, colors, and shadow in the iOS and Android themes before placing values in feature screens.

| Reuse | Existing contract |
|---|---|
| Card radius | `semantic.shape.card` = 24 |
| CTA capsule | `semantic.shape.pill` |
| 48pt/dp control height | `semantic.size.buttonMedium` |
| Page inset | `semantic.space.pageHorizontalInset` = 20pt/dp |

| Record explicitly in `components.clubReactionCard` | Values |
|---|---|
| Height, gap, CTA inset, horizontal padding | Standard/min height 168; 14pt/dp gap and bottom/trailing inset; 21pt/dp horizontal padding |
| Media crop and typography | Focal point x=.50/y=.35; Plus Jakarta Sans 14/20 at weight 650 |
| Media and CTA colors | Fallback `#242321`; veil `rgba(24,22,20,.10)`; fade stops `rgba(24,22,20,0)` / `rgba(24,22,20,.68)`; CTA fill `rgba(248,249,250,.96)` and ink `#242321` |
| Shadows | Card `0 6px 16px rgba(24,22,20,.12)`; CTA `0 4px 12px rgba(24,22,20,.22)` |

The neutral card shadow deliberately differs from ordinary cobalt Card elevation. Record it in this component contract rather than silently reusing `semantic.elevation.card` / level1.

## Native implementation sequence

1. Confirm the route target and parent visibility conditions below.
2. Add the component contract and both runtime theme mirrors; promote the image master, update/run the asset generator, and add the localized copy key.
3. Implement a presentation-only native card at the existing Annotations insertion point. The parent supplies its action/target; the card performs no fetching.
4. Run both platform screenshot-baseline workflows and normal platform checks/parity before accepting the change.

| Platform | Recommended mapping |
|---|---|
| iOS | Add a private/shared `ClubReactionsCard` from `UserBookView.notesSection(_:)`, immediately after its existing `BookclubCard`. Use `ZStack(alignment: .bottomTrailing)`; crop the source’s 2:3 aspect with vertical overflow offset `-(scaledHeight - slotHeight) * 0.35`; clip content before applying the neutral shadow. Preserve `minHeight` behavior for the card and button under Dynamic Type. |
| Android | Add `ClubReactionsCard` from `PersonalBookScreen`, immediately after its existing notes `BookclubCard`. Use `Box`, `Image(ContentScale.Crop, alignment = BiasAlignment(0f, -0.3f))` (CSS 35% maps to Compose vertical bias -0.3), overlay `Box`/`Brush` layers, and a bottom-end action with a 48dp target. |

For accessibility sizes, treat 168 as the standard/minimum height and let the card/button grow rather than clip the label. Use trailing alignment in RTL. The card is not an extra accessibility element; expose one button label only. Test light/dark appearance and contrast. Under Reduce Transparency or Increase Contrast, the near-white CTA may become fully opaque. Add no motion beyond existing native press feedback.

## Copy, data, and navigation boundary

- Add `bookClubReactionsAction` to iOS `BookclubCopy.localized`: English `Club reactions`; pt-BR `Reações do clube`. Regenerate the cross-platform copy catalog; Android consumes that catalog rather than duplicating strings.
- Pass a resolved `(clubId, clubBookId)` or action callback into the card. The parent owns visibility and navigation; hide the card rather than expose a dead/disabled action when there is no valid route target.
- Recommended mapping: open the existing ClubBook/ClubVault route for the matching connected ClubBook. iOS will likely need an `onOpenClubBook` closure from AppShell; Android can use `actions.openDetail(AppRoute.ClubBook(...))`. Confirm this route choice when implementation begins—the prototype settles presentation only.
- The current API supports nullable annotation text and a reaction enum (`excited`, `moved`, `surprised`, `confused`, `sad`); it has no GIF/image attachment payload. The artwork does not authorize media upload. GIF/image reactions require a separate server, OpenAPI, and client change; do not add an endpoint inside this card.

## Acceptance checklist

- [ ] Card sits directly after the Annotations editor, with the 14pt gap, 20pt/dp page insets, and measured geometry above.
- [ ] Image uses one shared 35% focal crop; reaction motifs and the top of the book remain visible; layer order and colors match the reference.
- [ ] Only visible card copy is the localized `Club reactions` button; card has no border, halo, or cobalt/Hype treatment.
- [ ] VoiceOver/TalkBack expose one action; Dynamic Type/font scaling, RTL, high contrast/Reduce Transparency, and dark appearance remain legible without clipping.
- [ ] iOS and Android screenshot baselines plus their normal project checks/parity workflow pass.
- [ ] Asset master, generator outputs, theme/token mirrors, and generated copy catalog are updated through their source pipelines.
