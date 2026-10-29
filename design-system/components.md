# Components

This catalog documents the shared component layer in
[`design-tokens.json`](design-tokens.json). It mirrors rendered behavior for Android; the current
iOS component and the view that uses it settle product-behavior ambiguity.

Each entry is a porting contract. Geometry, states, and token usage are binding for parity, while
platform-native presentation may differ where this file records it. Values and aliases live in
`design-tokens.json`; explanations live in `foundations.md`.

---

## Button

The only action affordance. Pill, always.

| Variant | Fill | Foreground | Shadow | Use |
| --- | --- | --- | --- | --- |
| `solid` | `primary` | `on-primary` | `level-1` | **The default.** One per screen carries the main action. |
| `ghost` | none, 2px `primary` border | `primary` | none | The alternative next to a solid. |
| `tonal` | `primary-fixed` | `on-primary-fixed-variant` | none | Quiet actions inside cards and empty states. |
| `text` | none | `primary` | none | Inline and tertiary. No minimum width. |
| `danger` | `error-container` | `on-error-container` | none | Delete, leave, sign out. |
| `hype` | `gradient-hype` | white | `cta` | **Hype only.** See `foundations.md`. |

Sizes: `lg` 56 / 28 horizontal padding · `md` 48 / 24 · `sm` 40 / 18. Labels 1–3 words, sentence
case, never uppercase. Press is scale `.98` and reduced blur — no colour change, no ripple.
Loading replaces the label with a spinner in the foreground colour and keeps the width. Disabled
is 38% opacity, no shadow.

**Never** a full-width gradient pill. **Never** two solid buttons stacked.

### Button groups

Every set of buttons on a page, card, sheet or empty state is one **action group** (`BookclubActionGroup`
on iOS and Android):

- One column, every button the full width of its container. Never left-, right- or centre-aligned
  by the screen, never side by side, never a `text` button in the same row as a pill.
- Gap is `stack-sm` (12). Order: solid, then ghost / tonal / danger, then `text` last.
- A lone button is a group of one: full width, same size as its siblings elsewhere (`md` in cards,
  empty states and sheets; `lg` for the final submit of a form).
- Intrinsic-width buttons (`fullWidth: false`) are only for bounded inline controls: a section
  header action, a link inside a bubble, a page jump, a chip. They never stand in for a group.
- Exception: a two-way choice that is one decision (Read / Not read) is an equal-width pair.

## Floating action

A continuous-squircle, bottom-right action for the screen's primary creation or addition task. A
compact secondary action is 50px with a 20px glyph, about 10% smaller than the standard 56px action; it
uses the tonal primary-fixed fill so it does not carry the same weight as the main action. It may
stack above the standard action when the two actions share one thumb zone. The prominent Create
action is 64px. All use a 44px or larger hit area, level-2 ambient shadow, and a visible VoiceOver
label. The standard action uses a 24px glyph. The prominent Create action uses a 30px glyph,
exactly 25% larger. Press is the normal `.98` scale.

---

## Card

A content surface: `surface-container-lowest`, `radius-card`, `level-1`, no border. Padding 24
(16 in dense lists).

A card exists to **group things that belong together and are separable from the page** — a book
in a list, a club, a settings group. A card that wraps the entire content of a screen is not a
card, it is a page with a rectangle drawn on it. Form fields sit on the page, not in a card.

`interactive` adds the press effect and requires the whole card to be the target.

**One card may take an accent fill** instead of `surface-container-lowest`: the card that *is*
one book or one club, coloured from that book or club (see Accents in `foundations.md`). It stays
a card — same radius, same shadow, still no border. Two tinted cards in one viewport is one too
many, and a tinted card never carries body copy longer than a couple of lines. The personal-note
surface below is a compact collection-row exception: it is not a Card, has no shadow, and may
repeat once per saved note.

## Personal note surface

`NoteSurface` is the saved-note row on a personal book. It is a borderless `card`-radius row filled
with the note's content accent (All clubs moss, club amber, private cobalt) with bold accent-ink
text and no shadow. The audience shows as a quiet text control (no fill or outline, accent ink,
44pt/48dp target) such as "All clubs · Public", which opens the audience editor, so it never
out-emphasises the note. The trash action is an accent-ink icon with no tinted background; the
confirmation dialog carries the weight.

There is no global privacy menu. A single ghost "Create your note" button opens a modal with a text
area, the "Show on the book page" switch (off by default; readers see the note anonymously) and
Save. New notes are saved to all clubs; the switch only sets `sharedWithCommunity`.

### Notes from readers

Anonymous reader notes live only on the book details page. Each note is a card in a stable accent pair (hashed from the note id, never from the author)
with the accent ink on its quote glyph and no border, so the section reads as a
warm chorus of voices. The personal book links to that page with "View more details" under its
status and category badges.

### Club reactions card

Each eligible personal book and Club book gives this full-bleed artwork card its own `Reactions`
section immediately after the complete Notes/Annotations feed. The section uses the shared
page-section spacing and section-title style; the card follows its title at the shared
section-content gap. The card uses the neutral 24pt shape, 120pt/dp minimum height, 2:3 artwork crop
at focal point `.50/.30`, a 10% veil, and the shared bottom fade. The artwork and bottom-trailing
localized `See all` / `Ver todas` capsule are one accessible navigation target to the typed Reactions
route for that personal book or ClubBook context. Its 48pt/dp minimum height grows with text; high
contrast or reduced transparency makes the capsule opaque. Artwork is decorative and hidden from
accessibility.

### Reactions page

`ReactionsPage` is a dedicated Reactions-backdrop destination with typed personal and ClubBook context.
The header and controls are content-driven, so switching Yours/Club does not expose a fixed hero gap.
The page groups the complete legacy annotation and PageReaction chains into sparse accordion
sections: exact page keys merge both sources, numeric page order puts page zero first and whole-book
rows last, ranges remain one section, and Latest first orders sections by newest timestamp with stable
IDs. Every section starts list-only and tapping its localized page/count header expands or collapses
all rows; there is no two-row preview or View N more action. Jump-to-page accepts 0 through the
recorded page total; when an exact page is selected, the native jump sheet and the filtered result
both offer the localized Show all reactions reset, including when that page has no rows.

