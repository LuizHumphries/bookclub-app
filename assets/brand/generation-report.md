# Nookling master refinement — 2026-09-05

The six existing masters were replaced in place at the user's request. Every image retains its
Nookling reader concept and original palette roles. The direction tightens the silhouette,
book geometry, and corner composition while preserving each choice's personality.

Six separate built-in image-generation edits were made, one per existing master, using that
master alone as the edit target. Every returned image is preserved byte-for-byte; there were
no extra candidates, automatic redraws, or artistic post-processing. The earlier draw remains
archived under `concepts/nookling-v2/`.

- Route: built-in `image_gen.imagegen`; no CLI fallback.
- Provider/model identifier: not exposed by the runtime; not inferred.
- Constraint delivery: main-prompt constraints, exactly as recorded below.
- Requested dimensions: approximately 1536 × 1536.
- Returned dimensions: 1254 × 1254 PNG for all six masters, preserved at native resolution.
- Platform derivatives: generated through `assets/scripts/build-app-assets.swift`, using the
  existing resource names and sizes. A1 remains the default and shared BrandMark source.

## Image and color map

The color names below record prompt intent. Incidental tonal variation from the generator
is retained. The saved path is also the edit-target path; the pre-edit pixels correspond to
the same numbered historical `concepts/nookling-v2/nookling-aN-v2.png` image.

| Label | Saved path | Assigned corner | Body | Book and face | Background |
| --- | --- | --- | --- | --- | --- |
| A1 · Original | [app-icon-nookling-a1.png](app-icon-nookling-a1.png) | lower-left | electric cobalt #2447E0 | warm parchment #FFE7BF | muted terracotta #C77A69 |
| A2 · Spark | [app-icon-nookling-a2.png](app-icon-nookling-a2.png) | lower-right | sunset coral #FE7D5E | midnight cobalt #173476 | muted lavender #C9C4DF |
| A3 · Tide | [app-icon-nookling-a3.png](app-icon-nookling-a3.png) | lower-left | deep teal #00796C | soft cream #FFF0D2 | muted periwinkle #99A8D8 |
| A4 · Garden | [app-icon-nookling-a4.png](app-icon-nookling-a4.png) | lower-right | electric cobalt #2447E0 | warm coral #FE7D5E | muted sage #B8C5AD |
| A5 · Cozy | [app-icon-nookling-a5.png](app-icon-nookling-a5.png) | lower-left | warm parchment #FFF0D2 | electric cobalt #2447E0 | muted terracotta #C77A69 |
| A6 · Night | [app-icon-nookling-a6.png](app-icon-nookling-a6.png) | lower-right | sunset coral #FE7D5E | warm cream #FFF0D2 | muted indigo-blue #5369A8 |

## Treatment and rationale

| Label | Form (`{form}`) | Expression (`{mouth}`) | Rationale |
| --- | --- | --- | --- |
| A1 | a broad, low seated silhouette with a generous soft head and broad cheeks | no mouth | Grounded default reader with an open, welcoming presence. |
| A2 | a gently taller pear-shaped seated silhouette with soft full cheeks | one tiny rounded contented mouth | A livelier upright reader for the warm Spark palette. |
| A3 | a broad rounded cocoon silhouette with a soft generous head flowing into the seated body | no mouth | An enveloping shape for the quiet Tide reader. |
| A4 | a softly domed head with a slightly narrower connection into broad low seated haunches | no mouth | A distinct head and low body for the Garden choice. |
| A5 | a compact near-circular seated silhouette, full soft cheeks and modest round ears | no mouth | A compact soft companion for the Cozy choice. |
| A6 | a smaller soft domed head flowing into an extra-wide low seated beanbag-shaped base | one tiny rounded contented mouth | A relaxed wide seated reader for Night. |

## Exact prompt set

