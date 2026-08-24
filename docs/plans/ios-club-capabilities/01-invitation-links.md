# Ticket #01 — finish invitation sharing and received-link routing

Blocked by: ticket #00 and a Staging deployment that serves the pinned contract and link routes
Depends on existing uncommitted iOS work: yes; preserve and complete it
Type: link security, ephemeral secret handling, navigation, and invitation acceptance

## Required outcome

An authorized club owner or admin can issue one invitation and open the native iOS share sheet with the backend-provided HTTPS `shareUrl`. A recipient can tap either the HTTPS link or the `bookclub://invite` fallback, authenticate if necessary, see a prefilled join confirmation, accept once, and land in the joined club.

The app must never accept an invitation merely because a URL was opened. Opening a URL only stages the token and presents an explicit join action.

## Current implementation to preserve

The dirty worktree already contains these useful pieces:

- `APIIssuedClubInvitation` with `invitation`, `token`, and nullable `shareUrl`;
- a `ShareLink` after invitation issue;
- `AppDeepLink.clubInvitation(token:)` parsing;
- an in-memory `pendingInvitationToken` in `ContentView` and `AppShellView`;
- `EnterClubView(initialToken:)` and post-accept navigation;
- `acceptClubInvitation` decoding a Club instead of a Membership;
- parser, issue-response, and accept-response unit tests.

Do not rewrite these pieces from scratch. Inspect their diff, retain correct behavior, and make the changes below around them.

## Contract facts

Use the pinned OpenAPI operations, not a remembered request shape:

| Operation | Transport | Success |
|---|---|---|
| `createClubInvitation` | `POST /v1/clubs/{clubId}/invitations` with `{ "clientMutationId": "..." }` | `201` on first issue or `200` on idempotent replay; both return `{ invitation, token, shareUrl }` |
| `acceptClubInvitation` | `POST /v1/club-invitations/{token}/accept` with `{ "clientMutationId": "..." }` | `201` on first join or `200` on idempotent replay; both return the joined Club |

`shareUrl` is required but nullable. The token is a secret and is returned only by issue/replay. The browser route is `/invite?token=...`; its app fallback is `bookclub://invite?token=...`.

## Files to inspect or update

- `app-ios/Bookclub/AppConfiguration.swift`
- `app-ios/Bookclub/ContentView.swift`
- `app-ios/Bookclub/AppShellView.swift`
- `app-ios/Bookclub/ClubsView.swift`
- `app-ios/Bookclub/LibraryModels.swift`
- `app-ios/Bookclub/AppSettings.swift`, where `BookclubCopy` is defined
- `app-ios/Bookclub/Resources/Info.plist`
- `app-ios/Bookclub/Resources/Debug-Info.plist`
- `app-ios/Bookclub/Bookclub.entitlements`
- `app-ios/Config/Debug.xcconfig`
- `app-ios/Config/Staging.xcconfig`
- `app-ios/Config/Release.xcconfig`
- `app-ios/BookclubTests/BookclubTests.swift`
- `app-ios/Bookclub.xcodeproj/project.pbxproj` if a focused parser or coordinator file is added

## Execution protocol

### 1. Separate link configuration from API transport configuration

The current parser trusts `configuration.apiBaseURL.host`. Remove that coupling.

1. Add an explicit HTTPS app-link base or host to each build configuration, for example `APP_LINK_BASE_URL`.
2. Load and validate it in `AppConfiguration` independently from `API_BASE_URL`.
3. Require `https`, a nonempty host, and no username/password. Reject an invalid build value at configuration load just as an invalid API base is rejected.
4. Pass the link host, not the API host, to the parser.
5. Do not infer the link host from a returned invitation URL. Trust comes from signed app configuration, not untrusted input.
6. Keep environment values distinct even if Staging currently uses the same host for API and links.

### 2. Enable Universal Links

1. Add the Associated Domains entitlement `applinks:<configured-host>` for each applicable bundle configuration.
2. Preserve the existing keychain entitlement.
3. Confirm the backend environment has `APPLE_TEAM_ID` and serves `/.well-known/apple-app-site-association` with these bundle identifiers:
   - `com.bookclub.app.debug`;
   - `com.bookclub.app.staging`;
   - the production bundle identifier defined by the Xcode project.
