# Bookclub Apps

Before changing product behavior, API integration, authentication,
persistence, or navigation, read `CONTEXT.md` and the relevant platform's
`AGENTS.md`.

The versioned OpenAPI file in `contracts/` is the transport source of truth.
For user-visible behavior changes, assess every implemented application. Keep
platform build and test commands inside their respective app directories.
Never commit credentials, bearer tokens, invitation tokens, or authentication
link tokens.
