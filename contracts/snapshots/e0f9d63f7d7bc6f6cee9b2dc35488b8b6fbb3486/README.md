# Bookclub API contract

bookclub-api-v1.openapi.json is the byte-for-byte OpenAPI snapshot consumed by
the native clients. It is refreshed only from an explicitly named backend
revision.

## Provenance

- Backend repository: LuizHumphries/bookclub-api
- Source revision: e0f9d63f7d7bc6f6cee9b2dc35488b8b6fbb3486
- Source ref at synchronization (informational only): deployed revision (full SHA; no moving ref)
- Source path: openapi/v1/openapi.json
- Deployment: Not supplied by this synchronization run
- Synchronized at (UTC): 2026-10-06T03:54:58Z
- Snapshot SHA-256: 23e95d96bbfb1a14d61e3c1410811d20247b87538c833722e4c4c28cc08034e8

The refresh command for this snapshot is:

```sh
./scripts/contracts/sync-bookclub-api.sh --backend-checkout ../bookclub-api --source-revision e0f9d63f7d7bc6f6cee9b2dc35488b8b6fbb3486
```

The backend "main" branch may differ from the deployed revision. This snapshot
follows the explicit source revision above and must not be replaced by an older
moving branch. The synchronization script never uses the protected runtime
documentation endpoint and never prints or stores bearer tokens, documentation
passwords, invitation tokens, or authentication link tokens.

Run ./scripts/contracts/check-bookclub-api.sh after refreshing to validate
the committed transport contract without network access.
