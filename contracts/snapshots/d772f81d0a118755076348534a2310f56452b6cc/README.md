# Bookclub API contract

bookclub-api-v1.openapi.json is the byte-for-byte OpenAPI snapshot consumed by
the native clients. It is refreshed only from an explicitly named backend
revision.

## Provenance

- Backend repository: LuizHumphries/bookclub-api
- Source revision: d772f81d0a118755076348534a2310f56452b6cc
- Source ref at synchronization (informational only): deployed staging revision
- Source path: openapi/v1/openapi.json
- Deployment: 6211907880, environment Production - bookclub-api-staging, state success
- Synchronized at (UTC): 2026-09-01T23:07:55Z
- Snapshot SHA-256: b008cded170c8fa4eff3b5049d88620e542c5de2e603267a2cbc61cace2f2bae

The refresh command for this snapshot is:

```sh
./scripts/contracts/sync-bookclub-api.sh --backend-checkout ../bookclub-api --source-revision d772f81d0a118755076348534a2310f56452b6cc
```


The backend "main" branch may differ from the deployed revision. This snapshot
follows the explicit source revision above and must not be replaced by an older
moving branch. The synchronization script never uses the protected runtime
documentation endpoint and never prints or stores bearer tokens, documentation
passwords, invitation tokens, or authentication link tokens.

Run ./scripts/contracts/check-bookclub-api.sh after refreshing to validate
the committed transport contract without network access.
