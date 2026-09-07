# Bookclub API contract

bookclub-api-v1.openapi.json is the byte-for-byte OpenAPI snapshot consumed by
the native clients. It is refreshed only from an explicitly named backend
revision.

## Provenance

- Backend repository: LuizHumphries/bookclub-api
- Source revision: 0aecccb83814d320ccd9031ef8013b81ddd888db
- Source ref at synchronization (informational only): deployed revision (full SHA; no moving ref)
- Source path: openapi/v1/openapi.json
- Deployment: GitHub deployment `6302720036`, status `success`, environment `Production – bookclub-api-staging`; live `GET /v1/badges` probe returned the documented `401 UNAUTHORIZED` envelope
- Synchronized at (UTC): 2026-09-07T06:31:46Z
- Snapshot SHA-256: 321f2470b65c00e0340d258386fb6f8cdf7a45f8f7652b6c2b17a591e55124e7

The refresh command for this snapshot is:

```sh
./scripts/contracts/sync-bookclub-api.sh --backend-checkout ../bookclub-api --source-revision 0aecccb83814d320ccd9031ef8013b81ddd888db
```

The backend "main" branch may differ from the deployed revision. This snapshot
follows the explicit source revision above and must not be replaced by an older
moving branch. The synchronization script never uses the protected runtime
documentation endpoint and never prints or stores bearer tokens, documentation
passwords, invitation tokens, or authentication link tokens.

Run ./scripts/contracts/check-bookclub-api.sh after refreshing to validate
the committed transport contract without network access.
