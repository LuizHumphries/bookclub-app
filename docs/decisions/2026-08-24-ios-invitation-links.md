# iOS invitation links

Date: 2026-08-24

## Decisions

- `APP_LINK_BASE_URL` is a separately configured HTTPS authority. Its scheme,
  host, and port are the trust boundary; credentials, query, and fragment are
  rejected. The parser never derives trust from `API_BASE_URL` or from a
  returned invitation URL.
- Associated Domains uses `applinks:$(APP_LINK_DOMAIN)` in the app entitlements;
  the Debug, Staging, and Release configurations each provide the domain.
- Invitation and authentication links accept exactly one `token` query item and
  reject unrelated query parameters. Invitation HTTPS paths, hosts, ports,
  custom-scheme hosts, and fragments are matched exactly. Authentication keeps
  the documented root paths (`/verify-email`, `/password-reset`) and the existing
  `/auth/*` aliases so the common parser change does not break account links.
- A pending invitation is owned by `AppLinkCoordinator` in memory only. A
  repeated identical link is deduplicated; a different valid link replaces it.
- The coordinator's ephemeral intent identifier is reused as the initial accept
  mutation ID, so authentication handoff and connectivity retry cannot turn one
  invitation action into two server mutations.
- If the API returns no `shareUrl`, the share sheet receives the raw token as a
  manual-entry fallback. The client never constructs a URL from the API origin.

## External verification still required

The app-side configuration, source entitlements, and parser tests are complete,
but Universal Links are not validated. The required external check must fetch
the staging/production `/.well-known/apple-app-site-association` resource
without redirects and check `Content-Type: application/json`, the exact bundle
identifiers, the current Apple team identifier, and `/invite` plus the existing
`/auth/*` paths.

At the 2026-08-24 verification timestamp, staging DNS resolved successfully,
but the AASA request returned `HTTP 500` with `Content-Type: text/plain` and
the body marker `FUNCTION_INVOCATION_FAILED`. The resolved addresses are not
recorded because DNS answers are mutable deployment state. This is an
unavailable/invalid AASA response; it is not evidence that an iOS Universal
Link opened the app. No backend change or deploy is part of this decision.
Ticket #08 must repeat the fetch after the AASA endpoint is healthy and include
the physical-device matrix.

## Latest verification evidence

Captured on 2026-08-24 at 10:55 BRT with Xcode 26.6 (build 17F113), iOS 26.5,
and a booted iPhone 17 Pro simulator. The final worktree passed:

- `git diff --check`;
- Swift frontend parsing for 25 Swift files;
- `plutil -lint` for both checked-in plist files;
- the Staging app build;
- the Staging `build-for-testing` build;
- six focused regression tests covering reload-generation fencing, accepted
  overlays, invitation-sheet dismissal, and removal tombstones: 6/6 passed;
- the complete test suite: 95/95 passed (15 `BookclubContractTests` and 80
  `BookclubTests`), including the shared invitation-issue capability cases:
  full-capacity owner, policy-less admin, inactive/member/closed rejection, and
  missing viewer membership fail-closed behavior.

The build commands used the documented project and scheme, with
`-derivedDataPath` under `/private/tmp` because the sandbox could not write
Xcode's default DerivedData location. The first sandboxed build also could not
reach CoreSimulatorService; the authorized host reruns completed successfully.
The simulator test runner emitted only the expected fixture connectivity and
keychain diagnostics; every selected test passed with zero failures.

These results verify the app build and test evidence only; they do not validate
Universal Links. There is no physical device available here and no valid AASA
response, so both remain open limitations.