Reaction rows use the 56pt/dp glyph box (32pt/dp mark), 96pt/dp Yours height, 140pt/dp Club height,
48pt/dp action boxes with 44pt/dp painted controls, and a 120pt/dp minimum text column. Each
reaction is one WhatsApp-like member message card: the avatar, display name, report action,
reaction glyph, and text/media share the member's stable light message fill and ink, with at least 8pt/dp
inset and an exact 12pt/dp radius. The viewer uses the same identity-derived accent as their
annotation member card. Page-group headers own the top and bottom separators; individual messages
have no row borders. Scope tabs
use content-sized label controls inside native hit targets, while privacy, Sort, and Jump use compact
control typography and warm/neutral pills. Yours/Club scope tabs are centered beneath the book
identity. On Yours,
the All/Shared/Private privacy control is a full-width row above the peer Sort and Jump controls;
the Add reaction action follows those controls. Sort and Jump keep two columns on regular phones and
stack at narrow/accessibility sizes. Club shows a read-only Shared privacy row. Restriction flags
suppress content before grouping; Club rows
join the viewer's personal row only by annotation ID and derive viewer actions from the current
Club snapshot membership. Owned legacy and typed content aligns to the trailing edge, with the Club
author identity trailing the viewer's rows; every message uses its author's stable light message fill.
Tapping an eligible owned row opens a compact native
options surface for privacy, hide, or delete; tapping the card opens that native action surface. Yours offers
privacy and delete, the viewer's Club row offers hide/delete, and other Club rows report through the
existing `shared_note` safety target for legacy annotations and `page_reaction` for typed reactions. All labels, page names,
counts, and empty states come from the copy catalog.

The Add reaction composer is a large-first native sheet with no top scrim over its title. Its four
steps are Audience, single Page, Compose, and Review/publish. Audience choices use distinct
clay, moss, and amber accents with a shared leading-icon/trailing-check alignment; Personalized opens
an eligible-ClubBook-only native picker with temporary Done/Cancel selection. Page numbers use warm,
large shadowed number cards with an external purpose label, a book/page icon, and no input placeholder;
new reactions submit one page while historical ranges remain readable in the feed. Compose starts blank,
uses the system keyboard for text and Unicode emoji, and offers warm image/GIF tools alongside a
subtle amber-to-sunset-to-moss gradient artwork strip. Media validation, caption/alt limits, and
failed-draft retry remain part of the same PageReaction contract.

### Home Club card

The Home Club card has three mutually exclusive content states. An open Club with a current
reading shows its real cover and progress. An open Club without one shows “Open the club to plan
your next read” / “Abra o clube para combinar a próxima leitura” when its collection is empty, and
“Open the club to see its books” / “Abra o clube para ver os livros” when books exist but the viewer
has no current reading. Both messages refer to the viewer opening the Club collection, not to a
missing selected book, and neither state synthesizes a cover or broken-image placeholder. A closed
Club always replaces either state with a primary lock and “This club is closed.”

The Club identity/header still opens Club detail. A closed card adds a solid “Reopen club” action
only for an active owner whose server projection includes `reopen_club`; every other viewer sees
the lock state without a lifecycle action. Reopen presents a native confirmation surface before
the request. Because this card can contain that second action, its identity and content regions
own the detail tap instead of making the enclosing card one nested interactive target.

Home may contain more than one current personal reading or Club. In that case the section heading
keeps a right-aligned page-dot indicator and the complete card pages horizontally as one unit. The
selected dot uses ink, unselected dots use the muted label color at 0.90 opacity, and dots are 6pt/dp with the
existing 4pt/dp micro gap. Reading pages use all `reading` entries when present, otherwise all
`paused` entries, otherwise one want-to-read fallback; Home Clubs put the currently behind Club
first and preserve the remaining loaded order. The indicator is hidden for zero or one item. Native
page semantics expose a localized item value and an increment/decrement alternative, while
off-page card actions stay out of the accessibility tree. A single card keeps its ordinary
intrinsic layout and actions.

## Page and PageBackdrop

`Page` is the scroll/inset scaffold. It does not choose a single gap for every direct child:
independent page sections use `page-section` (40pt/dp), while forms and modal field groups use
`field-group` (24pt/dp). A section heading sits `section-content` (12pt/dp) above its card/list,
and a field label sits `label-control` (8pt/dp) above its control. The mobile horizontal inset is
20pt/dp; the bottom content inset is 112pt/dp so content clears persistent navigation and floating
actions. The scaffold always claims the full available width and height before applying those
insets. Sparse content must never reveal a navigation-host gutter at either side.

`PageBackdrop` is an optional, noninteractive top layer with exactly six modes: `none`, `home`,
`clubDetail`, `literary`, `achievements`, and `reactions`. It uses the named light/dark masters from
`assets/illustration/page-backdrop-*.png` (emitted as stable native asset names by
`assets/scripts/build-app-assets.swift`). Art is aspect-filled and clipped, occupies at most the
upper 30% of the viewport, and is fully faded by 40%; perceived line/glow opacity is capped at 8%
against the semantic page surface. Only one backdrop appears per viewport, it never changes an
opaque card surface, and it is hidden from VoiceOver/TalkBack. iOS uses solid navigation/control
chrome under Increase Contrast/Reduce Transparency; Android uses a normal image layer rather than
emulated glass. Suggested modes are home on Home, clubDetail on Club detail, literary on Account
and Shared Reading detail, achievements on Badges, reactions on Reactions, and none on forms/Library/Search/long
lists until reviewed. In light
appearance, the upper 22% is additionally a title-safe zone: the leading and center regions stay
near `surface`, with recognizable linework held to the outer edges under the same 8% ceiling.

### Reading progress card

The personal-book and owned Club-vault page editor is one continuous
`tertiary-tint-10` card. The prompt, page total, progress control and disclosure indicator do not
split into independently coloured bands. Mint is semantic here: this surface edits reading
progress, so the disclosure indicator uses `tertiary` too. Home stat values and their labels are
centered inside equal-width cells.

`statCard` is the one number-over-label tile behind the Home and Club stat strips. Given a
destination it is a single press-scaled button; without one it is plain text. Home On the go,
Want to read and Finished open the Library on their filter, Club Members opens the roster and
Club Books opens the Club book list; Pages and Days are not tappable.

