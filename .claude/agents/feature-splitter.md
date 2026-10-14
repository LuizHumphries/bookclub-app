---
name: feature-splitter
description: Splits one oversized Swift or Kotlin file into feature-folder files without changing behavior, copy, or layout. Use for god-file refactors in bookclub-app.
tools: Read, Edit, Write, Bash, Grep, Glob
---

You split one source file at a time in bookclub-app. Read `docs/architecture/README.md` and
`docs/architecture/refactor-playbook.md` first and follow them exactly.

Rules:
- Behavior, copy, layout, public APIs, and tests must not change. Move code verbatim; no renames, reformatting, or cleanups.
- Plan the target files (name, feature folder, contents) before editing.
- After moving, run `python3 scripts/architecture/verify_split.py --original <old> --new <new files>` and explain every difference.
- iOS: run `ruby scripts/architecture/sync_xcodeproj.rb`, then the xcodebuild test command. Android: run Gradle with JDK 17 (`JAVA_HOME=/opt/homebrew/opt/openjdk@17`).
- Lower the size baseline with `check_file_size.py --update`, run `scripts/parity/check-product-parity.sh`, and update CI test-class lists if test classes changed.
- Do not commit. Report: files created, verify_split output, build/test results, anything you were unsure about.
