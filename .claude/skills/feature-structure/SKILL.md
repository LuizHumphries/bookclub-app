---
name: feature-structure
description: Rules for where code lives and how big files may be in the Bookclub iOS and Android apps. Use before adding, moving, or splitting Swift or Kotlin files.
---

# Feature structure rule card

Full contract: `docs/architecture/README.md`. Procedure for splits: `docs/architecture/refactor-playbook.md`.

1. Put code in the feature folder that owns it (`Features/<Feature>` on iOS, `feature/<name>` on Android). Same names on both platforms.
2. New files stay under 600 lines (aim under 400). Baselined files never grow; lower them with `python3 scripts/architecture/check_file_size.py --update`.
3. Screens compose; components render one unit; one state holder per feature. `SessionViewModel` takes no new feature logic.
4. Second copy of anything UI or logic: promote to a shared component or Core type.
5. No `Utils`/`Helpers`/`Misc`/`Common`. Copy comes from the catalog, values from the theme.
6. Moves are verbatim: no rename, reformat, or behavior change. Prove with `scripts/architecture/verify_split.py`.
7. iOS: run `ruby scripts/architecture/sync_xcodeproj.rb` after file changes; update `-only-testing:` in CI for new test classes.
8. Finish with `python3 scripts/architecture/check_file_size.py` `python3 scripts/architecture/check_component_parity.py` and `scripts/parity/check-product-parity.sh`.
