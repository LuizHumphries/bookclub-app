# Bookclub API contract

bookclub-api-v1.openapi.json is the byte-for-byte OpenAPI snapshot consumed by
the native clients. It is refreshed only from an explicitly named backend
revision.

## Provenance

- Backend repository: LuizHumphries/bookclub-api
- Source revision: f5b9e2f5dbbe133e4faa40ca1ab618ec3b96a170
- Source ref at synchronization (informational only): deployed revision (full SHA; no moving ref)
- Source path: openapi/v1/openapi.json
- Deployment: Not supplied by this synchronization run
- Synchronized at (UTC): 2026-10-07T21:39:13Z
- Snapshot SHA-256: 05970b1e88afec59eb76dd188d555ce1516db98baf2cf388a2ebffc28754cf4b

The refresh command for this snapshot is:

```sh
./scripts/contracts/sync-bookclub-api.sh --backend-checkout ../bookclub-api --source-revision f5b9e2f5dbbe133e4faa40ca1ab618ec3b96a170
```

The backend "main" branch may differ from the deployed revision. This snapshot
follows the explicit source revision above and must not be replaced by an older
moving branch. The synchronization script never uses the protected runtime
documentation endpoint and never prints or stores bearer tokens, documentation
passwords, invitation tokens, or authentication link tokens.

Run ./scripts/contracts/check-bookclub-api.sh after refreshing to validate
the committed transport contract without network access.
