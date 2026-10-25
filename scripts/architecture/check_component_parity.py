#!/usr/bin/env python3
"""Check that the iOS and Android component trees of each feature are paired.

Each converted feature documents its pairing in `docs/architecture/parity/<feature>.md` inside a
fenced `parity` block:

    ```parity
    ios: Features/WhatsNew
    android: feature/whatsnew
    WhatIsNewModalView <-> WhatIsNewModalScreen
    WhatIsNewPage <-> WhatIsNewPage
    ios-only: WhatIsNewTrailingGlyph - Android BookclubButton renders the trailing icon well
    android-only: WhatIsNewEntrance - Compose has no implicit animations
    ```

A feature whose subtree belongs to another feature's own block carries `skip: <FolderName> - reason`.
Folders with that name (compared case-insensitively) are left out of this block on both sides.

A staged iOS-first feature may use `pending: Foo <-> Foo - Phase 2.13 port pending`.
This is reported explicitly and becomes an error once the Android file exists, requiring
verification and promotion to a complete pair. It is never a native-only exception.

Names are file stems (`Foo.swift` <-> `Foo.kt`), looked up recursively under the feature folder.
The check fails when

  * a component file exists on a side but is neither paired nor listed platform-only,
  * a paired or platform-only name has no file on its side,
  * a name is listed twice, or a platform-only item carries no reason.

Not component files, so never required in the block (still allowed in it):

  * iOS: files under `Models/`, `Services/`, `State/` or `Store/`, and `Type+Extension.swift`
    files.
  * Android: files under `models/` or `state/`.

Features in PENDING_FEATURES have not been converted yet. They are reported, not failed. A
feature that gains a parity block must be removed from the list (the check fails until it is).

  python3 scripts/architecture/check_component_parity.py
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

# Features whose iOS and Android trees have not been aligned yet. Remove a feature from this list
# in the same change that adds its `parity` block.
PENDING_FEATURES: list[str] = []

ROOT = Path(__file__).resolve().parents[2]
DOCS = ROOT / "docs" / "architecture" / "parity"
IOS_ROOT = ROOT / "app-ios" / "Bookclub"
ANDROID_ROOT = ROOT / "app-android" / "app" / "src" / "main" / "java" / "com" / "bookclub" / "app"

IOS_NON_COMPONENT_DIRS = {"Models", "Services", "State", "Store"}
ANDROID_NON_COMPONENT_DIRS = {"models", "state"}

BLOCK = re.compile(r"^```parity\s*$(.*?)^```\s*$", re.S | re.M)


class Block:
    def __init__(self, feature: str, path: Path):
        self.feature = feature
        self.path = path
        self.ios_dir: str | None = None
        self.android_dir: str | None = None
        self.skip_dirs: set[str] = set()
        self.pairs: list[tuple[str, str]] = []
        self.pending: list[tuple[str, str, str]] = []
        self.ios_only: dict[str, str] = {}
        self.android_only: dict[str, str] = {}
        self.errors: list[str] = []


def parse(path: Path) -> Block | None:
    match = BLOCK.search(path.read_text())
    if not match:
        return None
    block = Block(path.stem, path)
    for number, raw in enumerate(match.group(1).splitlines(), 1):
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        if line.startswith("ios:"):
            block.ios_dir = line[4:].strip()
        elif line.startswith("android:"):
            block.android_dir = line[8:].strip()
        elif line.startswith("skip:"):
            name, sep, reason = line[5:].partition(" - ")
            if not sep or not reason.strip():
                block.errors.append(f"line {number}: `skip` needs `Folder - reason`: {line}")
                continue
            block.skip_dirs.add(name.strip().lower())
        elif line.startswith("pending:"):
            pair, sep, reason = line[8:].partition(" - ")
            left, arrow, right = pair.partition("<->")
            if not sep or not reason.strip() or not arrow:
                block.errors.append(f"line {number}: pending needs iOS <-> Android - reason")
            else:
                block.pending.append((left.strip(), right.strip(), reason.strip()))
        elif line.startswith(("ios-only:", "android-only:")):
            side, _, rest = line.partition(":")
            name, sep, reason = rest.partition(" - ")
            name, reason = name.strip(), reason.strip()
            if not sep or not reason:
                block.errors.append(f"line {number}: `{side}` needs `Name - reason`: {line}")
                continue
            target = block.ios_only if side == "ios-only" else block.android_only
            if name in target:
                block.errors.append(f"line {number}: `{name}` listed twice in {side}")
            target[name] = reason
        elif "<->" in line:
            left, _, right = line.partition("<->")
            block.pairs.append((left.strip(), right.strip()))
        else:
            block.errors.append(f"line {number}: unrecognised line: {line}")
    if not block.ios_dir or not block.android_dir:
        block.errors.append("block needs `ios:` and `android:` folder lines")
    return block


def files_by_stem(base: Path, suffix: str, skip: set[str]) -> tuple[dict[str, Path], list[str]]:
    found: dict[str, Path] = {}
    errors: list[str] = []
    for path in sorted(base.rglob(f"*{suffix}")):
        if {part.lower() for part in path.relative_to(base).parts[:-1]} & skip:
            continue
        if path.stem in found:
            errors.append(
                f"duplicate file name `{path.stem}`: {found[path.stem].relative_to(ROOT)} and "
                f"{path.relative_to(ROOT)}"
            )
            continue
        found[path.stem] = path
    return found, errors


def is_component(path: Path, base: Path, ios: bool) -> bool:
    parts = set(path.relative_to(base).parts[:-1])
    if ios:
        return not (parts & IOS_NON_COMPONENT_DIRS) and "+" not in path.stem
    return not (parts & ANDROID_NON_COMPONENT_DIRS)


def check(block: Block) -> list[str]:
    errors = [f"{block.path.name}: {message}" for message in block.errors]
    if not block.ios_dir or not block.android_dir:
        return errors
    ios_base, android_base = IOS_ROOT / block.ios_dir, ANDROID_ROOT / block.android_dir
    for base in (ios_base, android_base):
        if not base.is_dir() and not (base == android_base and block.pending and not block.pairs and not block.android_only):
            errors.append(f"{block.path.name}: folder does not exist: {base.relative_to(ROOT)}")
    if errors:
        return errors
    ios_files, ios_errors = files_by_stem(ios_base, ".swift", block.skip_dirs)
    android_files, android_errors = files_by_stem(android_base, ".kt", block.skip_dirs)
    errors += [f"{block.feature}: {message}" for message in ios_errors + android_errors]

    seen_ios: set[str] = set()
    seen_android: set[str] = set()
    for ios_name, android_name in block.pairs:
        if ios_name in seen_ios or android_name in seen_android:
            errors.append(f"{block.feature}: `{ios_name} <-> {android_name}` repeats a paired name")
        seen_ios.add(ios_name)
        seen_android.add(android_name)
        if ios_name not in ios_files:
            errors.append(f"{block.feature}: paired iOS file `{ios_name}.swift` not found under {block.ios_dir}")
        if android_name not in android_files:
            errors.append(
                f"{block.feature}: paired Android file `{android_name}.kt` not found under {block.android_dir}"
            )
    for name in block.ios_only:
        if name not in ios_files:
            errors.append(f"{block.feature}: ios-only `{name}.swift` not found under {block.ios_dir}")
        if name in seen_ios:
            errors.append(f"{block.feature}: `{name}` is both paired and ios-only")
    for name in block.android_only:
        if name not in android_files:
            errors.append(f"{block.feature}: android-only `{name}.kt` not found under {block.android_dir}")
        if name in seen_android:
            errors.append(f"{block.feature}: `{name}` is both paired and android-only")

    for ios_name, android_name, reason in block.pending:
        if ios_name not in ios_files:
            errors.append(f"{block.feature}: pending iOS file `{ios_name}.swift` not found")
        if android_name in android_files:
            errors.append(f"{block.feature}: pending Android file `{android_name}.kt` exists; verify and promote to a pair")
        if ios_name in seen_ios or ios_name in block.ios_only:
            errors.append(f"{block.feature}: pending `{ios_name}` also listed as complete/native-only")
        seen_ios.add(ios_name)
    listed_ios = seen_ios | set(block.ios_only)
    listed_android = seen_android | set(block.android_only)
    for name, path in ios_files.items():
        if name not in listed_ios and is_component(path, ios_base, ios=True):
            errors.append(
                f"{block.feature}: iOS component `{path.relative_to(ROOT)}` is neither paired nor ios-only"
            )
    for name, path in android_files.items():
        if name not in listed_android and is_component(path, android_base, ios=False):
            errors.append(
                f"{block.feature}: Android component `{path.relative_to(ROOT)}` is neither paired nor android-only"
            )
    return errors


def main() -> int:
    blocks: dict[str, Block] = {}
    for path in sorted(DOCS.glob("*.md")):
        block = parse(path)
        if block:
            blocks[block.feature] = block

    errors: list[str] = []
    for feature in PENDING_FEATURES:
        if feature in blocks:
            errors.append(f"`{feature}` has a parity block: remove it from PENDING_FEATURES")

    pending_doc = {name.replace("-", "") for name in PENDING_FEATURES}
    ios_features = {p.name.lower() for p in (IOS_ROOT / "Features").iterdir() if p.is_dir()}
    android_features = {p.name for p in (ANDROID_ROOT / "feature").iterdir() if p.is_dir()}
    covered = {Path(b.ios_dir or "").name.lower() for b in blocks.values()} | {
        Path(b.android_dir or "").name for b in blocks.values()
    }
    for feature in sorted((ios_features | android_features) - covered - pending_doc):
        errors.append(f"feature folder `{feature}` has no parity block and is not in PENDING_FEATURES")

    pairs = 0
    for feature, block in sorted(blocks.items()):
        found = check(block)
        errors += found
        pairs += len(block.pairs)
        status = "FAIL" if found else "ok"
        print(
            f"{status:4} {feature}: {len(block.pairs)} pairs, {len(block.ios_only)} ios-only, "
            f"{len(block.android_only)} android-only, {len(block.pending)} pending Android"
        )
    for feature in PENDING_FEATURES:
        print(f"pend {feature}: not converted yet (no parity block)")

    if errors:
        print()
        for message in errors:
            print(f"error: {message}")
        print(f"\n{len(errors)} component parity problem(s).")
        return 1
    print(f"\ncomponent parity ok: {len(blocks)} feature(s), {pairs} completed pair(s), "
          f"{sum(len(block.pending) for block in blocks.values())} pending Android component(s), "
          f"{len(PENDING_FEATURES)} pending feature(s).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
