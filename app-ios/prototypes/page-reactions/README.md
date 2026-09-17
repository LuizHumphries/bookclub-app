# Page reactions phone prototype

Throwaway UI exploration for a pushed `Reactions` screen in Bookclub. The question is how a returning reader scans marked pages, filters notes, and joins one page conversation without turning the reading app into a social feed. It is entirely in-memory and does not change production/native code.

Start one server from the repository root:

```sh
python3 -m http.server 4173 --directory .
```

Open [http://localhost:4173/app-ios/prototypes/page-reactions/?variant=A](http://localhost:4173/app-ios/prototypes/page-reactions/?variant=A). `?variant=A`, `?variant=B`, and `?variant=C` are shareable and reload-stable. Use the small black dev switcher at the bottom or the left/right keys to move between variants; focused editors and open sheets retain their input behavior.

The screen is rendered as a 390px phone canvas on wider browser windows and fills the viewport at phone sizes. It uses the repo's Fraunces and Plus Jakarta Sans fonts from `/assets/fonts/` when served from the repository root.

The three native layouts share one fixture set and behavior:

- **A · Page cards** uses compact white page cards, two reaction excerpts, reader initials, counts, and a trailing open cue.
- **B · Reading timeline** makes page number the anchor on a vertical reading rail with sparse surface rows.
- **C · Conversation previews** keeps the lightest container treatment and previews the last two reactions as left/right chat bubbles.

Reactions are grouped in numeric page order, including 1 before 10 before 22. The Page, Interval, Reader, and Type controls open separate bottom sheets. Page is exact; when both Page and Interval are set, Page takes precedence. Interval endpoints are inclusive. Reset appears only while a filter is active. The page conversation includes only reactions matching the current filters and says when the filter hides any messages.

Opening a page shows its matching reactions from oldest to newest, with other readers on the left and `You` on the right. A normal open begins at the oldest message. **Add reaction** opens a composer sheet with a page number, text, and one optional Image, GIF, Emoji, or Text-only choice. Save adds a local reaction and returns to the page conversation scrolled to that saved reaction; if a filter would hide it, only the conflicting filter is cleared and the change is announced. Cancel, backdrop, and Escape discard the draft. Sheets trap focus and return it to their trigger when dismissed.

The switcher's **State** panel shows the selected variant, applied and pending filters, visible page IDs and counts, active sheet, composer draft/attachment, and total reaction count. No API calls, authentication, uploads, or persistence are used. Reloading restores the fixture data.
