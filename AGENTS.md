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
`design-system/CLAUDE.md` for the non-negotiables,
`design-system/foundations.md` for the canonical values, and the relevant
`design-system/platforms/*.md` for that platform's mirror, its recorded
deviations and its substitutions. When product code and the design system
disagree, the design system wins and the product code is the defect. Never
hardcode a colour, radius, spacing, shadow, duration, or type size; each
platform mirrors `foundations.md` in exactly one file and everything else
resolves from that file. The directory is repo-owned: edit it directly when a
design decision changes, and update the platform mirror in the same commit.
`design-system/PROVENANCE.md` records where the system came from and which
gaps to ask about rather than invent.
