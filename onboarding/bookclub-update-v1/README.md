# Bookclub update v1

Vertical, silent, localized “What’s new” release video for the first Bookclub onboarding
release. The composition is 1080×1920 at 30 fps and runs for 18 seconds. It uses the product's
Fraunces and Plus Jakarta Sans fonts. The five page illustrations are drawn from the product's own
tokens rather than captured, so no full-screen screenshot is shipped as a release asset.

## Render

```sh
npm install
npm run typecheck
npm run render:release
```

`render:release` is deterministic: it renders `BookclubUpdatePage1–5` for both locales into
`out/artwork`, mirrors those exact PNG bytes into `public/artwork`, iOS, and Android, verifies
SHA-256 parity, then renders the two MP4 previews. Run `npm run render:all` only when you need to
refresh the MP4s without refreshing native artwork.

The two output files are deliberately named for preview/export use:

- `out/bookclub-update-v1-en-US.mp4`
- `out/bookclub-update-v1-pt-BR.mp4`

The `BookclubEmailHero` composition is a silent 720×480, 12 fps, 2-second looping GIF for email.
It uses a 64-colour palette so the shipped output stays below 2.5MB while preserving the same
bear illustration and subtle motion. Render it with `npm run render:email-hero`; the output is
`out/bookclub-update-email-hero.gif`.

The native release UI bundles the ten page-art PNGs rendered by the `BookclubUpdatePage*`
compositions. They are authored at 1280×1200 on a **transparent** ground and their lower edge falls
off in alpha, so the native card paints behind them and one set of bytes fuses with the card in both
light and dark. The `ModalPreview` composition renders that native geometry on a light and a dark
surface side by side; it is a working preview, never a shipped asset.

The server-backed `lastPresentedChangelogSequence` marker is written by the opening page's Dismiss
action and by the final Done action alike, so a reader who declines the tour is not asked again.
Outside tap, back gesture and partial progress never claim the update, and a failed request stays
retryable.

## Source stills

`public/stills` contains eight cropped, feature-specific source states: notes, Club rules, rating,
and localized home surfaces. Only the home crops are still used, as the blurred backdrop behind the
modal in the video; they are copied from `docs/product/visual-baselines/ios` and should be
regenerated when those baselines materially change. `public/artwork` contains the twelve
rendered page PNGs (one for each step and locale), plus a byte-identical copy of the
`first_club_joined` badge master from `assets/illustration/badges/first_club_joined.png` used by
the editorial membership composition. Do not add full-screen screenshots to these directories.