4. Confirm AASA includes `/invite` and the existing `/auth/*` paths.
5. Fetch AASA without redirects, verify `Content-Type: application/json`, and verify the exact app identifier before manual device testing.
6. Inspect the built app entitlements with `codesign` or Xcode build output; seeing the source plist is not proof that substitution worked.

The custom URL scheme remains registered as a fallback. Universal Links are the primary share path.

### 3. Make parsing strict and independently testable

Keep `AppDeepLink` as a pure value parser or move it to a focused file. Apply all rules below:

1. Accept only exact schemes `https` and `bookclub`, case-insensitively.
2. For HTTPS, accept only the configured host and exact path `/invite`.
3. For the custom scheme, accept only `bookclub://invite` with an empty path.
4. Require exactly one nonempty `token` query item after URL decoding.
5. Reject a missing token, blank token, duplicate token keys, fragments used as tokens, unexpected host, unexpected port when the configured base does not contain it, and lookalike paths such as `/invite/extra`.
6. Ignore unrelated query parameters only if the security review accepts them; otherwise reject them consistently. Record the chosen rule in tests.
7. Do not log the full input URL. A URL contains the raw token.

Add negative tests for hostile or malformed examples, including:

```text
https://evil.example/invite?token=secret
https://trusted.example/invite/extra?token=secret
https://trusted.example/invite?token=
https://trusted.example/invite?token=one&token=two
bookclub://other?token=secret
bookclub://invite/path?token=secret
```

Tests must assert only parser results. Do not print the sample token on failure.

### 4. Treat a received invitation as an in-memory pending action

1. Keep the pending value in memory in the root navigation coordinator.
2. Do not write it to `UserDefaults`, Keychain, disk, Core Data, restoration state, analytics, crash breadcrumbs, or logs.
3. If the link arrives before session restoration completes, retain it until restoration resolves.
4. If the user is signed out, show the normal authentication journey and retain the pending action for the resulting authenticated session.
5. If the user explicitly dismisses the join sheet, clear it from memory.
6. If the user explicitly signs out after seeing it, clear it unless product requirements explicitly define cross-account handoff. Do not silently let account B consume a token opened by account A.
7. If a second valid invitation arrives, replace the pending token and present the latest intent. Do not stack two secret-bearing sheets.
8. Opening the same link twice must not create two sheets or two concurrent accept calls.

Name this responsibility in one place, such as an `AppLinkCoordinator`, if `ContentView` starts accumulating more state. Do not distribute pending-token ownership across several views.

### 5. Harden invitation issue and sharing

1. Generate one mutation ID when the user taps the issue action.
2. Keep that ID with the in-flight intent. If the request is retried after a connectivity failure, resend the identical payload and ID so the backend can replay the same raw token.
3. Disable the issue button while the operation is in flight.
4. Decode both `200` and `201` identically.
5. Hold `token` and `shareUrl` only in sheet-local state.
6. When `shareUrl` is nonnull, give that URL directly to `ShareLink`.
7. When `shareUrl` is null, do not fabricate an HTTPS URL from `API_BASE_URL`. Offer localized fallback share text containing the raw token for manual entry, and clearly label that fallback.
8. After the share sheet is dismissed, allow the issue result to be discarded. Invitation history cannot reconstruct it.
9. Never put the token in a toast, accessibility identifier, debug description, or analytics property.

Use localized subject/message copy that includes the club name but does not repeat the token outside the share payload. The action needs an accessibility label and an in-flight progress label.

### 6. Present an explicit join confirmation

1. Reuse `EnterClubView` with the token field prefilled, or split a focused `InvitationJoinSheet` from the manual-entry form.
2. Do not show the raw token as a navigation title or large decorative text.
3. Tell the recipient that joining creates a membership in the invited club.
4. Provide one primary “Join club” action and one cancel action.
5. Keep the accept button disabled during the request.
6. Generate one mutation ID for the confirmed join and retain it across an identical connectivity retry.
7. Decode `200` and `201` as the same Club result.
8. On success:
   - clear the pending token;
   - refresh `LibraryStore` so the club list reflects the new membership;
   - select the Clubs tab;
   - navigate to `.club(returnedClub.id)`;
   - do not issue an extra accept request while navigating.

