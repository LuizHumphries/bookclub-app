# Reactions artwork generation report

> Superseded concept record. This file describes an earlier reaction-symbol collage and is not the
> current master. The shipped `assets/illustration/club-reactions-card.png` is the single cohesive
> still-life documented in `assets/illustration/reactions-generation-report.md`; it has no discrete
> reaction chips or avatars. The card receives no recent-reaction data, so both native clients use
> the decorative illustration path and keep the localized `See all` navigation pill.

The shared master at `assets/illustration/club-reactions-card.png` was produced with the
built-in image editor from the prior reactions illustration. The edit preserved the cozy
book-room composition (open book, lamp, plants, cat, and navy room) while replacing the
smiley/film-strip/postcard collage with luminous page ribbons, small hearts, question shapes,
and sparkles. The source is a text-free 2:3 RGB PNG with no people, logos, UI, watermark, or
purple treatment; the upper-middle horizontal band remains suitable for the wide card crop.

`assets/scripts/build-app-assets.swift` is the only derivative path. It emits the unchanged
`ClubReactionsCard` / `club_reactions_card` card assets and derives paired 853x1844
`page-backdrop-reactions-light.png` and `page-backdrop-reactions-dark.png` phone compositions
from the master using the shared light `#F8F9FA` and dark `#121416` terminal surfaces. The
derived art is restrained to the existing 8% perceived-opacity ceiling and fades before the
runtime 40% backdrop clip boundary; neither platform contains a hand-edited backdrop copy.
