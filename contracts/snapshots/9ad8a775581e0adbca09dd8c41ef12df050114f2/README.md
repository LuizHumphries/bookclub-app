# Bookclub API contract

bookclub-api-v1.openapi.json is the byte-for-byte OpenAPI snapshot consumed by
the native clients. It is refreshed only from an explicitly named backend
revision.

## Provenance

- Backend repository: LuizHumphries/bookclub-api
- Source revision: 9ad8a775581e0adbca09dd8c41ef12df050114f2
- Source ref at synchronization (informational only): deployed revision (full SHA; no moving ref)
- Source path: openapi/v1/openapi.json
- Deployment: Not supplied by this synchronization run
- Synchronized at (UTC): 2026-10-24T22:50:57Z
- Snapshot SHA-256: 66545a773f125c913e9806601670d9c0b90987debd687b54dbf7a64056705e1a

The refresh command for this snapshot is:

```sh
./scripts/contracts/sync-bookclub-api.sh --backend-checkout ../bookclub-api --source-revision 9ad8a775581e0adbca09dd8c41ef12df050114f2
```

The backend "main" branch may differ from the deployed revision. This snapshot
follows the explicit source revision above and must not be replaced by an older
moving branch. The synchronization script never uses the protected runtime
documentation endpoint and never prints or stores bearer tokens, documentation
passwords, invitation tokens, or authentication link tokens.

Run ./scripts/contracts/check-bookclub-api.sh after refreshing to validate
the committed transport contract without network access.