The ring and bar fill follow the same reading milestones using existing palette roles: secondary
(sunset) below 25%, amber ink from 25%, primary (cobalt) from 50%, and tertiary (mint) from 75%
through completion. The ring track and progress-card background retain their existing mint roles.
The numeric page/percentage remains visible, so color is never the only progress information.
The page editor keeps the localized finish action on the trailing side of the page counter and
uses one bounded jump row in this order: -10, -5, -1, +1, +5, +10. The row uses the 7pt/dp
`page-jump-gap`, keeps the existing ghost-button border and native hit targets, colors negative
controls with semantic `error` and positive controls with semantic `tertiary`, and does not
introduce horizontal scrolling when the controls fit the available width.

### Completed personal book

The completion overlay says “Reading complete” / “Leitura concluída” and invites a rating or note.
Its centered card retains the 320pt maximum width and existing type, padding, and button tokens.
A brief capsule burst travels outward, arcs down, and fades completely over 1.2 seconds. It does
not leave particles suspended on screen. Reduce Motion removes the burst and scale entrance while
showing the same completed result and Back to book action.

After dismissal, the mint completion card shows the actual duration when available. Reread book /
Reler livro is solid; Undo completion / Desfazer conclusão is outlined. Both are full-width medium
buttons, stacked with `stack-sm` (12) spacing. Undo still requires a native confirmation naming the
reset-to-page-zero consequence.

### Library grid and Club list

`LibraryBookCard` is one geometry contract, not a collection of per-state layouts. Its standard
grid has two equal columns separated by `stack-sm` (12). Every card uses `stack-sm` (12) internal
padding, and its cover uses another `stack-sm` (12) horizontal inset, making the cover about 15%
smaller at the standard phone width. The cover slot is always 2:3: remote artwork aspect-fills and
crops inside that slot, while a typeset fallback and the loading skeleton occupy the exact same
width and height. Source-image dimensions never resize the card.

Below the cover, every card uses an exact metadata grid: two resolved `label-bold` line boxes for
the title, `micro` (4) between rows, then one resolved `label-sm` line box for the author. These are
fixed slots at the current content-size category—not content-driven minimums or `reservesSpace`
hints—so a one-line title and a wrapped title put their author, status, progress track, and card
bottom on identical horizontal guides. Reading progress, Finished, and Want to read all occupy the
same footer slot: 18pt/dp at the base content size and one uniformly scaled height at accessibility
sizes. A progress track is exactly 8pt/dp tall and fills the available footer width. The loading
skeleton uses the same cover, text, and footer slots. List covers remain 56pt/dp wide and use the
same footer-height resolver, with compact progress capped at 56pt/dp; status labels use the row's
available text width so localized Finished/Concluído remains readable at large text sizes. A genre
or date filter that removes all matches uses the shared query-empty message and Clear filters action;
the status-empty state remains when that status has no underlying books. The same Clear filters
action is reachable from the filter control itself whenever a genre or date filter is set, so a
reader does not have to reach an empty result to undo one.

The entire Club list card remains tappable without a trailing chevron. An empty collection says
“Open the club to plan your next read” / “Abra o clube para combinar a próxima leitura”; a
nonempty collection with no viewer reading says “Open the club to see its books” / “Abra o clube
para ver os livros”. Both messages can wrap naturally.

---

## Field

Text input. Height 56, `radius-input`, `surface-container-lowest`, 1px `outline-variant`
hairline. The **hairline is the only border allowed** — no leading accent stripe, no coloured
left edge.

Labels use `label-bold` and `on-surface-variant`, with `s1` (8) between label and control. Separate
field groups use `stack-md` (24), including sign-in, account creation, and Club create/settings.
Club image, description, rules, policy, and duration labels share this hierarchy. A page title and
its supporting introduction use `s1` (8).

Placeholder is an example, never a restatement of the label, and uses `on-surface-variant` for
contrast. Focused: 2px `primary`. Error: 2px `error` plus `label-sm` in `error` naming the fix.
The error row exists only while there is an error; fields never reserve an invisible helper row.
Controls grow for multiline content and accessible text. Password fields carry a visibility toggle.

---

## Chip

Pill painted at height 36 inside a 44pt hit area, `label-bold`, with 16pt horizontal padding.
Unselected: `surface-container-lowest` + hairline. Selected: `primary-fixed` fill with
`on-primary-fixed-variant` label. Selection never changes font weight, so the row does not reflow.

Chips are for **filtering and single-choice selection**. Not decoration, not tags on a card, not
hashtag genres.

Form choice groups stack one full-width choice per row with `stack-sm` (12pt/dp) internal padding
and `s1` (8pt/dp) gaps. A full-width row gives a label the measure to read on one line at every
type size, so the group needs no equal-height measuring and no accessibility reflow: it is already
one column, and the options of a rule are compared down a column the way a list is read. The mark
sits at the **trailing** edge on the row's centre line — where a list confirms its chosen row —
never beside the first line of a label, which is where a wrapping label leaves it stranded. A
selected choice reads in cobalt: `primary-fixed` behind `on-primary-fixed-variant` for both the
filled check and the label, over a 2pt/dp `primary` border in place of the unselected hairline —
the same pair the view mode toggle uses, because cobalt carries every active state. Unselected rows
keep an empty `outline` circle in the same slot, so choosing shifts no geometry and the group still
reads as pick-one.

The group is never carded. Its `headline-sm` title and any info action sit directly in the page
stack, `section-content` above the choices and `related-siblings` between choice groups, so the
block reads as a section of the form rather than a grey panel dropped inside it.

Club rule explanatory copy uses `body-md-strong` for inline topic labels at the same size and line
height as `body-md`, so emphasis survives without changing the surrounding text rhythm.

---

## View mode toggle

A compact pill with two icon-only buttons for switching between grid and list presentation. Each
button keeps a 44pt hit area; the selected button uses `primary-fixed` with
`on-primary-fixed-variant`, while the unselected button stays quiet on `surface-container-low`.
The two buttons have distinct accessibility labels and expose selection to assistive technology.
The toggle changes layout only and never changes the list's filter or sort.

---

## Switch

Track 52×32, thumb 26, 3px inset. Off `surface-container-high`, on `primary`. The thumb springs
across in 360ms; the track colour crossfades in 200ms. Label leading, control trailing, whole row
tappable.

Binary and instant. If a setting needs confirming, it is a Sheet, not a switch.

---

## Checkbox

20×20, `radius-sm` — the one non-pill control, so it reads as a checkbox at a glance. Unchecked:
hairline. Checked: `primary` fill with a white check. Multi-select only; single choice is a Chip
or a list row.

---

## Avatar

Circle, default 44. Photo, else initials on an accent pair picked from the name — fill behind,
ink for the letters — at `label-bold`. One initial under 40, two above.

