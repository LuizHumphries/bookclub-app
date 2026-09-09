# Reading-room illustration — 2026-09-09

The auth reading-room master was replaced after an anatomy correction. The accepted output is
`reading-room.png`, 1402 × 1122 pixels, RGB, with an opaque black exterior. Its SHA-256 is
`4cb2dc96dd32fa9537e65bdd6d77b0a3656984773540dc7d7a758907de86d994`.

## Tool provenance

- Route: built-in ChatGPT image editor, exposed as `image_gen.imagegen`.
- The first edit was rejected because the exterior checkerboard was baked into the image.
- The second edit corrected the exterior to solid black and was accepted after visual review.
- The tool exposes no model selector; the requested “2.5” cannot be confirmed.
- No raster edits were made outside the image-generation tool. Platform copies were produced by
  `assets/scripts/build-app-assets.swift`.

## Prompts

### Edit 1 — anatomy and style

```text
Use case: style-transfer with anatomy correction.
Asset type: finished reading-room illustration for a native book-club app's opening page.
Input image 1 is the EDIT TARGET. Redraw this same scene with an unmistakably handmade gouache-and-colored-pencil picture-book sensibility, correcting the reader's anatomy. Keep the isometric room, overall framing, centered girl reclining on the orange beanbag with a blue open book, hair in a loose brown bun, orange sweater, dark blue trousers, two upturned socked feet, blue bookshelves, window, ladder, fireplace, armchair, plants and sleeping ginger cat in their existing areas. Maintain the navy/cobalt and warm orange palette, with slightly quieter saturation and warm lamplight.

CRITICAL ANATOMY: she has exactly TWO arms and TWO hands in the ENTIRE image, each visibly connected to its own sleeve. Use a simple coherent pose: both elbows rest on the beanbag, both forearms extend forward to the open book, one hand gently holds each lower outside edge of the book. Her head is held naturally above the book, tilted down as she reads. REMOVE ALL hands under her cheeks and chin. No hand touching her face; no disconnected fingers, additional wrists, extra forearms, duplicate arms, or spare hands behind or below the book. The book is visibly supported by these two hands. Keep anatomy readable at phone size.

STYLE: actually reinterpret shapes and mark-making, not merely add a grain filter to the existing rendered look. Confident imperfect pencil contours with varied line weight, matte opaque gouache shapes, occasional visible dry-brush edges and restrained paper tooth, unevenly painted book spines, simpler textile folds and rug motifs. Natural asymmetry, a quietly observed facial expression with small downcast eyes, relaxed proportions. Selective detail focused on her face and the two hands; quieter, broader painted shapes elsewhere. Warm, thoughtful editorial illustration by a practiced human illustrator. Avoid glossy 3D/game render, plastic skin, airbrushed gradients, hyper-polished lighting, repeated procedural details, decorative visual clutter and uniform fuzzy noise.

Preserve the room silhouette, camera angle and the girl's central position and scale so the existing portrait crop continues to work. No new objects or characters. Replace the words in the two framed posters with simple botanical/book motifs; no lettering, logos or watermarks anywhere. Keep the outer area beyond the room genuinely transparent, preserving alpha and clean edges. Output a high-resolution landscape PNG, 5:4 aspect ratio, ideally 2560 by 2048 pixels.
```

### Edit 2 — exterior correction

```text
Use case: precise-object-edit, background correction only.
Input image is the EDIT TARGET, a finished gouache and colored-pencil reading-room illustration. Replace ONLY the white-and-gray checkerboard outside the isometric room silhouette with a completely uniform solid BLACK background (#000000), matching the original app asset's opaque black exterior. The output should be an opaque RGB PNG. No transparency, no checkerboard, no pattern, no border, no shadow on the exterior black ground.

Keep every painted element inside the room unchanged: same exact room silhouette, camera, composition, scale, cropping, furnishings, cat, girl, two upturned feet, orange/navy colors, pencil contours and gouache texture. Preserve the corrected anatomy exactly: only TWO hands, each attached to its orange sleeve, both holding the lower corners of the blue book, no hands at the face. Do not add text, limbs or objects, do not repaint or restyle the interior. Preserve current landscape proportions and framing. This is a single background cleanup, not a new illustration.
```

## Derived assets

The generator emits the iOS `ReadingRoom` imageset at 440 × 352, 880 × 704, and 1320 × 1056,
plus the Android `drawable/reading_room.png` at 1402 × 1122. The Android copy is byte-identical
to the master.
