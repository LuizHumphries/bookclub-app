# Bookclub API contract

bookclub-api-v1.openapi.json is the byte-for-byte OpenAPI snapshot consumed by
the native clients. It is refreshed only from an explicitly named backend
revision.

## Provenance

- Backend repository: LuizHumphries/bookclub-api
- Source revision: 6a006c8db1ab4be8fa9a0305fed88728da23f774
- Source ref at synchronization (informational only): deployed revision (full SHA; no moving ref)
- Source path: openapi/v1/openapi.json
- Deployment: Not supplied by this synchronization run
- Synchronized at (UTC): 2026-09-09T21:13:21Z
- Snapshot SHA-256: 70378ef0367a2422168995519fc5845880ce6da4e6a0b247807f49dd8228c51c

The refresh command for this snapshot is:

```sh
./scripts/contracts/sync-bookclub-api.sh --backend-checkout ../bookclub-api --source-revision 6a006c8db1ab4be8fa9a0305fed88728da23f774
```

The backend "main" branch may differ from the deployed revision. This snapshot
follows the explicit source revision above and must not be replaced by an older
moving branch. The synchronization script never uses the protected runtime
documentation endpoint and never prints or stores bearer tokens, documentation
passwords, invitation tokens, or authentication link tokens.

Run ./scripts/contracts/check-bookclub-api.sh after refreshing to validate
the committed transport contract without network access.