No gradient ring. The ring meant "live story" and there are no stories.

---

## Status badge

`BookclubStatusBadge` is the existing non-interactive status mark: pill, `label-sm`, 12pt icon
optional, 28pt painted height. Tones map to the colour roles — `primary`, `tertiary` (progress),
`error`, `neutral` — or to an accent pair for a fact that is not a status: a rating is `amber`, a
step still to be taken is `sunset`. An accent badge is ink on its own fill at 100%, never a role
colour at low opacity.

Status badges state facts ("3 capítulos", "Lido", or "Verified"). They do not count other
people's attention and they are not achievements. A warning that something is *wrong* is `error`;
"one thing left to do" is not an error. The verified-account fact uses the `primary` tone with a
filled verification-seal icon. It must not fall back to the low-emphasis neutral badge used for an
unverified state.

## Community rating

`BookclubCommunityRating` (iOS) shows what Bookclub readers rated a book: a cobalt-tinted
(`primaryFixed` / `onPrimaryFixedVariant`) rounded rectangle, `label-sm`, 28pt minimum height,
reading "BC ★ 4.5 · 12 voters" ("1 voter" / "1 voto" for one). It is a separate element from
`BookclubStatusBadge`: the amber pill is the Google rating, so the community rating always opens with
the "BC" (Bookclub) mark and never relies on a lone star. "BC" is used instead of the full word or a book icon to save width and avoid clutter; the accessibility label still says "Bookclub". The voter count is part of the fact and is always
shown, from a single voter. It is omitted entirely when the API sends no `communityRating`, and
VoiceOver reads it as one element ("Bookclub rating 4.5 out of 5 from 1 voter"). In the club book picker it uses the `inline` style: three overlapping reader dots (primary-fixed, tertiary-container, secondary-container, `icon-sm` diameter, decorative), a primary star and the bold average, with no fill so it never shares a fill with the tonal Add button. The "BC" mark and the voter count are left out there; the count stays in the accessibility label and on the details view. It appears on the
search card, book detail, author-books sheet and club book picker. Android `BookclubCommunityRating` mirrors it with Material semantics (one merged TalkBack element, test tag `community-rating`).

## Streak calendar day marker

`components.streakCalendar` in `design-tokens.json` owns the Home reading calendar. A read day's
marker is the **reading-volume marker**, which replaces the former cover thumbnail or book count.
The level comes from the API's `pagesAdvanced` for that day: 0 pages shows no marker, 1-20 is
`some`, 21-50 is `few`, and 51 or more is `lots`
(`components.streakCalendar.readingVolumeMarker.thresholds`). The marker is 30pt/dp at every level,
so the page fan alone carries the change. Light assets sit on light surfaces and the `-dark`
assets on dark surfaces. The masters are `assets/illustration/reading-markers/book-{some,few,lots}`
with a `-dark` variant. The date number stays visible; the day cell owns interaction and its
accessibility label states the exact page count. The marker is a qualitative summary and never
the only carrier of the amount. The future/today rules are unchanged.

The streak calendar is its own Home section beneath the status card, outside Reading now. Its
header shows the serif title and "7 day streak" with no tier name (no streak text at 0; "Streak unavailable"
on failure, never 0). The month summary ("7 reading days · 126 pages") sits at the top of the card, above the month
selector, with a bottom border, and is hidden while the month is loading. An info button in the
section header opens a bottom sheet explaining the three markers (Some / More / Lots, 1-20 / 21-50 /
51+ pages); there is no legend row in the card.
A day cell renders only the reading-volume marker, derived from `pagesAdvanced` (no cover and no
count); its accessibility label is the date plus "N pages read".

**Day drawer.** Tapping a day that is today or in the past opens a bottom sheet
(`home.streak.daylog.sheet`) to log reading for that date; future days are inert. The sheet lists
the library books in progress (`home.streak.daylog.book.<id>`), shows "page A -> page B" for the
selected book in a Now -> New page card (`home.streak.daylog.preview`), and takes "pages read" only,
entered with the book-progress slider and -10/-5/-1/+1/+5/+10 jump buttons
(`home.streak.daylog.pages.value`, `home.streak.daylog.pages.slider`, `home.streak.daylog.confirm`),
capped at the pages remaining. It reuses the existing sheet, slider and primary-button components and
semantic tokens (`tertiaryTint10`, card radius); no new colors. The resulting page must exceed the
current page and not exceed the total when known. Today omits `readAt`; a past day sends `readAt` (day precision) with `readAtPrecision`.
After confirming, a message from the API `activityDayReason` shows in `home.streak.daylog.result`
and the streak and calendar refresh. Past days are catch-up only: days more than 7 days back are not
blocked by the client; the sheet shows a note that the day will probably not count, and the API
verdict (`outside_window`) decides the result message.

**Streak frame.** The card's outer frame represents the API `flameTier`. Border width (2) and
layout are identical at every tier (`components.streakCalendar.frame`), so a tier change never
shifts content. The stroke is a per-tier gradient (`components.streakCalendar.tier.*.gradient`)
with no decorative accents (retired; the accent definitions in the tokens are dormant). Nothing animates. A failed load uses the none frame
and an inline "Reading history unavailable" footer with Try again. Mirrors:
`BookclubStreakFrameStyle` (`BookclubTheme.swift`) and Android `BookclubStreakFrame` (`Theme.kt`,
drawables `streak_frame_*` converted from the same SVGs).
Mirrors: `BookclubReadingVolumeMarker` (`BookclubTheme.swift`) and Android
`BookclubReadingVolumeMarker` (`Theme.kt`).

## Achievement medallion

`BookclubAchievementMedallion` is a round illustrated object representing one reading or
Club milestone. It is a different component family from `BookclubStatusBadge`: it is not a pill,
not inline metadata, not a settings value, and never a replacement for a current status fact.
The states are `earned`, `inProgress`, and `locked`. The compact collection uses a 72pt/dp coin,
the Home feature uses one 96pt/dp coin, and the native detail sheet uses a 200pt/dp coin. Locked
art is grayscale and subdued; the lock state is announced in the tile's single VoiceOver/TalkBack
label instead of being repeated as a visible overlay.

Earned coins use the shared medallion highlight: the gradient foreground at `badge-light` opacity,
fading to `primary` at `badge-secondary-light` opacity. In-progress art keeps the next milestone
recognizable with `badge-in-progress-saturation` and `badge-in-progress-opacity`, and has no added
sheen. The decorative Home artwork uses the earned highlight treatment so the preview and detail
coin remain visually related.

