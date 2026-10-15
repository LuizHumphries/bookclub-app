#!/usr/bin/env python3
"""Prove that a file split moved code instead of rewriting it.

Compares the code lines of the original file(s) (read from a git ref) with the code lines of the
files that replaced them. Blank lines, `package` and `import` lines are ignored. Order is ignored;
moved code must reappear verbatim, so a pure split reports no removed and no added lines.

  scripts/architecture/verify_split.py \\
      --original app-ios/Bookclub/ClubVaultView.swift \\
      --new app-ios/Bookclub/Clubs/Vault/ClubVaultView.swift app-ios/Bookclub/Clubs/Vault/ClubVaultRow.swift

Options:
  --ref REF               git ref holding the originals (default HEAD)
  --ignore-visibility     treat `private`/`fileprivate`/`internal`/`public` prefixes as equal
                          (splitting a file legitimately widens private members)
  --allow-added N         tolerate up to N added lines (wiring, extension headers); default 0
  --allow-removed N       tolerate up to N removed lines (rewritten call sites); default 0
  --show                  print every added/removed line (otherwise the first 40)

Exit code 0 when the difference is within the allowances, 1 otherwise.
"""
from __future__ import annotations

import argparse
import re
import subprocess
import sys
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
VISIBILITY = re.compile(r"^(?:(?:private|fileprivate|internal|public|open)(?:\([a-z]+\))?\s+)+")
IGNORED = re.compile(r"^(?:package|import)\s")


def normalize(lines: list[str], ignore_visibility: bool) -> Counter:
    counts: Counter = Counter()
    for raw in lines:
        line = raw.strip()
        if not line or IGNORED.match(line):
            continue
        if ignore_visibility:
            line = VISIBILITY.sub("", line)
        counts[line] += 1
    return counts


def read_ref(ref: str, path: str) -> list[str]:
    try:
        out = subprocess.run(
            ["git", "show", f"{ref}:{path}"], cwd=ROOT, capture_output=True, text=True, check=True
        ).stdout
    except subprocess.CalledProcessError as error:
        sys.exit(f"cannot read {path} at {ref}: {error.stderr.strip()}")
    return out.splitlines()


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--original", nargs="+", required=True)
    parser.add_argument("--new", nargs="+", required=True)
    parser.add_argument("--ref", default="HEAD")
    parser.add_argument("--ignore-visibility", action="store_true")
    parser.add_argument("--allow-added", type=int, default=0)
    parser.add_argument("--allow-removed", type=int, default=0)
    parser.add_argument("--show", action="store_true")
    args = parser.parse_args()

    before: Counter = Counter()
    for path in args.original:
        before += normalize(read_ref(args.ref, path), args.ignore_visibility)
    after: Counter = Counter()
    for path in args.new:
        full = ROOT / path
        if not full.is_file():
            sys.exit(f"missing new file: {path}")
        after += normalize(full.read_text().splitlines(), args.ignore_visibility)

    removed = before - after
    added = after - before
    removed_total = sum(removed.values())
    added_total = sum(added.values())
    print(f"original code lines: {sum(before.values())}  new code lines: {sum(after.values())}")
    print(f"removed: {removed_total}  added: {added_total}")

    limit = None if args.show else 40
    for label, diff in (("removed", removed), ("added", added)):
        for index, (line, count) in enumerate(sorted(diff.items())):
            if limit is not None and index >= limit:
                print(f"  ... more {label} lines (use --show)")
                break
            print(f"  {label}{f' x{count}' if count > 1 else ''}: {line}")

    ok = removed_total <= args.allow_removed and added_total <= args.allow_added
    print("OK: code moved verbatim" if ok else "DIFFERENCE: review the lines above before accepting this split")
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
