# Remaining signed-out auth controllers (Android)

Authenticated Account ownership now lives in `AccountTabViewModel`, with profile, verification,
password mail, deletion, signout and export lifetimes matching Swift. `AccountController` and
`AccountExportController` are removed; the Account host/components no longer read whole shell state
or call a broad action bundle.

The following existing signed-out flows remain in their historical shell arrangement:

| Type | Remaining responsibility |
| --- | --- |
| `AccountVerificationController` | Signed-out verification resend cooldown, link retry and confirmation |
| `AuthController` | Sign in, create account, reset link/form flows |
| `AuthFormWriter` | Existing auth form writes and screen-generation fences |
| `AuthMessages` | Existing localized auth/API error mapping |
| `AccountControllers` | Constructs those signed-out collaborators |
| `AccountHost` | Accepted user/auth-result callbacks into the one session authority |

This arrangement is not required by Compose. It is outside the authenticated Account host migration
and remains a distinct strict-ownership migration if the signed-out auth scope is expanded. The new
`core/auth/AuthService` is a typed account/service boundary over the existing `AuthRepository`,
not another token cache or session authority.