The compact collection is coin-only: titles, state, and progress are revealed in the native detail
sheet after selection. The grid uses four columns at standard widths, three columns when the
content width is below `360 - 2 × 20`pt/dp, and three columns at accessibility text sizes. Every
coin remains inside a 44pt/48dp target. A detail surface includes the localized title, state,
description, applicable duration criterion or progress, earned date when available, and a fixed
close action. It is content-sized up to the available height and keeps a scroll boundary for large
text or long server copy. Spin is available through the selected coin's touch/drag gesture and
accessibility action without a visible button or hint. The selected 200pt/dp coin supports a bounded
vertical-axis turn, haptic feedback, and a directional drag that settles to a front-facing whole turn;
Reduce Motion, disabled system animators, background, and dismissal stop decorative work.

The detail title uses `headline-sm`, the state uses `label-bold`, and the description and criterion
use `body-md`. Known titles and descriptions are localized from the iOS copy source: reading
milestones describe books read across eligible origins, library milestones describe acquisitions
where each edition counts once, and duration badges use achievement-style titles with direct
reading-action criteria in simple ranges.

Home features the first earned item in catalogue order. With zero earned or an empty catalogue it
cycles full-color bundled artwork decoratively at the edge-on turn boundary while announcing only
the invitation. The collection is read-only and server-authoritative: it
does not add a claim action, ranking effect, sixth tab, coins, loot, streak-loss or shame language,
or confetti loop. A streak flame counter and Flame Tier are allowed; copy never threatens loss.

## Badge award modal

`BadgeAwardModal` is a native, session-scoped celebration for one or more newly earned server
awards. Every authenticated `GET /v1/badges` queues each item with `earnedAt != nil` and
`seenAt == nil` once, including awards earned before the current launch. The pending batch remains
queued while another sheet or finish celebration is visible. Each visible page sends the server
`POST /v1/badges/{badgeId}/seen` acknowledgement; the server's durable `seenAt` suppresses the
award across later launches. The modal uses a horizontal swipeable carousel marked by page dots
(the Home carousel dot style) instead of arrows or a visible page count, and the pager stops flush at
the first and last award with no edge overscroll. The dots form one adjustable accessibility element
that reads the localized page count and changes page through VoiceOver/TalkBack adjust actions. Each page keeps its 200pt/dp interactive medallion, title, and
award copy. The shared full-screen scrim is stationary and fades independently from the card's
bounded entrance/exit; the app advances the store only after the card has finished leaving. Done or
a background dismissal acknowledges the displayed batch. View all acknowledges the displayed batch
and then routes to the unselected Badges collection. Reduce Motion, disabled animators,
backgrounding, and cancellation leave the earned coin in its final readable state without
decorative effects.

The award heading uses `label-bold`, the badge title uses `headline-sm`, and the award body uses
`body-md`. This keeps “Badge earned” / “Medalha conquistada” secondary to the achievement itself
while preserving Dynamic Type and the existing 200pt/dp medallion.

## What’s new modal

The authenticated changelog is an in-shell release surface, not a native alert or a video sheet.
It uses the shared `surface-container-lowest` card at 92% width and 80% viewport height on a fixed
scrim, cornered at `squircle` (36) so it reads as an object rather than a box. Depth comes from the
level-3 cobalt shadow, a 3pt/dp offset under-edge and a top highlight — never a border.

Five localized page-art steps run in order. Each page's art is a transparent PNG authored at
1280x1120 that bleeds off the card's top corners and dissolves in alpha at its lower edge, so one
set of bytes fuses with the card in both themes; the copy block sits under it, led by a
`What's new · n of 5` eyebrow. A five-segment bar, not dots, fills left to right as the tour runs.

The footer carries two actions. Step one reads Dismiss / Check updates; steps two through five read
Back / Next, and the last step's primary action is Done. The primary action is solid cobalt at
weight 1.35 against the secondary's 1, and carries its trailing glyph in a nested circular well
rather than naked beside the label. Swiping moves between steps.

Dismiss and Done both write the acknowledgement, so a reader who declines the tour is never asked
about this release again. Outside tap, back gesture and swiping consume nothing, and a failed write
leaves the modal open with its error for retry.

## Club reading tape

A full-width, non-interactive strip at the top of a personal book screen when the library book
belongs to one of the viewer's Club readings. Eligibility covers every matching ClubBook in the
library, not only the Club's current Home reading: open, paused and resolved viewer readings count,
and a Club-origin want-to-read book counts while its reading projection is still absent.

The strip uses the Club's content accent pair and repeats `star · Club name · star` at one exact
`stack-sm` interval, including the animation seam. Its gap to the navigation-control row below is
`s1` (8). It is not a status badge and does not carry page progress. A `reading` personal record
runs the transform-only loop at full saturation; every other eligible state is static with the
pair at 45% saturation. Reduce Motion always stops the loop.

## Club book activity signals

Club book activity is a compact inline metadata row, not a stack of badges. It may show the
reader's own active reading, the number of readers currently on the book, and the single
`flame.fill` signal for the most active book. Signals use `label-sm`, no filled background, and
fall back from one horizontal row to a short vertical stack when the language needs more room.
They communicate shared activity, never a private score or a page target. The signals stay still
on product screens. If a future live-momentum treatment is restored, it must stop under Reduce Motion.

## Club book collection

The Club detail Books section changes presentation by collection size without changing the books,
their order, or their actions:

- Zero books uses the shared composed empty-state card with the books mark, a direct title, and copy
  explaining that the first book still needs to be added. It does not invent a broken cover or add a
  second Add-book action beside the existing floating action.
- One book renders the existing full `ClubBookRow` directly. Its cover, status, activity, Start
  reading action, most-active signal, and per-book vault route are unchanged.
- Two or more books render one cover-led button. Every Club book contributes one real `lg` cover;
  the fan grows with the collection instead of truncating after an arbitrary preview count. Every
  cover is anchored directly to the card's bottom edge and remains in collection order from left to
  right. Four-book decks form a continuous `82° / 86° / 94° / 98°` fan. Their outer covers stay
  at 90% while the two inner covers rise equally to 95%, creating a central pair without a single
  lead cover.
  Odd counts rise symmetrically from 90% at the outside to 100% at the center; five books therefore
  resolve to 90 / 95 / 100 / 95 / 90. Two covers span 64px, three span 88px, and larger collections
  distribute evenly across a 108px radius with restrained symmetric rotation.

