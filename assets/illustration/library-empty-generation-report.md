# Library empty illustration — 2026-09-17

The Library empty-state master is a standalone, text-free square gouache-and-colored-pencil
illustration of an open book with a sprout growing from its pages above a stack of books. The
accepted output is `library-empty.png`, a 1254 × 1254 opaque RGB PNG. Its SHA-256 is
`cbdd8ecfdc2b4a779591b52e71d0b997fa75a7339d12d9ec2fab83c5d6a5e136`.

## Tool provenance

- Route: built-in ChatGPT image generation, exposed as `image_gen.imagegen`.
- Mode: fresh standalone illustration generation; no raster edit or platform-specific repaint was used.
- Platform copies are produced only by `assets/scripts/build-app-assets.swift`.

## Exact prompt

```text
Use case: illustration-story
Asset type: Bookclub Library empty-state illustration MASTER for a native reading app; standalone artwork, not a screen mockup.
Primary request: Create a warm, inviting square illustration for a reader whose personal Library has no books yet. Show a small, thoughtfully arranged stack of three or four colorful books with an open book resting on top, and a delicate leafy sprout emerging from the open pages as a metaphor for a library beginning to grow.
Scene/backdrop: A calm, full-bleed warm ivory paper-colored backdrop with subtle handmade paper texture; no frame, no rounded corners, no UI.
Subject: The book stack and open book are centered and occupy the middle 70% of the square. The sprout is small and graceful, rising above the open pages without dominating the art.
Style/medium: Hand-painted editorial gouache with fine colored-pencil contours and tactile matte paper texture, practiced human illustrator, natural asymmetry, confident imperfect linework, simple readable shapes at 160pt/dp phone size.
Composition/framing: Square 1:1, centered standalone composition with comfortable breathing room on all sides; clear silhouette and strong contrast against the ivory ground; the artwork must survive being rendered in a 160×160pt/dp slot.
Lighting/mood: Soft morning light, quietly hopeful, cozy, generous, warm.
Color palette: Bookclub-native cream, dusty cobalt/steel blue, moss green, warm amber, muted coral, charcoal details; no purple or violet; no harsh gradients.
Materials/textures: Matte painted paper, clothbound book covers, warm ivory pages, restrained pencil hatching and dry-brush edges.
Text (verbatim): None. Absolutely no legible text, letters, numbers, logos, wordmarks, symbols, watermarks, or UI.
Constraints: Opaque RGB/PNG artwork with a clean full-bleed background. Make the books and plant feel handcrafted and literary, with no people or characters.
Avoid: photorealism, glossy 3D, plastic surfaces, excessive detail, visual clutter, stickers, emojis, decorative badges, fantasy sparkles, fake book-cover typography, platform chrome, drop shadows outside the painted scene.
```

## Derived assets

The generator emits the iOS `LibraryEmpty` imageset at 160 × 160, 320 × 320, and 480 × 480,
plus the Android `drawable-nodpi/library_empty.png` source-resolution copy.
