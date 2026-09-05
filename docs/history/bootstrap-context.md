# Historical bootstrap context

This record preserves the original repository bootstrap sequence from
`CONTEXT.md`. It is historical and does not add prerequisites to current work.

The initial sequence created independent iOS and Android build roots, imported
the pinned OpenAPI artifact, added platform guidance and checks, selected a
measured handwritten or generated transport strategy, and established debug /
staging base URL configuration. Each stage originally ended when both platform
implementations met the same acceptance criteria, unless a tracked decision
scoped it to one platform.

The staged delivery sequence covered repository foundation; transport and
account lifecycle; personal library and reading; clubs; and the release
boundary. Its completion criteria required both native implementations to meet
the shared acceptance criteria, secure token handling, contract-traceable
transport, parity for the supported MVP, and release builds without development
transport exceptions or operational secrets. Keep current acceptance criteria
with the relevant product and platform documentation rather than this history.

The original first Codex task was:

```text
Bootstrap the native phase of the Bookclub application monorepo described in
CONTEXT.md. Read the entire file first. Create independent Swift/SwiftUI and
Kotlin/Jetpack Compose application roots under app-ios/ and app-android/, add
the root and nested agent guidance, import the pinned OpenAPI contract, and
establish the smallest build and test checks for each platform. Reserve
app-web/ in the documented repository architecture, but do not scaffold it
until web implementation begins. Do not implement product screens yet. Run a
short OpenAPI client-generation spike for both native platforms, report the
output quality and maintenance tradeoffs, then record the selected contract
strategy as a decision. Keep credentials out of the repository and verify a
clean checkout workflow before finishing.
```

Current tasks use the task-scoped reading map in `CONTEXT.md` and the nested
platform guidance instead of this historical bootstrap prompt.
