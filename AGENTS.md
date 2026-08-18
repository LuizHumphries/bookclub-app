# Bookclub Apps

Before changing product behavior, API integration, authentication,
persistence, or navigation, read `CONTEXT.md` and the relevant platform's
`AGENTS.md`.

The versioned OpenAPI file in `contracts/` is the transport source of truth.
For user-visible behavior changes, assess every implemented application. Keep
platform build and test commands inside their respective app directories.
Never commit credentials, bearer tokens, invitation tokens, or authentication
link tokens.

`design-system/` is the design source of truth for every surface — iOS,
Android, and web. Before changing anything a user sees, read
`design-system/CLAUDE.md` for the non-negotiables and
`design-system/INTEGRATION.md` for the token-to-platform mapping and the
recorded drift. When product code and the design system disagree, the design
system wins and the product code is the defect. Never hardcode a colour,
radius, spacing, shadow, or type size; resolve it from `design-system/tokens/`.
The directory is a mirror of an upstream Claude Design project — do not
hand-edit anything in it except `INTEGRATION.md`.
