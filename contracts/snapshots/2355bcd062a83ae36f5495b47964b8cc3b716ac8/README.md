# Bookclub API contract

bookclub-api-v1.openapi.json is the byte-for-byte OpenAPI snapshot consumed by
the native clients. It is refreshed only from an explicitly named backend
revision.

## Provenance

- Backend repository: LuizHumphries/bookclub-api
- Source revision: 2355bcd062a83ae36f5495b47964b8cc3b716ac8
- Source ref at synchronization (informational only): verified deployed staging revision
- Source path: openapi/v1/openapi.json
- Deployment: dpl_3M4uPXM96ScvvpyZFpsYGKWsrQsE, environment bookclub-api-staging, state READY
- Synchronized at (UTC): 2026-09-05T17:47:59Z
- Snapshot SHA-256: 4f52d213008ad2a5c60475a5bda53aed46fd155334be0e6437238a2fe4c7f102

The refresh command for this snapshot is:

```sh
./scripts/contracts/sync-bookclub-api.sh --backend-checkout ../bookclub-api --source-revision 2355bcd062a83ae36f5495b47964b8cc3b716ac8
```

The backend "main" branch may differ from the deployed revision. This snapshot
follows the explicit source revision above and must not be replaced by an older
moving branch. The synchronization script never uses the protected runtime
documentation endpoint and never prints or stores bearer tokens, documentation
passwords, invitation tokens, or authentication link tokens.

Run ./scripts/contracts/check-bookclub-api.sh after refreshing to validate
the committed transport contract without network access.