Validation: the asset generator completed; all six 1254px masters match their Android launcher
copies, the 384px previews match between platforms, and the iOS catalog contains exactly six
1024px icon sets. The iOS simulator build and all 10 `ParityGoldenTests` passed. Android
`assembleDebug`, `testDebugUnitTest`, `lintDebug`, and all 41 screenshot comparisons passed.
The root product-parity audit passed. Only the icon-picker baselines and the Android Account
baseline, whose bottom edge contains the logo thumbnails, required refreshing.

Each call uses the following template verbatim with the six placeholders expanded from that
image's row: `{bg}` = Background, `{body}` = Body, `{ink}` = Book and face,
`{corner}` = Assigned corner, `{form}` and `{mouth}` = Treatment table.
The only additional tool argument was `referenced_image_paths`, containing that image's
absolute master path. No negative-prompt parameter was used.

```text
Refine the attached image, which is the edit target. Preserve this same Nookling character, its existing three colour families, its round-eared reader identity, and its distinct open book. Improve the drawing with thoughtful editorial restraint and consistent, precisely resolved curves. Create one complete full-bleed 1:1 square image, approximately 1536 × 1536.
Background: fill the entire square with solid {bg}. Keep {bg} visible in every open area and in the corners not occupied by the character; the assigned emergence corner must be occupied by the character.
Subject: one extremely simplified, cute, endearing round-eared bear-like Nookling, a quiet companion absorbed in reading. Use {form}. Merge the head, body, and cradling sides into one beautifully resolved soft continuous silhouette. Keep both modest round ear bumps fully visible and balanced. Preserve one separate open book held closely in the foreground, overlapping the lower torso. Resolve the book into two generous rounded page lobes united at a softly rounded central fold, with a clear top valley and broad lower edge. Make the book recognizably held, not a shape printed on the belly. The book and both eyes must read instantly at 32 × 32.
Refinement: calm balanced proportions; gentle continuous transitions between ears, cheeks and body; identical small, widely spaced circular eyes on one level with {mouth}. Let the continuous body sides visibly cradle the book through broad simple overlap, without extra detached arm or paw shapes. Keep the entire book visible and comfortably inside the composition. The result should feel warm, collectible, and designed with care.
Complexity: use only 4–7 large basic shapes and at most two broad internal color regions. Remove every nonessential line, outline, anatomical detail, texture and decoration.
Color behavior: exactly three semantic colors: {body} for the continuous character silhouette, {ink} for the separate book and facial marks, and {bg} for the background. Keep the current colour roles and relationships. Use broad purposeful colour masses and clear separation.
Composition: upright, emerging confidently from the {corner}, filling about 85–95% of the square. Allow the lower body to crop naturally at the base or assigned side; keep both ears and the complete book visible. Leave a small intentional breathing area above and toward the opposite side. Never center or bottom-center the character. Keep the head upright and the eyes level.
Style: simplest possible lovable character, large soft forms, compact proportions, thick rounded contours and an ultra-clean graphic treatment. Prefer one clear shape over several explanatory details. Add an extremely, extremely subtle, almost imperceptible sense of depth through a barely-there neo-skeuomorphic treatment.
Finish: only the character holding the book on the full-canvas solid background, with clean surfaces and normal square outer corners.
Constraints: Use no text or watermark. Add no borders, frames, cards, or presentation masks. Include one character holding one book only, with no extra subjects or scenery. Use no fragile lines, sharp tips, unnecessary outlines, tiny details, decorative marks, belly patch, or belly badge. Add no photorealistic material, dramatic bevel, glossy hotspot, deep occlusion, extrusion, strong three-dimensional rendering, or external cast shadow. Keep the background solid and uniform, with no texture, vignette, or lighting variation.
```

## Closer framing and Android launch treatment — 2026-09-06

The user requested less empty background relative to A5 Cozy and removal of the white
surround visible during Android startup. A1, A2, A3, A4, and A6 each received one built-in
image-generation edit, with that master as image 1 and the unchanged A5 Cozy as image 2.
Every returned result is retained at its native 1254 × 1254 resolution, byte-for-byte.
No extra logo choices were created. The route/model disclosure and palette/corner map above
still apply; the treatment is now a fuller close portrait across those five variants.

