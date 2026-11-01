# Bookclub API contract

bookclub-api-v1.openapi.json is the byte-for-byte OpenAPI snapshot consumed by
the native clients. It is refreshed only from an explicitly named backend
revision.

## Provenance

- Backend repository: LuizHumphries/bookclub-api
- Source revision: 34e40d7c4af08003b12bc29b72f65d7ea6139760
- Source ref at synchronization (informational only): codex/0.9.5-dependency-fixes
- Source path: openapi/v1/openapi.json
- Deployment: Not supplied by this synchronization run
- Synchronized at (UTC): 2026-11-01T05:58:50Z
- Snapshot SHA-256: df68e5c8f8b8a22c949079941cd6414558570b27365c265e55097d3980b59856

The refresh command for this snapshot is:

```sh
./scripts/contracts/sync-bookclub-api.sh --backend-checkout ../bookclub-api --source-revision 34e40d7c4af08003b12bc29b72f65d7ea6139760
```

The backend "main" branch may differ from the deployed revision. This snapshot
follows the explicit source revision above and must not be replaced by an older
moving branch. The synchronization script never uses the protected runtime
documentation endpoint and never prints or stores bearer tokens, documentation
passwords, invitation tokens, or authentication link tokens.

Run ./scripts/contracts/check-bookclub-api.sh after refreshing to validate
the committed transport contract without network access.
