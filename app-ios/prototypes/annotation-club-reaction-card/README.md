# Annotation Club reaction-card prototype

This is a dependency-free, throwaway design exploration for a Club reaction summary directly beneath the personal-book Annotations content.

From the repository root, run:

```sh
python3 -m http.server 4173 --bind 127.0.0.1 --directory .
```

Open [http://localhost:4173/app-ios/prototypes/annotation-club-reaction-card/index.html?variant=A](http://localhost:4173/app-ios/prototypes/annotation-club-reaction-card/index.html?variant=A). The selected variant is in the URL and remains selected after reload.

- `A` — **Soft fade:** 168px full-bleed art with a subtle neutral charcoal veil, stronger lower fade, and a soft near-white pill with dark neutral text.
- `B` — **Smoked glass:** the same geometry and art with a smokier navy treatment and a dark translucent navy pill with white text.
- `C` — **Soft white:** the same geometry and art with a controlled navy veil, stronger lower fade, and a soft near-white pill with navy text.

All three cards keep the same 168px full-bleed geometry, use the same image crop and bottom-right placement, and show only **“Club reactions.”** The image is positioned at `center 35%` to reveal the top of the open book and floating reaction motifs. Each pill is 48px tall, uses 14px/20px semibold type, and sits 14px from the card’s bottom and right edges; only its fill and the overlay opacity vary. Use the floating bottom switcher’s arrows to cycle (they wrap); keyboard Left/Right also works unless a text field is focused. The State control shows the current variant, treatment, fixture, placement, and interaction intent. The action opens the same read-only sample reaction sheet. No note or reaction is saved.

The cards use the included generated illustration bitmap `club-reaction-background.png` (1024 × 1536): an open book and reaction motifs with a dark lower copy zone. It contains no people and is not photography.

This is not production UI and does not modify the app. It makes no network requests or uploads and stores no state.

For the approved native handoff, see [INFO.md](INFO.md) (Variant A is approved; B/C are rejected explorations).
