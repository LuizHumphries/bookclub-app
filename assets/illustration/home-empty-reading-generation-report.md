# Home empty reading card illustration — 2026-10-08

`home-empty-reading.png` is a standalone, text-free, 1536 x 1024 editorial illustration used as decorative
trailing-side art on a Home empty-state card. It was generated externally by the owner with the
built-in image generation tool and copied unmodified from `/Users/lgfrota/Documents/Codex/2026-10-08/gen/outputs/personal-reading-background.png`; no raster edit was applied in
this repository. Platform copies are produced only by `assets/scripts/build-app-assets.swift`
(iOS `HomeEmptyReading` imageset at 360 x 240 pt, Android
`drawable-nodpi/home_empty_reading.png` at 1080 x 720).

## Provenance

- Route: image generation run by the owner outside this repository (built-in image generation tool).
- The prompt below is the one recorded alongside the output in the owner's `image-prompts.md`; the
  tool's exact request and any iterations are not otherwise available.

## Prompt as recorded

```text
Use case: illustration-story. Asset type: background artwork for a reading app. Generate ONE standalone wide landscape image, approximately 3:2 aspect ratio, for personal reading. Scene: a quiet reading nook, one beautifully drawn open book resting on a simple table next to a comfortable chair, gentle daylight and soft shadows, intimate and contemplative. Style: refined editorial illustration, tactile matte paper grain, softly painted forms, understated natural colors, sophisticated and inviting. Composition: uncluttered, the book and reading nook anchor the lower portion; generous calm negative space across the upper and central image for overlay text and app controls, low contrast there. The image must work as a background, with a coherent softly painted full-bleed backdrop. No people, no text, no lettering on pages or spines, no logo, no watermark, no device frames or interface.
```

## Runtime treatment

The art is shown at 55% opacity on the card's trailing side with a horizontal fade, as specified in
`design-system/components.md` (Empty state) and `design-system/design-tokens.json`
(`components.emptyState.sideArt`).
