# Reactions artwork — 2026-09-16

The shared Reactions card master was replaced in place with the accepted built-in image-generation
output. It is a single cohesive 2:1, text-free gouache illustration with a calm light
negative-space area at left for the real localized `See all` action. It intentionally contains no
discrete reaction chips, avatars, symbols, or controls. The accepted output is
`club-reactions-card.png`, a 1774 × 887 RGB PNG. Its SHA-256 is
`62f429c8d87248946e2451e7a7058652d68cb5bfc3a56baf94ff023bf1b5a427`.

## Tool provenance

- Route: built-in ChatGPT image generation, exposed as `image_gen.imagegen`.
- Mode: fresh standalone illustration generation; no raster edit or platform-specific repaint was used.
- Returned output: `/Users/lgfrota/.codex/generated_images/01a0acc6-bc6d-7992-83b9-bed3ecb9534f/exec-90c65c2f-bc61-420b-9368-7d1f00084911.png`.
- The accepted output was copied byte-for-byte over `assets/illustration/club-reactions-card.png`.
- Platform copies and deterministic phone-backdrop derivations are produced by
  `assets/scripts/build-app-assets.swift`.

## Exact prompt

```text
Use case: illustration-story. Asset type: Bookclub Reactions artwork MASTER, not a screen mockup. Create a NEW fresh richly detailed hand-painted illustration inspired by the cozy blue library scene in the provided reference, without reproducing any phone, UI, button, text or book-cover wording. Use the reference ONLY for literary scene/color/mood. Output a wide horizontal 2:1 edge-to-edge full-resolution artwork, ideally 2048x1024 or 3072x1536. No borders/rounded corners. Calm editorial gouache plus fine colored-pencil details, tactile matte paper texture. A large open book lies diagonally across lower center/right of a sunlit reading desk beside a blue-painted mullioned window. Behind window: soft leafy branches and warm morning light, delicate leaf shadows on desk. On right a small stack of blue clothbound books with tiny gold decorative motifs but NO legible letters, a ceramic mug with believable steam. On center-left a translucent glass vase of dainty daisies and tiny blue wildflowers, individual stems and petal detail. Give page edges, stitched binding, worn cloth, floral petals, glazed mug and window grain beautiful restrained detail. Color palette: dusty cobalt/steel-blue (#6680A9), cream (#F8F9FA), warm ivory pages, sparse amber sunlight; charcoal details. No purple/violet, no harsh gradients. Composition should survive a shallow 168pt card crop: essential open book, vase, mug/window in central vertical band. Keep LEFTMOST 25 percent and especially bottom-left calm light cream/blue textured negative space so a REAL See all UI button can be placed on the LEFT. The open book is primary focal point, vase secondary. Preserve a clean calm atmosphere, no fantasy emotion symbols, no smiley faces, no stickers, no people, no cat, no chart, no logos, no wordmarks, NO TEXT WHATSOEVER on pages, books, background; page texture only delicate abstract non-letter fine ink texture. Artwork should feel much more crafted and detailed than the reference card but as gentle and native to a teen literary reading app. Supporting reference image contains whole mobile app; ignore EVERYTHING outside its Reactions scene. Final output ONLY standalone wide illustration, no devices or typography.
```

## Derived assets

The generator derives paired phone compositions deterministically from this card master. It places
the shared artwork at 8% opacity over the correct terminal surface (`#f8f9fa` light and `#121416`
dark), aspect-fits the complete 2:1 scene into the upper 40% frame, and feathers both actual
drawn image edges before fading to the terminal surface. These are not separately generated
visuals.

| Appearance | Final path | Native resources |
| --- | --- | --- |
| Light | `assets/illustration/page-backdrop-reactions-light.png` (853 × 1844) | `PageBackdropReactionsLight` / `page_backdrop_reactions_light` |
| Dark | `assets/illustration/page-backdrop-reactions-dark.png` (853 × 1844) | `PageBackdropReactionsDark` / `page_backdrop_reactions_dark` |

The card master emits as `ClubReactionsCard` on iOS and `club_reactions_card` on Android. The
backdrop and card resources are generated outputs; the master remains the source of truth.