### 7. Map acceptance failures by stable code

Provide localized, actionable copy for at least:

| API code | User result |
|---|---|
| `INVITATION_EXPIRED` | Explain expiry; dismiss or allow manual replacement with another token. |
| `INVITATION_REVOKED` | Explain that the sender revoked it. |
| `INVITATION_ALREADY_ACCEPTED` | Explain it was already used; do not retry automatically. |
| `INVITATION_NOT_FOUND` or `INVALID_TOKEN` | Explain that the link is invalid. |
| `MEMBERSHIP_ALREADY_EXISTS` | Refresh clubs and route to the matching club only if the response/context safely identifies it; otherwise explain that the reader already belongs. |
| `CLUB_CAPACITY_REACHED` | Explain that the club currently has no seat. |
| `CLUB_CLOSED` | Explain that the club is closed. |
| `USER_CLUB_LIMIT_REACHED` | Explain the account membership limit using server-provided policy data when available. |
| `UNAUTHORIZED` | Preserve the pending intent and route through sign-in once; avoid an authentication loop. |
| unknown/connectivity | Keep the sheet open and offer a retry with the same mutation ID only for an ambiguous connectivity failure. |

Do not display the backend `message` directly when product copy exists. Never use the message to choose behavior.

## Copy and visual requirements

- Add every new string to `BookclubCopy` in English and Brazilian Portuguese.
- Reuse `BookclubPage`, `BookclubNotice`, existing button styles, spacing, color, radius, and typography tokens.
- Do not introduce literal colors, dimensions, radii, font sizes, or durations.
- VoiceOver must announce the join action, loading state, error notice, cancel action, and share action in a sensible order.
- Dynamic Type at the largest accessibility sizes must not hide cancel or join.

## Automated tests

Add or retain tests for:

- HTTPS invitation URL on the configured host;
- custom-scheme invitation URL;
- every rejection case in step 3;
- authentication links still parse after the common parser change;
- issue response `200` and `201`, including nullable `shareUrl`;
- accept response `200` and `201` as Club;
- a `204` or malformed success body fails rather than inventing a Club;
- share fallback when `shareUrl == nil` does not construct a fake HTTPS URL;
- one accept intent sends one stable mutation ID across a simulated connectivity retry;
- pending action survives initial session restore but clears on cancel, success, and explicit sign-out;
- success routes using the returned Club ID.

## Manual Staging matrix

Run on a physical device for Universal Links. Simulator-only testing is insufficient.

| App state | Session state | Expected result |
|---|---|---|
| Not running | Signed in | App opens, join confirmation appears, one accept lands in club. |
| Backgrounded | Signed in | Existing navigation remains coherent and one join sheet appears. |
| Not running | Signed out | Authentication appears; after sign-in the pending join confirmation appears. |
| Foreground | Signed out | Same as above without losing the token during restoration. |
| Foreground | Signed in | Tapping the same link twice still yields one intent. |
| Any | Wrong HTTPS host | App does not treat it as a Bookclub action. |
| Any | Expired/revoked/used token | Localized terminal explanation; no retry loop. |

Inspect device and server logs after the run. Search for the raw sample token and verify it is absent.

## Do not

- Do not autojoin from `.onOpenURL`.
- Do not trust the API host implicitly as the app-link host.
- Do not reconstruct a listed invitation’s token.
- Do not persist the token for convenience.
- Do not create one mutation ID per network attempt.
- Do not hand-build query escaping with string interpolation; use `URLComponents` where construction is necessary.
- Do not delete the manual token-entry route; it is the null-`shareUrl` and copied-code fallback.
- Do not claim Universal Links work after testing only `xcrun simctl openurl`.

## Acceptance criteria

- The backend-provided HTTPS `shareUrl` is the primary share payload.
- Both supported URL forms parse strictly and untrusted forms are rejected.
- Associated Domains are present in the built app and AASA matches every bundle environment.
- Signed-in and signed-out recipients always confirm before joining.
- The pending token exists only in memory and disappears on cancel, success, or account-boundary exit.
- Issue and accept correctly handle both first-write and idempotent replay responses.
- One user intent has one stable mutation ID.
- The joined Club returned by the server drives navigation and the refreshed club list.
- Unit tests and both Staging build commands pass.