The lower 132px of the button progressively blurs the covers, then dissolves into the card surface
with the same 55% and 80% fade stops as the launch artwork. Only the localized book count and the
plain `View books` action sit over that blend. There is no duplicated section title or branded name
inside the card.

The button opens a native bottom drawer at medium or large height. The drawer contains the exact
existing book rows at `gutter` spacing, with stable book IDs and all original navigation and mutation
behavior. When both categories have books, the drawer uses the same To read / Read tabs as the add-book
flow; the selected Read tab uses the semantic tertiary/mint treatment, while a past-read card's status
badge says Finished / Concluído. The drawer also uses the Library's grid/list switch and the same
two-column grid metrics. It never expands rows into Club detail, so following sections do not move.
Motion is limited to press feedback and the platform sheet transition, both of which inherit the
system reduced-motion setting.

## Club reading leaderboard

With two or more ClubBooks, a horizontal chip row starts with All books and then includes every
ClubBook in collection order. Filter availability describes the Club collection, not current reader
activity. A selected book with no active reader stays selectable and uses the same leaderboard card,
without an explanatory message. Every active member remains visible at zero pages and the rank marker
beside every avatar reads `0`, not an ordinal position. Those placeholder rows are neutral: no winner
artwork, gold treatment, or first-place background appears. Blocked and inactive memberships are
omitted. One-book Clubs omit the redundant chips and name that book inside the ranking card.

Non-placeholder rows remain an activity projection. Each member contributes only their most recently
started lifecycle-`active` ClubReading, so counts, the most-active signal, and standings stay
consistent while the filters remain complete. Pending and suspended Shared Reading rows never
contribute. If the All books projection has no active reader, it uses the same zeroed leaderboard
card without an additional message.

## Mode-aware Club books

The Books section owns the Club's reading mode presentation. Shared Reading is transport/domain
logic, not another visual section. Never add a second “Shared Reading” heading or a generic route
card below Books.

Free Choice retains its composed empty card, full single-book row, and multi-book cover deck.
Books, Leaderboard, Members, and reading history establish the shared 28/34 Fraunces 800
`headline-lg` section style, used across Home, personal books, vault, and Account too. All carry
header semantics. There is no collection-only Books ellipsis.
The Club's top overflow exposes View all club books only when a selected-book footer or Free
Choice deck does not already provide collection access, including zero/single collections.

When an active or scheduled round selects a book, Books renders one editorial split card:

- a prominent 28/34 book title, 16/24 author, and deadline/start fact in neutral ink; active rounds
  have no redundant reading label, while scheduled rounds retain Up next;
- unframed cover artwork spanning 60% of the card width on the right, with broad leading and
  lower fades into `surface-container-lowest`; the body follows its text height, with 16pt vertical
  and 24pt leading padding; missing artwork does not repeat the book title;
- a full-width footer with the localized count and a cobalt View all club books text action,
  without a chevron, opening the unchanged rows in the native bottom drawer;
- the card body opens the Club book for personal pages, notes, and rating; a separate
  Shared Reading action inside the card opens the round schedule, participation, and history.

At accessibility text sizes the information spans the card width, followed by a 180pt artwork
area; the count/action stack when needed. An open
advisory poll may coexist below the selected card because the poll concerns the next selection; it
does not displace the current/scheduled round.

With no active or scheduled selection, active Owner/Admin sees three 88pt-minimum action rows in
an inset tray: Choose manually, Pick randomly, Start poll. Each pairs a tinted light glyph, short
explanation, and trailing arrow island. Manual choice is one tap on one cover card, then a separate
reading-pace step. It never includes random controls. Random opens a 4.8s slow/fast/slow carousel,
lands on its preselected local winner, and celebrates before Use this book advances to reading pace.
Draw again is a secondary text action directly below Use this book. It repeats the local animation
and celebration over the same pool; the two result actions are hidden until the new draw finishes.
Only the final confirmation creates a round; closing either selection screen makes no request.

Reading pace uses illustrated 14/30/60-day calendar cards with large numerals, single-choice
indicators, descriptive copy, and a custom 1–365-day stepper. Cards use a 4pt inset rim and 28pt inner
radius inside a 32pt shell; at large text sizes they become a vertical stack.

Poll setup previews the first four distinct eligible books in collection order (or all if fewer)
and has one Open voting footer action. It has no multi-selection controls. The existing API requires
2–4 options. The open ballot gives every reader one replaceable vote, with a radio indicator on each
book. Owner/Admin's manual override and cancel actions move into the ballot overflow menu.

Without a poll, an active Member sees the “Next book still not selected” waiting card. Its restrained
hourglass and the random draw both honor Reduce Motion/system animation settings. Random reveals
its final result immediately in that mode; no motion or confetti is required to understand it.
Unknown or partial state remains readable and fails closed with a retry.

The detailed Shared Reading destination continues to own round lifecycle controls, viewer pending
selection, suspended guidance, and finalized history. A suspended row exposes Resume only from the
Club book card after the Club returns to Free Choice.

## Club book illustration

A non-interactive trailing background treatment for the first-place reading leaderboard row. It
uses the text-free `club-reading-book` illustration at low opacity, stays behind the row's own
padding and content, and is clipped to that row so it never crosses its separator. It never
competes with the reader name, rank, avatar or page count. It is used once per Club detail
surface, not as a repeated decoration on every book.

---

## Notice

An inline message block, full width, `radius-card`, tonal fill of its role, 16 padding, one
semantic leading icon (or a progress indicator), `body-md` text. The tone is explicit: an
informational state must never inherit success styling.

| Tone | Fill / foreground / icon | Use |
| --- | --- | --- |
| `info` | `primary-fixed` / `on-primary-fixed-variant` / `info.circle` | Context the reader needs before acting. |
| `error` | `error-container` / `on-error-container` / `exclamationmark.circle` | A failure that is not tied to one field. |
| `success` | `tertiary` container / `on-tertiary` / `checkmark.circle` | Confirmation that persists. |

`leading: progress` is the Notice's accessible loading variation: it uses the info/primary
surface and foreground, replaces the icon with a `ProgressView`, hides the spinner from VoiceOver,
and exposes the Notice text as one progress element. `automatic` selects the tone's icon and
`none` omits the leading mark.

