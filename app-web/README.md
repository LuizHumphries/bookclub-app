# Bookclub web handoff

This is the intentionally small static surface for `readingbookclub.app`.

- `/` is a legitimate, brand-aligned landing page served from `public/index.html`.
- `/email/bookclub-update-hero.gif`, `/email/apple-official-v2.png`, and `/email/google-play.png` are stable sender-domain asset paths for the release email.
- `apple-official-v2.png` is the supplied official Apple knowledge-graph PNG (302×302 RGB); the generator preserves it byte-for-byte. The versioned name avoids stale immutable image-proxy caches.
- `/download/ios` and `/download/android` redirect to the current staging distribution links.

The project is not deployed by this change. After the production Vercel project is attached to
`readingbookclub.app`, update the Resend template image URLs to the stable `/email/...` paths and
the two download links to the `/download/...` paths.
