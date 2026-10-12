# Bookclub web handoff

This is the intentionally small static surface for `readingbookclub.app`.

- `/` is a legitimate, brand-aligned landing page served from `public/index.html`.
- `/email/bookclub-update-hero-v2.jpg`, `/email/apple-icon.png`, and `/email/google-play.png` are stable sender-domain asset paths for the release email.
- The older `/email/bookclub-update-hero.gif` remains available for legacy links, but the 0.8.0 release used the sharper `bookclub-update-hero-v2` artwork, web-optimized as a 1200×800 JPEG.
- `apple-official-v2.png` is a byte-for-byte copy of the downloaded `assets-source/applelogo.png` PNG. The stable output name avoids changing the Resend URL.
- `apple-icon.png` is a 128px email-safe crop of that same downloaded Apple mark, composited onto the Bookclub store-card color so transparent previews do not render a distracting white tile. The original download remains preserved as `apple-official-v2.png`.
- `google-play.png` is a byte-for-byte copy of the downloaded `assets-source/google-play.png` PNG extracted from `google-play-vector-logo-seeklogo.zip`; the generator does not redraw or rasterize the mark.
- `email-drafts/bookclub-0-9-update.{html,txt}` is the unsent 0.9 release email draft (reuses the reading-calendar hero until a 0.9 hero exists).
- `/download/ios` and `/download/android` redirect to the current staging distribution links.
- `/privacy/` and `/delete-account/` are legal-page review routes. Both currently show a
  prominent draft notice and `noindex`; do not publish or use them in a store listing until the
  open facts in `../docs/legal/README.md` are resolved and the pages are verified.

The production site is deployed on Vercel at `https://readingbookclub.app`. Deploy with
`vercel --prod` from this directory after running the smoke check.
