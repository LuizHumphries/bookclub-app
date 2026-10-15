#!/usr/bin/env python3
"""File-size ratchet for the native apps.

Rules (see docs/architecture/README.md):
  * A source file may not exceed HARD_LIMIT lines unless it is listed in the baseline.
  * A baselined file may never grow. When it shrinks, lower its baseline entry
    (run with --update) so the gain is locked in.
  * When a baselined file drops to SOFT_LIMIT or below, its entry must be removed.
  * Files between SOFT_LIMIT and HARD_LIMIT are reported as warnings only.

Usage:
  scripts/architecture/check_file_size.py            # check, exit 1 on violation
  scripts/architecture/check_file_size.py --update   # rewrite the baseline (only lowers or removes entries)
  scripts/architecture/check_file_size.py --report   # print the largest files
"""
from __future__ import annotations

import argparse
import sys
from pathlib import Path

SOFT_LIMIT = 400
HARD_LIMIT = 600

ROOT = Path(__file__).resolve().parents[2]
BASELINE = Path(__file__).with_name("file-size-baseline.txt")
SOURCE_ROOTS = [
    ("app-ios/Bookclub", ".swift"),
    ("app-ios/BookclubTests", ".swift"),
    ("app-android/app/src", ".kt"),
]
SKIP_PARTS = {"build", ".build", "DerivedData", "Resources"}


def count_lines(path: Path) -> int:
    with path.open("rb") as handle:
        return sum(1 for _ in handle)


def collect() -> dict[str, int]:
    sizes: dict[str, int] = {}
    for root, suffix in SOURCE_ROOTS:
        base = ROOT / root
        if not base.is_dir():
            continue
        for path in base.rglob(f"*{suffix}"):
            if SKIP_PARTS.intersection(path.relative_to(ROOT).parts):
                continue
            sizes[path.relative_to(ROOT).as_posix()] = count_lines(path)
    return sizes


def read_baseline() -> dict[str, int]:
    entries: dict[str, int] = {}
    if not BASELINE.exists():
        return entries
    for line in BASELINE.read_text().splitlines():
        line = line.strip()
        if not line or line.startswith("#"):
            continue
        count, _, name = line.partition(" ")
        entries[name] = int(count)
    return entries


def write_baseline(entries: dict[str, int]) -> None:
    header = (
        "# File-size ratchet baseline: <max lines> <path>\n"
        "# Entries may only shrink or disappear. Never raise a number to make CI pass;\n"
        "# split the file instead (docs/architecture/refactor-playbook.md).\n"
    )
    body = "".join(f"{count} {name}\n" for name, count in sorted(entries.items(), key=lambda kv: (-kv[1], kv[0])))
    BASELINE.write_text(header + body)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--update", action="store_true")
    parser.add_argument("--report", action="store_true")
    args = parser.parse_args()

    sizes = collect()
    baseline = read_baseline()

    if args.report:
        for name, count in sorted(sizes.items(), key=lambda kv: -kv[1])[:40]:
            marker = "baselined" if name in baseline else ""
            print(f"{count:6d} {name} {marker}")
        return 0

    if args.update:
        bootstrapping = not BASELINE.exists()
        updated: dict[str, int] = {}
        for name, count in sizes.items():
            if count <= SOFT_LIMIT:
                continue
            previous = baseline.get(name)
            if previous is None:
                # Only the very first run (no baseline file yet) may baseline legacy files.
                # Afterwards an unbaselined file over HARD_LIMIT stays a check error.
                if bootstrapping and count > HARD_LIMIT:
                    updated[name] = count
            else:
                updated[name] = min(previous, count)
        write_baseline(updated)
        print(f"baseline written: {len(updated)} files")
        return 0

    errors: list[str] = []
    warnings: list[str] = []
    for name, count in sorted(sizes.items()):
        limit = baseline.get(name)
        if limit is None:
            if count > HARD_LIMIT:
                errors.append(f"{name}: {count} lines exceeds the {HARD_LIMIT}-line limit; split it by feature")
            elif count > SOFT_LIMIT:
                warnings.append(f"{name}: {count} lines (soft limit {SOFT_LIMIT})")
        else:
            if count > limit:
                errors.append(f"{name}: grew to {count} lines (baseline {limit}); extract instead of adding")
            elif count <= SOFT_LIMIT:
                errors.append(f"{name}: now {count} lines; remove it from the baseline (run --update)")
            elif count < limit:
                errors.append(f"{name}: shrank to {count} lines (baseline {limit}); lock it in with --update")
    for name in sorted(set(baseline) - set(sizes)):
        errors.append(f"{name}: in baseline but missing; run --update")

    for message in warnings:
        print(f"warning: {message}")
    for message in errors:
        print(f"error: {message}")
    if errors:
        print(f"\n{len(errors)} file-size violation(s). See docs/architecture/README.md.")
        return 1
    print(f"file-size check passed ({len(sizes)} files, {len(baseline)} baselined, {len(warnings)} warnings)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
