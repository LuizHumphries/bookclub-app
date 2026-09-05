# Bookclub apps

Native Bookclub clients in one repository:

- `app-ios/` — the current SwiftUI product and authority for user-visible behavior.
- `app-android/` — the Kotlin/Jetpack Compose port.
- `contracts/` — the versioned OpenAPI transport authority.
- `docs/product/` and `fixtures/product/` — generated/reviewed cross-platform parity artifacts.
- `design-system/` — a porting mirror of the values and component behavior implemented by iOS.

Start with `CONTEXT.md`, then the relevant platform `AGENTS.md`. Run the cross-platform static audit
from the repository root:

```sh
scripts/parity/check-product-parity.sh
```

Platform build commands stay inside their application directories. The Android foundation is
executable, but the remaining feature work is tracked explicitly in `docs/product/screen-matrix.md`;
do not describe Android as fully 1:1 until every row has an implementation and approved baseline.

Private friend distribution is documented in `docs/release/staging-distribution.md`. It covers the
signed iOS TestFlight archive, secure Android upload signing, Play testing tracks, store metadata,
and the server-side association files required for authentication and invitation links.

The [privacy publication package](docs/legal/README.md) contains the Brazil-first Portuguese
privacy/deletion drafts, implementation evidence, researched store requirements, and outstanding
facts needed before publishing and connecting the policy to both apps.
