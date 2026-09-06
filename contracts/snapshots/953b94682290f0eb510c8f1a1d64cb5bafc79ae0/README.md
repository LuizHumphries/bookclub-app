# Bookclub API contract

bookclub-api-v1.openapi.json is the byte-for-byte OpenAPI snapshot consumed by
the native clients. It is refreshed only from an explicitly named backend
revision.

## Provenance

- Backend repository: LuizHumphries/bookclub-api
- Source revision: 953b94682290f0eb510c8f1a1d64cb5bafc79ae0
- Source ref at synchronization (informational only): deployed revision (full SHA; no moving ref)
- Source path: openapi/v1/openapi.json
- Deployment: dpl_AY47vE4tzhfQEDucZGM7bBcCHHjP, environment bookclub-api-staging, state READY
- Synchronized at (UTC): 2026-09-06T22:35:22Z
- Snapshot SHA-256: c388477cca0a5ebc1345abed983ea49867f008168674062776bbb86dc85d5218

The refresh command for this snapshot is:

```sh
./scripts/contracts/sync-bookclub-api.sh --backend-checkout ../bookclub-api --source-revision 953b94682290f0eb510c8f1a1d64cb5bafc79ae0
```

The backend "main" branch may differ from the deployed revision. This snapshot
follows the explicit source revision above and must not be replaced by an older
moving branch. The synchronization script never uses the protected runtime
documentation endpoint and never prints or stores bearer tokens, documentation
passwords, invitation tokens, or authentication link tokens.

Run ./scripts/contracts/check-bookclub-api.sh after refreshing to validate
the committed transport contract without network access.