The only additional tool argument was `referenced_image_paths`, containing the target
master followed by `app-icon-nookling-a5.png`. The exact prompt below expands `{corner}`,
`{body}`, `{ink}`, `{bg}`, and `{mouth}` from the existing image/color and treatment tables.

```text
Edit image 1. Image 2 is a reference for the lovable, full, softly rounded Cozy character proportions only. Preserve image 1's own Nookling character, round ears, separate open book, facial expression, and exact three colour roles. Produce one full-bleed square image, approximately 1536 × 1536.
The requested correction is substantially tighter, fuller framing. Enlarge and broaden the character so there is visibly MUCH LESS empty background than in image 1. Make a close, generous portrait of the seated reader. Put the tops of both fully visible round ears near the top edge, leaving only about 5–8% of the canvas above them. The soft body and cheeks should almost span the canvas width; occupy roughly 90–95% of the square's width and height, with the lower body naturally continuing beyond the bottom edge. Keep a small lean toward the {corner}, but don't leave a large empty strip on the opposite side. Keep the face upright and the eyes level.
Make the head, cheeks and body plumper and more enveloping, with smooth continuous weighty curves. Show the separate open book cradled close across the lower portion; retain two large rounded page lobes and a clear central fold, with the complete book shape visible above the bottom edge. Use broad body overlap to suggest holding it. Keep both ears clearly visible.
Use exactly three semantic colours: {body} for the character, {ink} for the book and simple facial marks, and solid {bg} filling the entire background to every square canvas edge. Preserve two tiny widely spaced eyes and {mouth}. Retain the simple continuous silhouette, 4–7 large shapes, two broad character colour regions and readable shapes at 32 × 32.
Keep the extremely simple, cute graphic treatment. Add an extremely, extremely subtle, almost imperceptible sense of depth through a barely-there neo-skeuomorphic treatment.
Constraints: no white border or white surround, no inset panel or mat, no frame or rounded canvas corners, no text or watermark, no additional objects or decoration. No thin outlines, sharp tips, extra facial features, fur detail, texture, scenery, glossy rendering or external shadows. The named background must be uniform and solid. Do not preserve the excessive empty space from image 1.
```

| Master | SHA-256 of returned and saved image |
| --- | --- |
| A1 | `a7887c39939bc2b18a031c7613f43a71ef9bf658e86cf58fb25aa538854ce2de` |
| A2 | `41e1c2f4604ca172ec9309548dab35ba4764d1c2225dc50a458931b0ca16710a` |
| A3 | `1b036c5a3f9b3261308775b7c69a807b058c8d098ac052600b53711dfdc74f3e` |
| A4 | `83b8a10f64908536734f022e2568e15ccbbb10e9eeb92ff9414a7456335ad1d8` |
| A6 | `3b0e0532681638382537fd1a2bd98503725027256988114c8150483c99b2725a` |

Android now uses adaptive launcher resources generated from these same masters. A solid
background sampled from the master fills the native mask, with the complete square artwork
inset by 16.6667% inside the expanded foreground layer. This addresses the legacy white
plate independently of the artwork. All six aliases use the variant’s application ID, so
Debug and Staging resolve the same icon choices as Release.

Validation of this refinement: the generator completed and all six master/Android copies,
cross-platform 384px previews, and six 1024px iOS icon sets agree. Android’s build, lint,
55 unit tests, 2 emulator tests, and all 43 screenshot comparisons passed. The new runtime
test loads the application icon and every launcher alias as an `AdaptiveIconDrawable`.
A cold launch on the Pixel 8 Android 17 emulator visibly fills the native circular splash
mask with the artwork, with no white plate. The same artwork fills the launcher icon.
The Samsung device from the user’s photo was not connected for verification.

A fresh iOS simulator build displays the refined portraits and passes all 10 parity golden
tests. Only the icon-picker baseline on each platform and Android’s Account baseline were
refreshed for this asset change. The root product-parity audit and `git diff --check` passed.