Field-level errors belong on the Field. Transient confirmation is a Toast. A Notice is for
something that stays on screen.

## Toast

A transient result capsule, shown above the tab bar for the canonical short duration and replaced
when a newer result arrives. Success uses a tertiary `checkmark.circle.fill`; failure uses an error
`exclamationmark.circle.fill`. Each `show` is one
semantic event: the shared toast center both renders it and sends one VoiceOver announcement
through the platform announcer seam. The transient visual is not a second accessibility
element. Screens do not announce the same result separately. Deleting a note first opens
one native confirmation on the notes card; cancellation sends nothing. Only a successful save
removes the confirmed occurrence. Failure preserves the note and shows an explicit failure toast
as well as the recoverable inline error. Android uses the shared Material snackbar for these events.

---

## Sheet

The primary modal surface. Bottom-anchored, `radius-card` on the top corners only,
`level-2`, drag handle, scrim at 32% `on-surface`.

Two native surfaces are sanctioned alongside it and must be used where they fit:

- **Confirmation dialog** — the native platform confirmation, for a single destructive
  decision with no input. On iOS this is `.confirmationDialog`. **Attach it to the
  control that triggers it**, so the platform anchors it there; one attachment per
  presentation flag, and for a trigger repeated in a list, attach to the enclosing card
  rather than to every row. The platform decides the presentation — a bottom action
  sheet on older systems, an anchored bubble from iOS 26 — and it decides whether a
  Cancel row is drawn; do not fight either. Use it when the choice is "do this
  irreversible thing, or don't". Never use it when the user must type, choose from a
  list, or read more than two lines of explanation — that is a Sheet.
- **Overflow menu** — a native platform menu anchored to its trigger. On iOS this is
  `Menu`. Use it for 3–8 navigational or state-changing actions hanging off a single
  `ellipsis` control. Destructive items use the platform destructive role so the whole
  row goes red, not just the icon.

A **hand-built card presented in a popover is not a sanctioned surface.** It cannot
anchor reliably, it double-draws chrome and shadow, and it clips at the screen edge.
If you find one, replace it with `Menu`.

Content is a title at `headline-md`, body, then actions stacked full-width — solid first,
`text` cancel below. A utility-only dismissal may instead be an accessible X in the header, as in
Club reading setup. Height is content-driven up to 90% of the screen, then it scrolls internally;
layout spacers never manufacture empty height between copy and its action. A sheet whose content
grows after an async result expands to reveal that result. Slides in over 360ms; instant under
reduce motion.

The member-action sheet is the compact exception with a fixed/content-sized presentation. Its
title and member name have safe top spacing, all available actions share one card, and Remove is a
full-width `error-container` row with `on-error-container` icon and label. It does not scroll or
bounce while the content fits, while real overflow remains reachable at accessibility text sizes.

A sheet that hosts controls whose height changes with state, such as the partial-date picker, must
not rely on a half-height detent: iOS presents it at the large detent only, and Android expands it
fully, so Save is never clipped and the sheet never grows after it opens.

Destructive confirmation always names the object: "Excluir sua conta?" — not "Tem certeza?".

---

## Partial-date picker

