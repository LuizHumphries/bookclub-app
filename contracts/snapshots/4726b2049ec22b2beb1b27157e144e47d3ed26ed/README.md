# Bookclub API contract

`bookclub-api-v1.openapi.json` is the byte-for-byte OpenAPI snapshot consumed by
the native clients. It was copied from the exact backend revision deployed to
the staging API, not from the older backend `main` branch.

## Provenance

- Backend repository: `LuizHumphries/bookclub-api`
- Source revision: `4726b2049ec22b2beb1b27157e144e47d3ed26ed`
- Source ref at synchronization: deployed Staging revision (full SHA; no moving ref)
- Source path: `openapi/v1/openapi.json`
- Deployment: GitHub deployment `6054100477`, environment `Production – bookclub-api-staging`, state `success`
- Deployment SHA: `4726b2049ec22b2beb1b27157e144e47d3ed26ed`
- Synchronized at (UTC): `2026-08-24T05:34:28Z`
- Snapshot SHA-256: `cb58d7ca40f11bc002077f170f34bd98f5a22c0bd8f97dca734de4986292251b`

The backend `main` branch is currently five commits behind this deployed
revision. That branch difference is recorded here for provenance; it is not a
reason to replace this snapshot with the older contract. The full deployment
SHA above is authoritative; `dev` is not an application branch or a contract
source selector.

The staging `/v1/health` endpoint returned HTTP 500 while this snapshot was
being prepared. That is an integration/QA concern for Ticket #08, not a reason
to alter a deterministic contract artifact.

## Refreshing the snapshot

Use an explicit backend checkout and full revision. The synchronization script
asserts that the checkout resolves to the requested revision before it writes
the JSON and metadata:

```sh
./scripts/contracts/sync-bookclub-api.sh \
  --backend-checkout ../bookclub-api \
  --source-revision 4726b2049ec22b2beb1b27157e144e47d3ed26ed
```

The script uses the checked-in source artifact only. It never uses the protected
runtime documentation endpoint and never prints or accepts bearer tokens,
documentation passwords, invitation tokens, or authentication link tokens.

After a refresh, verify the source and snapshot are byte-identical and run the
offline contract check:

```sh
cmp ../bookclub-api/openapi/v1/openapi.json contracts/bookclub-api-v1.openapi.json
./scripts/contracts/check-bookclub-api.sh
```