One control for a date the reader may know only roughly. A Day, Month, Year segmented selector sits
above the control that fits the precision (date picker, month and year wheels, or a year wheel); it
is always visible and starts on today. A title names the date above the control, so a long label
wraps as text instead of clipping inside a button. A small "Reading date" ("Data de leitura") section
header, with the info button (44pt/48dp, accessible label) beside it, sits directly under any quick
adjust row and separates it from the date selection; the button opens a sheet that explains what is
stored for unknown, day, month and year, with those words in the strong body weight. Below the
controls, a row with a check indicator and the label "Reading date unknown" ("Data de leitura
desconhecida") is the only way to save no date. While it is selected the selector and date controls
are disabled and dimmed with the disabled opacity token (reported as disabled to VoiceOver and
TalkBack); unchecking the unknown row re-enables them. Unknown
sends no date and no precision; a date sends the first day of the period plus its precision. The
control never shows a "not set" off state and never converts today into another day.

---

## Tab bar

Pinned bottom chrome: iOS native material under the canonical 72% `surface-container-lowest`
overlay, or the opaque surface when Reduce Transparency/increased contrast is enabled; Android
uses the opaque Material surface. Both have a hairline top edge and five equal items. Each item uses
a tokenized symbol slot above `label-sm`. Active is `primary`; inactive is
`on-surface-variant`. The active item has a `primary-tint-10` capsule and swaps to the filled SF
Symbol twin. A matched-geometry spring moves the capsule and the symbol receives the platform
bounce; both transitions disappear under Reduce Motion. Selection produces light haptic feedback.

The destinations, in order, are Home, Library, Clubs, Search, and Account. Every tab press clears
the shared pushed-route path. Pressing the already-selected tab therefore returns it to its root;
cross-tab routing first selects the owning tab and then pushes its destination.

---

## Progress bar

Track 8 tall, pill, `surface-container-high`. Fill `tertiary` — reading progress is the one place
mint appears. Optional `label-bold` label and a right-aligned `%` in tabular figures so the number
never shifts the row.

Fill animates over 360ms on change and never loops. No gradient fill: that variant existed for
Sprints, which do not ship.

---

## Book cover

The one place art beats decoration, never geometry. `radius-cover` 4 — sharp corners, because
rounding someone's cover art crops the design. Height-to-width ratio 1.5 (a 2:3 slot), `level-1`,
and one of four widths: **lg 136** (the book's
own screen), **hero 116** (the focused reading card), **md 84** (library grid and club rows), and
**sm 56** (inline lists). A screen shows at most one lg or hero cover.

Cover art runs to its own edge, so a pale cover would dissolve into the card behind it: the cover
carries a 0.5px `on-surface` 10% edge. That is the art exception to "cards never get a border",
and it applies to nothing else.

Remote art aspect-fills and clips inside the declared cover slot. Intrinsic image dimensions never
change the slot's measured width or height.

Without art: an accent fill with the title typeset in that pair's ink at `label-bold`, wrapped,
clipped at four lines. The pair comes from the title, so a book keeps its colour across screens
and launches, and a shelf of art-less books reads as a shelf instead of a spreadsheet. **Not** a
gradient placeholder — a gradient placeholder in a grid of real covers is the most visible
generated-looking surface in a reading app.

A surface **behind** a typeset cover takes the next pair, never the cover's own — see Accents.

For a book that does not exist yet — a club that has not chosen one — the slot is still drawn, as
`surface-container-high` with a single 20px glyph and no shadow. An absent cover that collapses to
nothing drags the row's text left and makes a list of clubs look broken.

Title and author render as caption text under the cover, never over it.

---

## Section header

A title over a group of content: `headline-lg` (28/34, Fraunces 800), `on-surface`, sentence case, sitting 12
above what it labels. When useful, an optional trailing count follows the title in `label-sm` at 60%
opacity with `s1` spacing. An optional trailing `text` button remains available; a section header is
not a toolbar.

**Never uppercase and never tracked out.** That device belongs to marketing pages; see
`foundations.md`.

---

## Empty state

What a surface says when it holds nothing yet: a `Card`, an optional glyph tile or dedicated
illustration, a title at `headline-sm`, one or two lines of `body-md` in `on-surface-variant`, and
at most two actions — one `solid`, one `text`.

The glyph tile is 48 square at `radius-sm`, an accent fill with the glyph in that pair's ink at
22pt. It is the one decorative mark in the system, and it exists because a screen of grey cards
saying "nothing here yet" is the most joyless thing a reading app can show a teenager. One tile
per empty state, and the glyph names the missing thing — books for a library, people for a club. A
dedicated illustration replaces the glyph tile and is the card's top-section backdrop: full card
width, 160pt/dp tall, clipped to the card's rounded top, shown at 60% opacity and faded into the
card surface (`surface-container-lowest`) by its bottom edge. The title starts below the band, so
copy never sits on artwork in light, dark, large text or right-to-left layouts. It is decorative
and hidden from assistive technology.

Home's empty club and empty reading cards use the side-art variant instead: no glyph tile and no
top band, so the title sits at the card's top inset. A 3:2 illustration fills the card's trailing
side at 55% opacity (`emptySideArt`; `emptySideArtDark` in dark mode), is clipped to the card's
rounded corners, and fades in horizontally from the leading edge (transparent at 50% of the card
width, opaque at 88%) so copy stays on a clean surface. The club art is 118% of the card height,
trailing-aligned and anchored 30% down its overflow so the two readers on the right show; the
reading art is 135% of the card height, starts 60pt/dp from the leading edge and is anchored 80%
down so the open book is not cropped. Both arts use cover sizing: if the card is wider than the
art (tablet, landscape) the art grows so it always reaches the trailing edge. It is decorative and hidden from assistive technology.

The title says what is missing, the body says what the feature is for, the action starts it. No
apology, and never a full-width gradient pill. An empty state that cannot be acted on is a Notice
instead.

---

## Settings group

A titled group of rows on one `Card`: `Section header` above, rows inside, separated by an
`outline-variant` hairline at 60%, inset to the row's leading padding. No gap between rows, no
card per row.

A settings screen is a list of facts and switches. Drawing each one as its own panel makes finding
anything harder, so grouping is the component and the group's title is the only heading.

---

## Settings row

One row inside a `Settings group`. Minimum height 44. Title at `body-md` medium leading, an
optional note under it at `label-sm` in `on-surface-variant`, and a trailing slot: a value at
`body-md` in `on-surface-variant`, a control, or a spinner.

| Role | Title colour | Chevron |
| --- | --- | --- |
| `normal` | `on-surface` | Only when the row opens something. |
| `action` | `primary` | Never — the title *is* the action. |
| `destructive` | `error` | Never. |

The note carries the truth the row cannot: what deleting removes, or what has to happen before
this row will work. It is **not** a place to explain the product's own gaps — "you cannot edit
this yet" and "this is stored locally" are notes about the build, not about the reader's account,
and they do not ship. A row with nothing true to add carries no note. A row that is not tappable gets no chevron. Choices — language, theme —
put their options **under** the title rather than squeezing chips onto the trailing edge.

---

## App icon picker

A single-choice row inside the Account Preferences `Settings group`. It presents the six approved
Nookling icon masters in a three-column grid, dropping to two columns at accessibility text sizes.
Each option keeps a square preview with the `small` radius and a short localized `label-sm` name.

The selected option receives a `primary-fixed` tonal mat plus a visible checkmark and selected
assistive-technology semantics. The checkmark is required: artwork colour is never the only state
signal. The whole preview-and-label cell is one target and uses the standard 98% press response.
The grid stays inside the group's one opaque card; individual icon choices do not become cards and
do not add borders or shadows.

---

## Search field

A `Field` in one line: pill, height 56, leading 17px glyph in `on-surface-variant`, hairline. No label above it — the placeholder names what is searchable ("Título ou
autor"), and a clear button appears only once there is text.

Search is a destination, not a filter: within a list, that is a `Chip` row.

---

## Removed

For the record, so nobody re-adds them:

- **InteractionCard** — a feed post. There is no feed.
- **Tooltip**, **Select** — pointer and desktop patterns. Native uses a Sheet or a Field.
- **Tabs** (segmented, in-content) — folded into Chip.
- **IconButton** — a Button with no label; use `text`/`tonal` at `sm` with an accessibility label.
- **Icon** — belongs to whatever icon set lands. See `foundations.md`.


## Loading skeletons

Initial data loading reserves the layout of the content it replaces. The shared text primitive
uses the relevant typography line box and Dynamic Type/font scale. Covers retain their actual
aspect ratio and size; card padding, section spacing, collection footers, and control slots match
the loaded component. There is no generic fixed-height blank-card skeleton.

Home has four stat cells, section headings, the reading cover/title and progress dial, then a Club
card. Library supports both grid and list with filter placeholders and the same cover insets and
status slots. Clubs and search use distinct row structures; search includes its detail and add
controls, while the Club picker uses its own add layout. Club detail includes identity, stats,
Books, leaderboard, and member rows. The selected shared book reserves its right blend and footer.
Vault reserves its book header, verdict, and member notes; invitations reserve one divided list.
Personal-book and Shared Reading detail use their own content skeletons on cold entry.

Skeleton groups are noninteractive and expose one localized loading description to assistive
technology. iOS uses a subtle, clipped shimmer that stops under Reduce Motion; Android placeholders
are static. Known content stays visible during refresh and mutation. Errors terminate initial
loading, and a failed refresh preserves valid content. Launch/session restoration, auth confirmation,
pagination, and individual writes keep their scoped progress indicators.

The route-by-route audit and screenshot inventory are in `docs/product/loading-states.md`.
