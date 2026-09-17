#!/usr/bin/env python3
"""Fail fast when an iOS-derived product contract drifts from its Android mirror."""

from __future__ import annotations

import json
import hashlib
import re
import struct
import sys
from collections import Counter
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]

BADGE_IDS = (
    "first_book_added",
    "first_club_created",
    "first_club_joined",
    "first_book_completed",
    "first_club_book_completed",
    "library_books_2",
    "library_books_5",
    "library_books_10",
    "library_books_15",
    "library_books_25",
    "library_books_50",
    "library_books_100",
    "library_books_150",
    "library_books_200",
    "library_books_250",
    "library_books_500",
    "library_books_1000",
    "reading_books_2",
    "reading_books_5",
    "reading_books_10",
    "reading_books_15",
    "reading_books_25",
    "reading_books_50",
    "reading_books_100",
    "reading_books_150",
    "reading_books_200",
    "reading_books_250",
    "reading_books_500",
    "reading_books_1000",
    "duration_under_1_day",
    "duration_under_2_days",
    "duration_under_7_days",
    "duration_under_30_days",
    "duration_over_100_through_200_days",
    "duration_over_200_through_365_days",
    "duration_over_365_days",
)


def fail(message: str) -> None:
    raise AssertionError(message)


def load_json(relative: str) -> object:
    with (ROOT / relative).open(encoding="utf-8") as handle:
        return json.load(handle)


def load_json_strict(relative: str) -> object:
    """Load a canonical JSON document without silently accepting duplicate keys."""

    def unique_object(pairs: list[tuple[str, object]]) -> dict[str, object]:
        result: dict[str, object] = {}
        for key, value in pairs:
            if key in result:
                fail(f"{relative} contains duplicate JSON key {key!r}")
            result[key] = value
        return result

    with (ROOT / relative).open(encoding="utf-8") as handle:
        return json.load(handle, object_pairs_hook=unique_object)


def empty_success(response: dict[str, object]) -> bool:
    content = response.get("content")
    if not isinstance(content, dict):
        return True
    for media in content.values():
        if not isinstance(media, dict):
            return False
        schema = media.get("schema")
        if not isinstance(schema, dict):
            continue
        if set(schema) - {"description", "title"}:
            return False
    return True


def contract_operations(spec: dict[str, object]) -> set[tuple[object, ...]]:
    operations: set[tuple[object, ...]] = set()
    methods = {"get", "post", "put", "patch", "delete"}
    for path, path_item in spec["paths"].items():
        for method, operation in path_item.items():
            if method not in methods:
                continue
            successes = tuple(
                sorted(int(status) for status in operation["responses"] if re.fullmatch(r"2\d\d", status))
            )
            operations.add(
                (
                    operation["operationId"],
                    method.upper(),
                    path,
                    successes,
                    all(empty_success(operation["responses"][str(status)]) for status in successes),
                )
            )
    return operations


def android_operations() -> set[tuple[object, ...]]:
    source = (
        ROOT / "app-android/app/src/main/java/com/bookclub/app/core/network/OperationId.kt"
    ).read_text(encoding="utf-8")
    pattern = re.compile(
        r'^\s*[A-Z0-9_]+\("([^"]+)", HttpMethod\.([A-Z]+), "([^"]+)", '
        r"setOf\(([^)]*)\)(?:, (true|false))?\),?",
        re.MULTILINE,
    )
    operations = set()
    for match in pattern.finditer(source):
        operations.add(
            (
                match.group(1),
                match.group(2),
                match.group(3),
                tuple(sorted(int(value) for value in re.findall(r"\d+", match.group(4)))),
                match.group(5) == "true",
            )
        )
    return operations


def contract_error_codes(spec: dict[str, object]) -> set[str]:
    codes: set[str] = set()
    for path_item in spec["paths"].values():
        for operation in path_item.values():
            if not isinstance(operation, dict):
                continue
            for response in operation.get("responses", {}).values():
                try:
                    values = response["content"]["application/json"]["schema"]["properties"]["code"]["enum"]
                except (KeyError, TypeError):
                    continue
                codes.update(values)
    return codes


def android_error_codes() -> set[str]:
    source = (
        ROOT / "app-android/app/src/main/java/com/bookclub/app/core/network/ApiClient.kt"
    ).read_text(encoding="utf-8")
    match = re.search(r"KnownValues = setOf\((.*?)\n\s*\)", source, re.DOTALL)
    if match is None:
        fail("Android KnownValues error-code registry is missing")
    return set(re.findall(r'"([A-Z][A-Z0-9_]+)"', match.group(1)))


def resolve_token(contract: dict[str, object], value: object) -> object:
    """Resolve the contract's small, explicit dot-path reference syntax."""

    seen: set[str] = set()
    while isinstance(value, dict) and "ref" in value:
        ref = value["ref"]
        if not isinstance(ref, str):
            fail(f"token ref must be a string: {value!r}")
        if ref in seen:
            fail(f"token ref cycle: {ref}")
        seen.add(ref)
        cursor: object = contract
        for part in ref.split("."):
            if not isinstance(cursor, dict) or part not in cursor:
                fail(f"token ref does not resolve: {ref}")
            cursor = cursor[part]
        value = cursor
    return value


def token_path(contract: dict[str, object], path: str) -> object:
    cursor: object = contract
    for part in path.split("."):
        if not isinstance(cursor, dict) or part not in cursor:
            fail(f"canonical design token is missing {path}")
        cursor = cursor[part]
    return cursor


def png_metadata(path: Path) -> tuple[int, int, int, int]:
    """Read the dimensions and color encoding from a PNG signature/header."""

    data = path.read_bytes()
    if data[:8] != b"\x89PNG\r\n\x1a\n" or len(data) < 26:
        fail(f"asset is not a readable PNG: {path.relative_to(ROOT)}")
    return struct.unpack(">IIBB", data[16:26])


def validate_token_refs(contract: dict[str, object], value: object, path: str) -> None:
    """Resolve every ref in a token layer, including refs not used by today's runtime."""

    if isinstance(value, dict):
        if "ref" in value:
            ref = value["ref"]
            if not isinstance(ref, str):
                fail(f"canonical token ref at {path} must be a string")
            target_layer = ref.split(".", 1)[0]
            source_layer = path.split(".", 1)[0]
            allowed_targets = {
                "primitives": set(),
                "semantic": {"primitives", "semantic"},
                "components": {"primitives", "semantic"},
            }
            if target_layer not in allowed_targets[source_layer]:
                fail(f"canonical token ref at {path} cannot target {target_layer}")
            resolve_token(contract, {"ref": ref})
        for key, child in value.items():
            validate_token_refs(contract, child, f"{path}.{key}")
    elif isinstance(value, list):
        for index, child in enumerate(value):
            validate_token_refs(contract, child, f"{path}[{index}]")


def check_design_tokens() -> None:
    """Validate the approved visual SSOT and its runtime palette mirrors.

    The JSON deliberately remains hand-readable rather than generated source. This check catches
    the high-cost drift classes (duplicate layers, broken aliases, required composition rules,
    backdrop masters, navigation invariants, and core iOS/Android palette values) without editing
    either platform's theme file.
    """

    contract = load_json_strict("design-system/design-tokens.json")
    if not isinstance(contract, dict):
        fail("canonical design token contract must be an object")
    if contract.get("status") != "approved":
        fail("canonical design token contract must be approved")
    if contract.get("referenceSyntax", {}).get("layers") != ["primitives", "semantic", "components"]:
        fail("canonical design token layers must be primitive -> semantic -> component")
    for layer in ("primitives", "semantic", "components"):
        if not isinstance(contract.get(layer), dict):
            fail(f"canonical design token layer is missing: {layer}")
        validate_token_refs(contract, contract[layer], layer)

    # Every semantic alias used by implementation has to resolve to a primitive or a documented
    # semantic value. This also prevents an accidental second value from silently becoming the
    # source of truth.
    required_color_aliases = {
        "primary": "primitives.color.electricCobalt",
        "onPrimary": "primitives.color.onElectricCobalt",
        "primaryContainer": "primitives.color.cobaltContainer",
        "primaryFixed": "primitives.color.cobaltFixed",
        "onPrimaryFixedVariant": "primitives.color.onCobaltFixedVariant",
        "secondary": "primitives.color.sunsetOrange",
        "secondaryContainer": "primitives.color.sunsetContainer",
        "tertiary": "primitives.color.neonMint",
        "onTertiary": "primitives.color.onNeonMint",
        "tertiaryContainer": "primitives.color.mintContainer",
        "error": "primitives.color.errorRed",
        "errorContainer": "primitives.color.errorContainer",
        "onErrorContainer": "primitives.color.onErrorContainer",
        "surface": "primitives.color.surface",
        "surfaceContainerLowest": "primitives.color.card",
        "surfaceContainerLow": "primitives.color.surfaceLow",
        "surfaceContainer": "primitives.color.surfaceContainer",
        "surfaceContainerHigh": "primitives.color.surfaceHigh",
        "onSurface": "primitives.color.onSurface",
        "onSurfaceVariant": "primitives.color.onSurfaceVariant",
        "outline": "primitives.color.outline",
        "outlineVariant": "primitives.color.outlineVariant",
    }
    semantic_color = token_path(contract, "semantic.color")
    for name, expected_ref in required_color_aliases.items():
        alias = semantic_color.get(name)
        if not isinstance(alias, dict) or alias.get("ref") != expected_ref:
            fail(f"semantic color {name} must alias {expected_ref}")
        resolved = resolve_token(contract, alias)
        if not isinstance(resolved, dict) or not {"light", "dark"} <= set(resolved):
            fail(f"semantic color {name} does not resolve to light/dark values")
        for scheme in ("light", "dark"):
            if not re.fullmatch(r"#[0-9A-Fa-f]{6}", str(resolved[scheme])):
                fail(f"semantic color {name}.{scheme} is not a six-digit hex value")

    semantic_space = token_path(contract, "semantic.space")
    for name, expected in (("labelControl", 8), ("fieldGroup", 24), ("pageSection", 40)):
        resolved = resolve_token(contract, semantic_space.get(name))
        if resolved != expected:
            fail(f"semantic spacing {name} must resolve to {expected}, got {resolved!r}")
    if semantic_space.get("pageFlow", {}).get("ref") != "primitives.space.s5":
        fail("pageFlow must use the 40pt/dp s5 primitive")
    if semantic_space.get("formFlow", {}).get("ref") != "primitives.space.s3":
        fail("formFlow must use the 24pt/dp s3 primitive")

    typography = token_path(contract, "semantic.typography")
    expected_type = {
        "displayLg": (48, 56, 900, "Fraunces"),
        "headlineLg": (28, 34, 800, "Fraunces"),
        "headlineMd": (24, 32, 700, "Fraunces"),
        "headlineSm": (20, 28, 700, "Fraunces"),
        "bodyLg": (18, 28, 400, "Plus Jakarta Sans"),
        "bodyMd": (16, 24, 400, "Plus Jakarta Sans"),
        "labelBold": (14, 20, 700, "Plus Jakarta Sans"),
        "labelSm": (12, 16, 500, "Plus Jakarta Sans"),
    }
    for name, (size, line_height, weight, family) in expected_type.items():
        style = typography.get(name)
        if not isinstance(style, dict):
            fail(f"semantic typography is missing {name}")
        resolved_size = resolve_token(contract, style.get("size"))
        resolved_line = resolve_token(contract, style.get("lineHeight"))
        resolved_weight = resolve_token(contract, style.get("weight"))
        resolved_family = resolve_token(contract, style.get("family"))
        if (resolved_size, resolved_line, resolved_weight, resolved_family) != (
            size,
            line_height,
            weight,
            family,
        ):
            fail(f"semantic typography {name} drifted from the approved scale")
    if "labelSm 12pt/sp is reserved for noninteractive metadata and status badges" not in " ".join(
        str(rule) for rule in typography.get("rules", [])
    ):
        fail("typography rules must distinguish 12pt metadata from interactive/control text")

    backdrop = token_path(contract, "semantic.backdrop")
    if backdrop.get("modes") != ["none", "home", "clubDetail", "literary", "achievements", "reactions"]:
        fail("PageBackdrop modes must be none, home, clubDetail, literary, achievements, reactions")
    if backdrop.get("artMaxViewportFraction") != 0.3 or backdrop.get("fadeCompleteViewportFraction") != 0.4:
        fail("PageBackdrop extent/fade contract drifted")
    if backdrop.get("lightTextSafeZoneViewportFraction") != 0.22:
        fail("light PageBackdrop title-safe zone must occupy the upper 22%")
    if "leading and center" not in str(backdrop.get("lightTextSafeZoneRule", "")):
        fail("light PageBackdrop must preserve the leading and center title-safe regions")
    if resolve_token(contract, backdrop.get("maxPerceivedOpacity")) != 0.08:
        fail("PageBackdrop perceived opacity must be capped at 8%")
    expected_backdrop_use = {
        "home": ["Home"],
        "clubDetail": ["Club detail"],
        "literary": ["Account", "Shared Reading detail"],
        "achievements": ["Badges pushed destination"],
        "reactions": ["Reactions detail"],
        "none": ["Forms", "Library", "Search", "long data lists"],
    }
    if backdrop.get("suggestedUse") != expected_backdrop_use:
        fail("PageBackdrop route usage drifted from the approved semantic mapping")
    tab_bar = token_path(contract, "components.tabBar")
    if resolve_token(contract, tab_bar.get("materialSurfaceOpacity")) != 0.72:
        fail("iOS navigation material must use the canonical 72% surface overlay")
    if "Reduce Transparency" not in str(tab_bar.get("accessibilityFallback", "")):
        fail("navigation material must document its opaque accessibility fallback")
    if "already-selected tab" not in str(tab_bar.get("selectionRule", "")):
        fail("TabBar must route active-tab presses through the root-reset transition")

    cover = token_path(contract, "components.bookCover")
    if resolve_token(contract, cover.get("heightToWidthRatio")) != 1.5:
        fail("BookCover must retain the canonical 1.5 height-to-width ratio")
    if "never participate in layout" not in str(cover.get("imageFit", "")):
        fail("BookCover must keep intrinsic image dimensions out of layout")

    library_card = token_path(contract, "components.libraryBookCard")
    expected_library_card = {
        "gridColumns": 2,
        "gridGap": 12,
        "cardInset": 12,
        "contentGap": 12,
        "coverInlineInset": 12,
        "coverHeightToWidthRatio": 1.5,
        "metadataGap": 4,
        "titleLines": 2,
        "authorLines": 1,
        "footerBaseHeight": 18,
        "progressTrackHeight": 8,
        "listCoverWidth": 56,
        "compactStatusMaxWidth": 56,
    }
    for name, expected in expected_library_card.items():
        resolved = resolve_token(contract, library_card.get(name))
        if resolved != expected:
            fail(f"LibraryBookCard {name} must resolve to {expected}, got {resolved!r}")
    for name, ref, expected_line_height in (
        ("titleTypography", "semantic.typography.labelBold", 20),
        ("authorTypography", "semantic.typography.labelSm", 16),
    ):
        typography_ref = library_card.get(name)
        if not isinstance(typography_ref, dict) or typography_ref.get("ref") != ref:
            fail(f"LibraryBookCard {name} must reference {ref}")
        typography = resolve_token(contract, typography_ref)
        if not isinstance(typography, dict) or (
            resolve_token(contract, typography.get("lineHeight")) != expected_line_height
        ):
            fail(f"LibraryBookCard {name} line height must resolve to {expected_line_height}")
    if "one shared footer height" not in str(library_card.get("footerAdaptation", "")):
        fail("LibraryBookCard accessibility must scale one shared footer slot")
    metadata_rule = str(library_card.get("metadataSlotRule", ""))
    if "exact resolved line boxes" not in metadata_rule or "minimum lines" not in metadata_rule:
        fail("LibraryBookCard metadata must use exact token line boxes, not content-driven hints")
    for asset in token_path(contract, "primitives.asset").values():
        if not isinstance(asset, str) or not (ROOT / asset).is_file():
            fail(f"canonical backdrop asset is missing: {asset}")
    generator = (ROOT / "assets/scripts/build-app-assets.swift").read_text(encoding="utf-8")
    for native_name in (
        "PageBackdropHomeLight",
        "PageBackdropHomeDark",
        "PageBackdropClubDetailLight",
        "PageBackdropClubDetailDark",
        "PageBackdropLiteraryLight",
        "PageBackdropAchievementsLight",
        "PageBackdropLiteraryDark",
        "PageBackdropAchievementsDark",
        "PageBackdropReactionsLight",
        "PageBackdropReactionsDark",
        "page_backdrop_home_light",
        "page_backdrop_home_dark",
        "page_backdrop_club_detail_light",
        "page_backdrop_club_detail_dark",
        "page_backdrop_literary_light",
        "page_backdrop_achievements_light",
        "page_backdrop_literary_dark",
        "page_backdrop_achievements_dark",
        "page_backdrop_reactions_light",
        "page_backdrop_reactions_dark",
    ):
        if native_name not in generator:
            fail(f"asset generator is missing PageBackdrop output name {native_name}")

    # Generated platform resources are outputs, never independent artwork. Exact byte equality
    # makes accidental compression, tinting, resizing, or hand replacement fail in CI.
    backdrop_outputs = {
        "backdropHomeLight": (
            "app-ios/Bookclub/Resources/Assets.xcassets/"
            "PageBackdropHomeLight.imageset/PageBackdropHomeLight.png",
            "app-android/app/src/main/res/drawable-nodpi/page_backdrop_home_light.png",
        ),
        "backdropHomeDark": (
            "app-ios/Bookclub/Resources/Assets.xcassets/"
            "PageBackdropHomeDark.imageset/PageBackdropHomeDark.png",
            "app-android/app/src/main/res/drawable-nodpi/page_backdrop_home_dark.png",
        ),
        "backdropClubDetailLight": (
            "app-ios/Bookclub/Resources/Assets.xcassets/"
            "PageBackdropClubDetailLight.imageset/PageBackdropClubDetailLight.png",
            "app-android/app/src/main/res/drawable-nodpi/page_backdrop_club_detail_light.png",
        ),
        "backdropClubDetailDark": (
            "app-ios/Bookclub/Resources/Assets.xcassets/"
            "PageBackdropClubDetailDark.imageset/PageBackdropClubDetailDark.png",
            "app-android/app/src/main/res/drawable-nodpi/page_backdrop_club_detail_dark.png",
        ),
        "backdropLiteraryLight": (
            "app-ios/Bookclub/Resources/Assets.xcassets/"
            "PageBackdropLiteraryLight.imageset/PageBackdropLiteraryLight.png",
            "app-android/app/src/main/res/drawable-nodpi/page_backdrop_literary_light.png",
        ),
        "backdropLiteraryDark": (
            "app-ios/Bookclub/Resources/Assets.xcassets/"
            "PageBackdropLiteraryDark.imageset/PageBackdropLiteraryDark.png",
            "app-android/app/src/main/res/drawable-nodpi/page_backdrop_literary_dark.png",
        ),
        "backdropReactionsLight": (
            "app-ios/Bookclub/Resources/Assets.xcassets/"
            "PageBackdropReactionsLight.imageset/PageBackdropReactionsLight.png",
            "app-android/app/src/main/res/drawable-nodpi/page_backdrop_reactions_light.png",
        ),
        "backdropReactionsDark": (
            "app-ios/Bookclub/Resources/Assets.xcassets/"
            "PageBackdropReactionsDark.imageset/PageBackdropReactionsDark.png",
            "app-android/app/src/main/res/drawable-nodpi/page_backdrop_reactions_dark.png",
        ),
        "backdropAchievementsLight": (
            "app-ios/Bookclub/Resources/Assets.xcassets/"
            "PageBackdropAchievementsLight.imageset/PageBackdropAchievementsLight.png",
            "app-android/app/src/main/res/drawable-nodpi/page_backdrop_achievements_light.png",
        ),
        "backdropAchievementsDark": (
            "app-ios/Bookclub/Resources/Assets.xcassets/"
            "PageBackdropAchievementsDark.imageset/PageBackdropAchievementsDark.png",
            "app-android/app/src/main/res/drawable-nodpi/page_backdrop_achievements_dark.png",
        ),
    }
    canonical_assets = token_path(contract, "primitives.asset")
    for token_name, output_paths in backdrop_outputs.items():
        canonical_path = ROOT / str(canonical_assets[token_name])
        canonical_bytes = canonical_path.read_bytes()
        for output in output_paths:
            output_path = ROOT / output
            if not output_path.is_file():
                fail(f"generated backdrop output is missing: {output}")
            if output_path.read_bytes() != canonical_bytes:
                fail(f"generated backdrop output drifted from {canonical_assets[token_name]}: {output}")

    navigation = token_path(contract, "navigation")
    if navigation.get("tabCount") != 5 or navigation.get("tabs") != [
        "home",
        "library",
        "clubs",
        "search",
        "account",
    ]:
        fail("navigation contract must retain exactly the current five tabs")
    if "active tab returns it to its root" not in str(navigation.get("selectionRule", "")):
        fail("navigation contract must define active-tab root reset")
    badges = navigation.get("badges")
    if not isinstance(badges, dict) or badges.get("isTab") is not False or badges.get("presentation") != "pushedDestination":
        fail("Badges must remain a pushed destination, not a tab")
    achievements = token_path(contract, "components.achievementMedallion")
    if achievements.get("status") != "implemented" or token_path(contract, "components.statusBadge").get("status") != "current":
        fail("StatusBadge and AchievementMedallion statuses drifted")
    highlight = achievements.get("highlight")
    if not isinstance(highlight, dict):
        fail("AchievementMedallion highlight token is missing")
    if resolve_token(contract, highlight.get("foregroundOpacity")) != 0.16:
        fail("AchievementMedallion foreground highlight opacity drifted")
    if resolve_token(contract, highlight.get("accentOpacity")) != 0.088:
        fail("AchievementMedallion accent highlight opacity drifted")

    # Compare the semantic palette against both runtime theme files. This is intentionally
    # name-mapped: iOS/Android symbols use the same semantic names even though primitive names are
    # descriptive in JSON.
    swift = (ROOT / "app-ios/Bookclub/BookclubTheme.swift").read_text(encoding="utf-8")
    kotlin = (ROOT / "app-android/app/src/main/java/com/bookclub/app/ui/theme/Theme.kt").read_text(
        encoding="utf-8"
    )
    motion = swift.split("enum BookclubMotion {", 1)[1].split("enum BookclubBadgeMetric", 1)[0]
    if re.search(r"badgeLightOpacity:\s*Double\s*=\s*0\.16(?![0-9])", motion) is None:
        fail("iOS badge foreground highlight opacity drifted from the token")
    if re.search(r"badgeSecondaryLightOpacity:\s*Double\s*=\s*0\.088(?![0-9])", motion) is None:
        fail("iOS badge accent highlight opacity drifted from the token")
    android_motion = kotlin.split("object BookclubMotion {", 1)[1].split("/** Compact Badges geometry", 1)[0]
    if re.search(r"badgeLightOpacity\s*=\s*0\.16f", android_motion) is None:
        fail("Android badge foreground highlight opacity drifted from the token")
    if re.search(r"badgeSecondaryLightOpacity\s*=\s*0\.088f", android_motion) is None:
        fail("Android badge accent highlight opacity drifted from the token")

    cover_sizes = {
        "largeWidth": float(resolve_token(contract, cover["sizes"]["large"])),
        "heroWidth": float(resolve_token(contract, cover["sizes"]["hero"])),
        "mediumWidth": float(resolve_token(contract, cover["sizes"]["medium"])),
        "smallWidth": float(resolve_token(contract, cover["sizes"]["small"])),
    }
    swift_cover_metric = swift.split("enum BookclubCoverMetric {", 1)[1].split("\n}", 1)[0]
    kotlin_cover_metric = kotlin.split("object BookclubCoverMetric {", 1)[1].split("\n}", 1)[0]
    ios_cover_sizes = {
        name: float(value)
        for name, value in re.findall(
            r"static let (\w+): CGFloat = ([0-9.]+)", swift_cover_metric
        )
        if name in cover_sizes
    }
    android_cover_sizes = {
        name: float(value)
        for name, value in re.findall(r"val (\w+) = ([0-9.]+)\.dp", kotlin_cover_metric)
        if name in cover_sizes
    }
    if ios_cover_sizes != cover_sizes or android_cover_sizes != cover_sizes:
        fail("BookCover named widths drifted between the canonical contract and native mirrors")
    for source, label in ((swift_cover_metric, "iOS"), (kotlin_cover_metric, "Android")):
        ratio = re.search(r"heightToWidthRatio[^=]*=\s*([0-9.]+)", source)
        if ratio is None or float(ratio.group(1)) != 1.5:
            fail(f"{label} BookCover height-to-width ratio drifted from 1.5")

    swift_library_metric = swift.split("enum BookclubLibraryCardMetric {", 1)[1].split("\n}", 1)[0]
    kotlin_library_metric = kotlin.split("object BookclubLibraryCardMetric {", 1)[1].split("\n}", 1)[0]
    for source, label in ((swift_library_metric, "iOS"), (kotlin_library_metric, "Android")):
        for symbol in (
            "gridColumnCount",
            "gridGap",
            "cardInset",
            "contentGap",
            "coverInlineInset",
            "metadataGap",
            "titleLineCount",
            "authorLineCount",
            "footerBaseHeight",
            "compactStatusMaxWidth",
        ):
            if symbol not in source:
                fail(f"{label} LibraryBookCard metric is missing {symbol}")

    swift_progress_metric = swift.split("enum BookclubProgressBarMetric {", 1)[1].split("\n}", 1)[0]
    kotlin_progress_metric = kotlin.split("object BookclubProgressBarMetric {", 1)[1].split("\n}", 1)[0]
    if "trackHeight: CGFloat = 8" not in swift_progress_metric or "trackHeight = 8.dp" not in kotlin_progress_metric:
        fail("ProgressBar track height drifted from the canonical 8pt/dp token")

    ios_navigation = (ROOT / "app-ios/Bookclub/AppShellView.swift").read_text(encoding="utf-8")
    ios_select_tab = ios_navigation.split("mutating func selectTab(_ tab: AppTab) {", 1)[1].split("\n    }", 1)[0]
    if "path.removeAll()" not in ios_select_tab or "guard" in ios_select_tab:
        fail("iOS active-tab selection must clear the pushed path")
    ios_tab_button = swift.split("struct BookclubTabBar<Tab: Hashable>: View", 1)[1].split(
        "struct BookclubAuthHeader", 1
    )[0]
    if "selection = item.tab" not in ios_tab_button or "guard !isSelected" in ios_tab_button:
        fail("iOS TabBar must deliver active-tab presses to the router")

    android_navigation = (
        ROOT / "app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt"
    ).read_text(encoding="utf-8")
    android_select_tab = android_navigation.split(
        "internal fun BookclubUiState.selectingTab", 1
    )[1].split("\n)", 1)[0]
    for required in ("selectedTab = tab", "detailRoute = null", "detailBackStack = emptyList()"):
        if required not in android_select_tab:
            fail(f"Android active-tab root transition is missing {required}")

    ios_library = (ROOT / "app-ios/Bookclub/LibraryView.swift").read_text(encoding="utf-8")
    for required in (
        "libraryGridColumns",
        "BookclubCoverMetric.widthToHeightRatio",
        "LibraryMetadataSlot",
        "BookclubTextStyle.labelBold.lineHeight * CGFloat(BookclubLibraryCardMetric.titleLineCount)",
        "BookclubTextStyle.labelSm.lineHeight * CGFloat(BookclubLibraryCardMetric.authorLineCount)",
        "LibraryStatusSlot",
    ):
        if required not in ios_library:
            fail(f"iOS LibraryBookCard implementation is missing {required}")
    if "reservesSpace: true" in ios_library:
        fail("iOS LibraryBookCard must not delegate metadata geometry to reservesSpace")
    android_library = (
        ROOT / "app-android/app/src/main/java/com/bookclub/app/ui/ReadingScreens.kt"
    ).read_text(encoding="utf-8")
    for required in (
        "BookclubLibraryCardMetric.gridColumnCount",
        "BookclubCoverMetric.widthToHeightRatio",
        "fillsWidth = true",
        "LibraryMetadataSlot",
        "BookclubThemeValues.type.labelBold.lineHeight.toDp()",
        "BookclubThemeValues.type.labelSmall.lineHeight.toDp()",
        "maxOf(BookclubLibraryCardMetric.footerBaseHeight, labelLineHeight)",
    ):
        if required not in android_library:
            fail(f"Android LibraryBookCard implementation is missing {required}")
    if "minLines = BookclubLibraryCardMetric" in android_library:
        fail("Android LibraryBookCard must not delegate metadata geometry to Text.minLines")
    swift_page = swift.split("struct BookclubPage<Content: View>: View", 1)[1].split(
        "struct BookclubSectionHeader", 1
    )[0]
    if ".frame(maxWidth: .infinity, alignment: .leading)" not in swift_page or (
        ".frame(maxWidth: .infinity, maxHeight: .infinity)" not in swift_page
    ):
        fail("iOS Page must claim the full viewport before applying its content inset")

    android_components = (
        ROOT / "app-android/app/src/main/java/com/bookclub/app/ui/components/BookclubComponents.kt"
    ).read_text(encoding="utf-8")
    android_page = android_components.split("fun BookclubPage(", 1)[1].split(
        "private fun BookclubPageBackdrop", 1
    )[0]
    if "modifier.fillMaxSize()" not in android_page or ".fillMaxSize()" not in android_page:
        fail("Android Page must claim the full viewport before applying its content inset")

    ios_shared_reading = (
        ROOT / "app-ios/Bookclub/SharedReadingView.swift"
    ).read_text(encoding="utf-8")
    if "backdrop: .literary" not in ios_shared_reading:
        fail("iOS Shared Reading detail must render the literary PageBackdrop")

    android_shared_reading = (
        ROOT / "app-android/app/src/main/java/com/bookclub/app/ui/SharedReadingScreen.kt"
    ).read_text(encoding="utf-8")
    if "backdrop = PageBackdrop.Literary" not in android_shared_reading:
        fail("Android Shared Reading detail must render the literary PageBackdrop")

    ios_home = (ROOT / "app-ios/Bookclub/HomeView.swift").read_text(encoding="utf-8")
    if "BookclubPage(flow: .page, backdrop: .home)" not in ios_home:
        fail("iOS Home must render the dedicated home PageBackdrop")
    ios_club_detail = (ROOT / "app-ios/Bookclub/ClubsView.swift").read_text(encoding="utf-8")
    if "backdrop: .clubDetail" not in ios_club_detail:
        fail("iOS Club detail must render the dedicated clubDetail PageBackdrop")
    ios_account = (ROOT / "app-ios/Bookclub/AccountTabView.swift").read_text(encoding="utf-8")
    if "BookclubPage(flow: .page, backdrop: .literary)" not in ios_account:
        fail("iOS Account must retain the literary PageBackdrop")
    swift_backdrop = swift.split("struct BookclubPageBackdrop: View", 1)[1].split(
        "enum BookclubPageDecoration", 1
    )[0]
    if "accessibilityReduceTransparency" in swift_backdrop or "!reduceTransparency" in swift_backdrop:
        fail("iOS Reduce Transparency must not remove static PageBackdrop artwork")

    android_home = (
        ROOT / "app-android/app/src/main/java/com/bookclub/app/ui/ReadingScreens.kt"
    ).read_text(encoding="utf-8")
    if "BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.Home)" not in android_home:
        fail("Android Home must render the dedicated Home PageBackdrop")
    android_club_detail = (
        ROOT / "app-android/app/src/main/java/com/bookclub/app/ui/ClubScreens.kt"
    ).read_text(encoding="utf-8")
    if android_club_detail.count("backdrop = PageBackdrop.ClubDetail") < 2:
        fail("Android Club detail loading and content states must render ClubDetail PageBackdrop")
    android_account = (
        ROOT / "app-android/app/src/main/java/com/bookclub/app/ui/AccountScreen.kt"
    ).read_text(encoding="utf-8")
    if "BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.Literary)" not in android_account:
        fail("Android Account must retain the Literary PageBackdrop")

    # The JSON is authoritative, but both native mirrors must expose the same named rhythm.
    # Parsing the deliberately small Primitive/Semantic blocks makes spacing drift executable:
    # a changed 8dp label gap or an invented platform-only primitive fails this check.
    canonical_spacing = token_path(contract, "primitives.space")
    expected_spacing = {name: float(value) for name, value in canonical_spacing.items()}
    swift_space = swift.split("enum BookclubSpace {", 1)[1].split("enum BookclubRadius", 1)[0]
    swift_primitives = swift_space.split("enum Primitive {", 1)[1].split("\n    }", 1)[0]
    ios_spacing = {
        name: float(value)
        for name, value in re.findall(
            r"static let (\w+): CGFloat = ([0-9.]+)", swift_primitives
        )
    }
    kotlin_space = kotlin.split("object BookclubSpace {", 1)[1].split(
        "enum class BookclubPageFlow", 1
    )[0]
    kotlin_primitives = kotlin_space.split("object Primitive {", 1)[1].split("\n    }", 1)[0]
    android_spacing = {
        name: float(value)
        for name, value in re.findall(r"val (\w+) = ([0-9.]+)\.dp", kotlin_primitives)
    }
    if ios_spacing != expected_spacing:
        fail(f"iOS spacing primitives drifted from the canonical scale: {ios_spacing}")
    if android_spacing != expected_spacing:
        fail(f"Android spacing primitives drifted from the canonical scale: {android_spacing}")

    expected_semantic_spacing = {
        name: str(value["ref"]).rsplit(".", 1)[1]
        for name, value in semantic_space.items()
        if name
        in {
            "metadataOptical",
            "inlineIconLabel",
            "labelControl",
            "sectionContent",
            "relatedSiblings",
            "pageHorizontalInset",
            "cardInset",
            "fieldGroup",
            "pageSection",
            "pageEnd",
        }
    }
    swift_semantic = swift_space.split("enum Semantic {", 1)[1].split("\n    }", 1)[0]
    ios_semantic_spacing = dict(
        re.findall(r"static let (\w+): CGFloat = Primitive\.(\w+)", swift_semantic)
    )
    kotlin_semantic = kotlin_space.split("object Semantic {", 1)[1].split("\n    }", 1)[0]
    android_semantic_spacing = dict(
        re.findall(r"val (\w+) = Primitive\.(\w+)", kotlin_semantic)
    )
    if ios_semantic_spacing != expected_semantic_spacing:
        fail("iOS semantic spacing aliases drifted from the canonical vocabulary")
    if android_semantic_spacing != expected_semantic_spacing:
        fail("Android semantic spacing aliases drifted from the canonical vocabulary")

    if not re.search(
        r"case \.page:\s*BookclubSpace\.pageSection.*case \.form:\s*BookclubSpace\.fieldGroup",
        swift,
        re.DOTALL,
    ):
        fail("iOS page/form flow no longer resolves to canonical section spacing")
    if not re.search(
        r"Page\(BookclubSpace\.pageSection\).*Form\(BookclubSpace\.fieldGroup\)",
        kotlin,
        re.DOTALL,
    ):
        fail("Android page/form flow no longer resolves to canonical section spacing")
    for legacy_pattern in (r"\bBookclubBadge\b", r"\bshowsPattern\b", r"typealias PageFlow"):
        if re.search(legacy_pattern, swift) or re.search(legacy_pattern, kotlin):
            fail(f"legacy design-system API remains in a runtime mirror: {legacy_pattern}")

    color_block = swift.split("enum BookclubColor {", 1)[1].split("enum BookclubEmphasis", 1)[0]
    ios_light = {
        name: light.lower()
        for name, light, _dark in re.findall(
            r"static let (\w+) = Color\.bookclub\(light: 0x([0-9a-fA-F]{6}), dark: 0x([0-9a-fA-F]{6})\)",
            color_block,
        )
    }
    ios_dark = {
        name: dark.lower()
        for name, _light, dark in re.findall(
            r"static let (\w+) = Color\.bookclub\(light: 0x([0-9a-fA-F]{6}), dark: 0x([0-9a-fA-F]{6})\)",
            color_block,
        )
    }
    android_light = parse_kotlin_palette(kotlin, "LightPalette")
    android_dark = parse_kotlin_palette(kotlin, "DarkPalette")
    for name in required_color_aliases:
        resolved = resolve_token(contract, semantic_color[name])
        ios_name = name[0].lower() + name[1:]
        expected_light = str(resolved["light"])[1:].lower()
        expected_dark = str(resolved["dark"])[1:].lower()
        if ios_light.get(ios_name) != expected_light or ios_dark.get(ios_name) != expected_dark:
            fail(f"iOS theme palette drifted from canonical semantic color {name}")
        if android_light.get(ios_name) != expected_light or android_dark.get(ios_name) != expected_dark:
            fail(f"Android theme palette drifted from canonical semantic color {name}")


def check_reactions() -> None:
    """Keep the Reactions destination, shared artwork card, and localized copy in lockstep."""

    contract = load_json_strict("design-system/design-tokens.json")
    card = token_path(contract, "components.clubReactionCard")
    if not isinstance(card, dict):
        fail("Club reactions card contract must be an object")
    if card.get("sectionTitleCopyKey") != "clubReactionsTitle":
        fail("Club reactions card must use the clubReactionsTitle section heading")
    if card.get("minimumHeight") != 120 or card.get("border") != "none":
        fail("Club reactions card geometry/border drifted")
    artwork = card.get("artwork")
    label = card.get("label")
    if not isinstance(artwork, dict) or not isinstance(label, dict):
        fail("Club reactions card artwork/label contract is incomplete")
    if (
        artwork.get("asset") != "assets/illustration/club-reactions-card.png"
        or artwork.get("sourceAspectRatio") != "2:1"
        or artwork.get("fit") != "aspect-fill"
        or artwork.get("focalPoint") != {"x": 0.5, "y": 0.5}
    ):
        fail("Club reactions card artwork source/crop contract drifted")
    label_minimum_height = label.get("minimumHeight")
    if (
        label.get("copyKey") != "reactionsSeeAll"
        or not isinstance(label_minimum_height, dict)
        or label_minimum_height.get("ref") != "semantic.size.buttonMedium"
    ):
        fail("Club reactions card must expose the localized See all action")
    visibility = str(card.get("visibility", "")).lower()
    if "personal" not in visibility or "clubbook" not in visibility:
        fail("Club reactions card visibility must cover both personal-book and ClubBook Reactions sections")
    interaction = str(label.get("interaction", "")).lower()
    if "personal-book" not in interaction or "clubbook" not in interaction:
        fail("Club reactions card CTA must name both personal-book and ClubBook route contexts")

    page = token_path(contract, "components.reactionsPage")
    if not isinstance(page, dict) or "content-driven" not in str(page.get("placement", "")):
        fail("Reactions page must keep its header and controls content-driven")
    if "fixed hero gap" not in str(page.get("placement", "")):
        fail("Reactions page contract must prohibit a fixed hero gap")
    action_rule = str(page.get("actionRule", "")).lower()
    for marker in ("audience", "page", "compose", "review", "publish"):
        if marker not in action_rule:
            fail(f"Reactions composer contract must describe the audience/page/compose/review flow ({marker})")
    if "defaults to private" in action_rule or "reading pass" in action_rule:
        fail("Reactions composer contract must not prescribe a private default or reading-pass context")

    master = ROOT / str(artwork["asset"])
    if not master.is_file() or png_metadata(master) != (1774, 887, 8, 2):
        fail("Club reactions card master must remain the approved 1774x887 RGB PNG")
    master_bytes = master.read_bytes()
    packaged_card = (
        ROOT / "app-ios/Bookclub/Resources/Assets.xcassets/"
        "ClubReactionsCard.imageset/ClubReactionsCard.png"
    )
    android_card = ROOT / "app-android/app/src/main/res/drawable-nodpi/club_reactions_card.png"
    for output in (packaged_card, android_card):
        if not output.is_file() or output.read_bytes() != master_bytes:
            fail(f"packaged Club reactions artwork drifted from {artwork['asset']}: {output.relative_to(ROOT)}")

    # The phone backdrops are deterministic derivatives of the shared card master. Validate both
    # their dimensions and all generated mirrors, while leaving their pixel synthesis to the
    # asset builder itself.
    generator = (ROOT / "assets/scripts/build-app-assets.swift").read_text(encoding="utf-8")
    for marker in (
        "func renderReactionBackdrop(_ image: NSImage, surface: NSColor)",
        "load(clubReactionsCard)",
        "to: reactionBackdropLight",
        "to: reactionBackdropDark",
        'iosOriginalImageSet("ClubReactionsCard", source: clubReactionsCard)',
        'androidOriginalDrawable("club_reactions_card", source: clubReactionsCard',
    ):
        if marker not in generator:
            fail(f"reactions asset generator is missing {marker}")
    for name, ios_name, android_name in (
        (
            "backdropReactionsLight",
            "PageBackdropReactionsLight",
            "page_backdrop_reactions_light.png",
        ),
        (
            "backdropReactionsDark",
            "PageBackdropReactionsDark",
            "page_backdrop_reactions_dark.png",
        ),
    ):
        source = ROOT / str(token_path(contract, "primitives.asset")[name])
        if not source.is_file() or png_metadata(source) != (853, 1844, 8, 6):
            fail(f"{name} must be an 853x1844 RGBA PNG")
        ios_output = ROOT / f"app-ios/Bookclub/Resources/Assets.xcassets/{ios_name}.imageset/{ios_name}.png"
        android_output = ROOT / f"app-android/app/src/main/res/drawable-nodpi/{android_name}"
        for output in (ios_output, android_output):
            if not output.is_file() or output.read_bytes() != source.read_bytes():
                fail(f"generated reactions backdrop drifted from {source.relative_to(ROOT)}: {output.relative_to(ROOT)}")

    swift_theme = (ROOT / "app-ios/Bookclub/BookclubTheme.swift").read_text(encoding="utf-8")
    swift_backdrop = swift_theme.split("enum PageBackdrop: Equatable {", 1)[1].split(
        "/// Decorative page art", 1
    )[0]
    for marker in (
        "case reactions",
        'case (.reactions, .light): "PageBackdropReactionsLight"',
        'case (.reactions, .dark): "PageBackdropReactionsDark"',
    ):
        if marker not in swift_backdrop:
            fail(f"iOS Reactions PageBackdrop mapping is missing {marker}")

    kotlin_theme = (ROOT / "app-android/app/src/main/java/com/bookclub/app/ui/theme/Theme.kt").read_text(
        encoding="utf-8"
    )
    kotlin_backdrop = kotlin_theme.split("enum class PageBackdrop", 1)[1].split("}", 1)[0]
    if "Reactions" not in kotlin_backdrop:
        fail("Android PageBackdrop enum is missing Reactions")
    kotlin_components = (
        ROOT / "app-android/app/src/main/java/com/bookclub/app/ui/components/BookclubComponents.kt"
    ).read_text(encoding="utf-8")
    kotlin_mapping = kotlin_components.split("private fun BookclubPageBackdrop", 1)[1].split(
        "private fun BookclubPatternBackground", 1
    )[0]
    for marker in (
        "PageBackdrop.Reactions ->",
        "R.drawable.page_backdrop_reactions_dark",
        "R.drawable.page_backdrop_reactions_light",
    ):
        if marker not in kotlin_mapping:
            fail(f"Android Reactions PageBackdrop mapping is missing {marker}")

    ios_reactions = (ROOT / "app-ios/Bookclub/ReactionsFeature.swift").read_text(encoding="utf-8")
    ios_header = ios_reactions.split("private var heroStage", 1)[1].split(
        "private var scopeSelector", 1
    )[0]
    for marker in ("BookclubPage(flow: .form, backdrop: .reactions", "frame(minHeight: BookclubReactionsPageMetric.rowActionBox)"):
        if marker not in ios_reactions:
            fail(f"iOS Reactions destination is missing {marker}")
    if re.search(r"(?:height|frame)\([^\n]*(?:320|260)", ios_header):
        fail("iOS Reactions header must not reserve a fixed 320/260pt hero")
    if "heroStage\n            utilityControls\n            reactionAddControl" not in ios_reactions:
        fail("iOS Reactions page must keep Add reaction below the utility control group")
    utility_block = ios_reactions.split("private var utilityControls", 1)[1].split(
        "@ViewBuilder\n    private var reactionAddControl", 1
    )[0]
    if "reactionAddControl" in utility_block:
        fail("iOS Reactions utility group must not contain the Add reaction action")
    if "showsDisclosure: scope == .yours" not in ios_reactions:
        fail("iOS Reactions privacy control must hide disclosure in read-only Club scope")
    if "clubOptions.contains(where:" not in ios_reactions:
        fail("iOS selected ClubBook scope must remain fenced to current eligible options")

    android_reactions = (
        ROOT / "app-android/app/src/main/java/com/bookclub/app/ui/ReactionsScreen.kt"
    ).read_text(encoding="utf-8")
    android_header = android_reactions.split('item(key = "reactions-controls")', 1)[1].split(
        "BoxWithConstraints", 1
    )[0]
    for marker in ("backdrop = PageBackdrop.Reactions", "heightIn(min = BookclubReactionsPageMetric.rowActionBox)"):
        if marker not in android_reactions:
            fail(f"Android Reactions destination is missing {marker}")
    if re.search(r"(?:height|heightIn)\([^\n]*(?:320|260)", android_header):
        fail("Android Reactions header must not reserve a fixed 320/260dp hero")

    # Both platforms must use one artwork card and the same localized See all action from the
    # personal-book and ClubBook surfaces; a second, platform-only card would drift silently.
    ios_personal = (ROOT / "app-ios/Bookclub/UserBookView.swift").read_text(encoding="utf-8")
    ios_club = (ROOT / "app-ios/Bookclub/ClubVaultView.swift").read_text(encoding="utf-8")
    android_personal = (
        ROOT / "app-android/app/src/main/java/com/bookclub/app/ui/PersonalBookScreen.kt"
    ).read_text(encoding="utf-8")
    android_club = (ROOT / "app-android/app/src/main/java/com/bookclub/app/ui/ClubScreens.kt").read_text(
        encoding="utf-8"
    )
    for source, label_name in (
        (ios_personal, "iOS personal book"),
        (ios_club, "iOS ClubBook"),
        (android_personal, "Android personal book"),
        (android_club, "Android ClubBook"),
    ):
        if "reactionsSeeAll" not in source or "ClubReactionsCard" not in source:
            fail(f"{label_name} surface is missing the shared ClubReactionsCard See all CTA")
    if ios_club.count("struct ClubReactionsCard: View") != 1 or android_club.count("ClubReactionsCard(") < 1:
        fail("shared ClubReactionsCard implementation is missing")

    ios_copy = (ROOT / "app-ios/Bookclub/AppSettings.swift").read_text(encoding="utf-8")
    catalog_keys = {entry["key"] for entry in load_json("fixtures/product/copy-catalog.json")["entries"]}
    for key in (
        "reactionsTitle",
        "reactionsSeeAll",
        "reactionsAdd",
        "reactionsComposerTitle",
        "reactionsChooseReaction",
        "reactionsWholeBookOption",
        "reactionsSpecificPage",
        "reactionsReadingPass",
        "reactionsAudience",
    ):
        if key not in catalog_keys:
            fail(f"copy catalog is missing Reactions key {key}")
    for marker in (
        "var clubReactionsTitle: String { reactionsTitle }",
        "var reactionsSeeAll: String",
        "var reactionsAdd: String",
    ):
        if marker not in ios_copy:
            fail(f"iOS Reactions copy source is missing {marker}")

    # Keep the new composer contract explicit: PageReaction creation is a blank content union
    # with an audience-first, single-page, compose, and review flow. Legacy annotation values
    # remain readable for compatibility, but they are not creation presets.
    ios_composer = ios_reactions.split("struct PageReactionComposerSheet: View", 1)[1]
    for marker in (
        "struct PageReactionComposerSeed: Sendable",
        "enum PageReactionComposerStep: Int, CaseIterable, Hashable, Sendable",
        "case audience, pages, compose, review",
        "enum PageReactionComposerAudience: Hashable, Sendable",
        "case onlyYou, everyone, personalized",
        "private typealias AudienceChoice = PageReactionComposerAudience",
        "private typealias Step = PageReactionComposerStep",
        "bookPageEnd",
        "PageReactionContent",
        "reactionsReviewPublish",
    ):
        if marker not in ios_reactions:
            fail(f"iOS Reactions composer is missing {marker}")
    ios_seed = ios_reactions.split("struct PageReactionComposerSeed", 1)[1].split(
        "/// Native, content-driven PageReaction composer", 1
    )[0]
    for marker in (
        "var step: PageReactionComposerStep = .audience",
        "var audience: PageReactionComposerAudience = .onlyYou",
        "var text = \"\"",
        "var mediaData: Data?",
        "var mediaKind: PageReactionComposerMediaKind?",
        "var altText = \"\"",
    ):
        if marker not in ios_seed:
            fail(f"iOS Reactions composer seed must remain empty and audience-first ({marker})")
    for marker in (
        "case .audience: audienceStep",
        "case .pages: pagesStep",
        "case .compose: composeStep",
        "case .review: reviewStep",
        "private var pageIsValid",
        "onPublish(page, content, selectedVisibility, selectedClubIDs)",
        "PhotosPicker(selection: $photoItem, matching: .images)",
        ".fileImporter(isPresented: $isImportingGIF",
        "base64EncodedString()",
        "PageReactionPersonalizedClubPicker",
        "showsTopScrim: false",
        "reactionsPagePlaceholder",
    ):
        if marker not in ios_composer:
            fail(f"iOS Reactions composer is missing ordered single-page/media support ({marker})")
    if "readingRecord" in ios_composer or "ReactionKind" in ios_composer:
        fail("iOS PageReaction composer must not depend on reading records or emotion presets")
    for marker in (
        "let sourceBook = entry?.book ?? book",
        "pageCount: sourceBook.pageCount",
        "store.updateNoteAudience",
        "store.deleteReaction",
    ):
        if marker not in ios_reactions:
            fail(f"iOS Reactions must keep current-book and legacy annotation seams ({marker})")
    ios_transport = (ROOT / "app-ios/Bookclub/PageReactionService.swift").read_text(encoding="utf-8")
    for marker in ("validatePageReactionInput", "validatePageReactionPatch", "PageReactionContentInput"):
        if marker not in ios_transport:
            fail(f"iOS PageReaction transport is missing {marker}")
    if "ReadingRecord" in ios_transport or "readingRecord" in ios_transport:
        fail("iOS PageReaction transport must remain separate from ReadingRecord")
    kotlin_models = (ROOT / "app-android/app/src/main/java/com/bookclub/app/core/product/ReactionsModels.kt").read_text(
        encoding="utf-8"
    )
    for marker in (
        "data object Excited",
        "data object Moved",
        "data object Surprised",
        "data object Confused",
        "data object Sad",
    ):
        if marker not in kotlin_models:
            fail(f"Android Reactions model is missing {marker}")
    android_composer = android_reactions.split("internal fun PageReactionComposerDialog", 1)[1].split(
        "private fun beginPageReactionMediaImport", 1
    )[0]
    for marker in (
        "internal enum class PageReactionComposerStep { Audience, Pages, Compose, Review }",
        "internal enum class PageReactionComposerAudience { OnlyYou, Everyone, Personalized }",
        "private enum class PageReactionMediaKind { Image, Gif }",
        "internal data class PageReactionComposerSeed(",
        "val step: PageReactionComposerStep = PageReactionComposerStep.Audience",
        "val audience: PageReactionComposerAudience = PageReactionComposerAudience.OnlyYou",
        "val text: String = \"\"",
        "val altText: String = \"\"",
        "val mediaBytes: ByteArray? = null",
        "val mediaMimeType: String = \"image/jpeg\"",
        "val mediaIsGif: Boolean = false",
        "PageReactionPersonalizedClubPickerDialog",
        "eligibleClubBookIDs",
        "seed: PageReactionComposerSeed = PageReactionComposerSeed()",
    ):
        if marker not in android_reactions:
            fail(f"Android Reactions composer is missing its production seed types ({marker})")
    for marker in (
        "var step by remember(seed) { mutableStateOf(seed.step) }",
        "var audience by remember(seed) { mutableStateOf(seed.audience) }",
        "var text by remember(seed) { mutableStateOf(seed.text) }",
        "var media by remember(seed) {",
        "seed.mediaBytes?.let { bytes ->",
        "PageReactionComposerStep.Audience ->",
        "PageReactionComposerStep.Pages ->",
        "PageReactionComposerStep.Compose ->",
        "PageReactionComposerStep.Review ->",
        "ActivityResultContracts.GetContent()",
    ):
        if marker not in android_composer:
            fail(f"Android Reactions composer is missing ordered blank/single-page/media support ({marker})")
    for marker in ("bookPageEnd = null", "Base64.encodeToString(media.bytes, Base64.NO_WRAP)"):
        if marker not in android_reactions:
            fail(f"Android Reactions composer is missing single-page/media encoding ({marker})")
    if "ReactionKind." in android_composer or "readingRecord" in android_composer:
        fail("Android PageReaction composer must not depend on emotion presets or reading records")
    for marker in (
        "val reactionBookPageCount = entry?.pageCount",
        "pageCount = reactionBookPageCount",
        "actions.updateBookNoteAudience",
        "actions.deleteBookReaction",
    ):
        if marker not in android_reactions:
            fail(f"Android Reactions must keep current-book and legacy annotation seams ({marker})")
    android_transport = (ROOT / "app-android/app/src/main/java/com/bookclub/app/core/product/PageReactionService.kt").read_text(
        encoding="utf-8"
    )
    for marker in ("OperationId.CREATE_USER_BOOK_PAGE_REACTION", "executeDecoded", "executeBytes", "PageReactionContentInput"):
        if marker not in android_transport:
            fail(f"Android PageReaction transport is missing {marker}")
    if "ReadingRecord" in android_transport or "readingRecord" in android_transport:
        fail("Android PageReaction transport must remain separate from ReadingRecord")

    behavior = load_json_strict("fixtures/product/behavior-scenarios.json")
    scenarios = behavior.get("scenarios", []) if isinstance(behavior, dict) else []
    scenario_by_id = {scenario.get("id"): scenario for scenario in scenarios}
    vault_reactions = scenario_by_id.get("club.vault-reactions-card", {})
    vault_expectations = " ".join(vault_reactions.get("expect", []))
    if "See all / Ver todas" not in vault_expectations or "personal book's own Reactions" not in vault_expectations:
        fail("Club reactions fixture must cover the shared See all card on both eligible surfaces")
    composer_expectations = " ".join(scenario_by_id.get("reactions.composer-contract", {}).get("expect", []))
    for marker in ("Only you", "Everyone", "Personalized", "single page", "retry after a failed request"):
        if marker not in composer_expectations:
            fail(f"Reactions composer fixture is missing {marker}")


def parse_kotlin_palette(source: str, constructor: str) -> dict[str, str]:
    match = re.search(
        rf"private val {constructor} = BookclubPalette\((.*?)\n\)", source, re.DOTALL
    )
    if match is None:
        fail(f"Android {constructor} palette is missing")
    return {
        name: value.lower()
        for name, value in re.findall(r"(\w+)\s*=\s*Color\(0xFF([0-9A-Fa-f]{6})\)", match.group(1))
    }


def check_theme() -> None:
    swift = (ROOT / "app-ios/Bookclub/BookclubTheme.swift").read_text(encoding="utf-8")
    kotlin = (
        ROOT / "app-android/app/src/main/java/com/bookclub/app/ui/theme/Theme.kt"
    ).read_text(encoding="utf-8")
    color_block = swift.split("enum BookclubColor {", 1)[1].split("enum BookclubEmphasis", 1)[0]
    ios_light: dict[str, str] = {}
    ios_dark: dict[str, str] = {}
    for name, light, dark in re.findall(
        r"static let (\w+) = Color\.bookclub\(light: 0x([0-9a-fA-F]{6}), dark: 0x([0-9a-fA-F]{6})\)",
        color_block,
    ):
        ios_light[name] = light.lower()
        ios_dark[name] = dark.lower()
    for name, value in re.findall(r"static let (\w+) = Color\(hex: 0x([0-9a-fA-F]{6})\)", color_block):
        ios_light[name] = value.lower()
        ios_dark[name] = value.lower()

    android_light = parse_kotlin_palette(kotlin, "LightPalette")
    android_dark = parse_kotlin_palette(kotlin, "DarkPalette")
    if ios_light != android_light:
        fail(f"Android light palette drifted from iOS: {ios_light.items() ^ android_light.items()}")
    if ios_dark != android_dark:
        fail(f"Android dark palette drifted from iOS: {ios_dark.items() ^ android_dark.items()}")

    ios_pairs = Counter(
        (light.lower(), dark.lower())
        for light, dark in re.findall(
            r"\.bookclub\(light: 0x([0-9a-fA-F]{6}), dark: 0x([0-9a-fA-F]{6})\)",
            swift,
        )
    )
    # The canonical role map above provides a name-by-name failure. For extended accents and
    # grades, require every iOS light/dark pair to occur together in Android's theme source.
    for light, dark in ios_pairs:
        light_literal = f"Color(0xFF{light.upper()})"
        dark_literal = f"Color(0xFF{dark.upper()})"
        if light_literal not in kotlin or dark_literal not in kotlin:
            fail(f"Android theme is missing iOS colour pair {light}/{dark}")

    saturation = re.search(r"clubTapeInactiveSaturation\s*=\s*([0-9.]+)", swift)
    if saturation is None or f"clubTapeInactiveSaturation = {saturation.group(1)}f" not in kotlin:
        fail("Club-tape inactive saturation drifted from iOS")

    swift_badge_metric = swift.split("enum BookclubBadgeMetric {", 1)[1].split("\n}", 1)[0]
    kotlin_badge_metric = kotlin.split("object BookclubBadgeMetric {", 1)[1].split("\n}", 1)[0]
    if "static let progressStroke: CGFloat = 2" not in swift_badge_metric:
        fail("iOS Badges progress stroke drifted from the canonical token")
    if "val progressStroke = 2.dp" not in kotlin_badge_metric:
        fail("Android Badges progress stroke drifted from the canonical token")
    if "static let narrowWidthThreshold: CGFloat = 360" not in swift_badge_metric:
        fail("iOS Badges narrow breakpoint is not tokenized")
    if "val narrowWidthThreshold = 360.dp" not in kotlin_badge_metric:
        fail("Android Badges narrow breakpoint is not tokenized")


def check_copy_catalog() -> None:
    catalog = load_json("fixtures/product/copy-catalog.json")
    if catalog["schemaVersion"] != 1 or "BookclubCopy" not in catalog["sourceOfTruth"]:
        fail("copy catalog does not identify current iOS BookclubCopy as its source")
    entries = catalog["entries"]
    if catalog["count"] != len(entries):
        fail("copy catalog count is stale")
    keys = [entry["key"] for entry in entries]
    if len(keys) != len(set(keys)):
        fail("copy catalog contains duplicate keys")
    if any(not entry["enUS"] or not entry["ptBR"] for entry in entries):
        fail("copy catalog contains an empty language variant")


def check_badges() -> None:
    """Validate the server-shaped badge fixture, catalogue seam, and platform resources."""

    fixture = load_json_strict("fixtures/product/badges-response.json")
    if not isinstance(fixture, dict) or fixture.get("schemaVersion") != 1:
        fail("badge response fixture must be schema version 1")
    if "GET /v1/badges" not in str(fixture.get("sourceOfTruth", "")):
        fail("badge response fixture must name the versioned getBadges operation")

    order = fixture.get("catalogueOrder")
    if order != list(BADGE_IDS):
        fail("badge fixture catalogue order drifted from the immutable 36-item catalogue")

    catalogue = fixture.get("catalogue")
    if not isinstance(catalogue, list) or len(catalogue) != len(BADGE_IDS):
        fail("badge fixture must contain exactly 36 canonical definitions")
    item_fields = {"id", "family", "title", "description", "threshold", "earnedAt", "seenAt"}
    expected_families = (
        ("first_events", 0, 5),
        ("library_milestones", 5, 17),
        ("reading_milestones", 17, 29),
        ("duration", 29, 36),
    )
    catalogue_by_id: dict[str, dict[str, object]] = {}
    for index, item in enumerate(catalogue):
        if not isinstance(item, dict) or set(item) != item_fields:
            fail(f"badge catalogue item {index} must match the complete API item shape")
        badge_id = item.get("id")
        if badge_id != BADGE_IDS[index] or badge_id in catalogue_by_id:
            fail(f"badge catalogue item {index} has an unstable or duplicate id")
        catalogue_by_id[str(badge_id)] = item
        family = next(
            family
            for family, start, end in expected_families
            if start <= index < end
        )
        if item.get("family") != family or not item.get("title") or not item.get("description"):
            fail(f"badge catalogue item {badge_id} has incomplete family or API copy")
        expected_threshold = None
        if family in {"library_milestones", "reading_milestones"}:
            expected_threshold = int(str(badge_id).rsplit("_", 1)[1])
        if (
            item.get("threshold") != expected_threshold
            or item.get("earnedAt") is not None
            or item.get("seenAt") is not None
        ):
            fail(f"badge catalogue item {badge_id} has invalid canonical threshold/date")

    def validate_families(
        response_name: str,
        families: object,
        expected: list[tuple[str, object, object, object]],
    ) -> None:
        if not isinstance(families, list) or len(families) != len(expected):
            fail(f"{response_name} must contain one progress object per known family")
        for index, (family, current, next_threshold, next_badge_id) in enumerate(expected):
            progress = families[index]
            if not isinstance(progress, dict) or set(progress) != {
                "family", "current", "nextThreshold", "nextBadgeId"
            }:
                fail(f"{response_name} family progress {index} has the wrong API shape")
            if (
                progress["family"],
                progress["current"],
                progress["nextThreshold"],
                progress["nextBadgeId"],
            ) != (family, current, next_threshold, next_badge_id):
                fail(f"{response_name} family progress drifted for {family}")
        duration = families[3]
        if any(duration[key] is not None for key in ("current", "nextThreshold", "nextBadgeId")):
            fail("duration family progress must keep every progress field null")

    def validate_response(
        response_name: str,
        response: object,
        expected_earned: set[str],
        expected_seen: set[str],
        expected_families_progress: list[tuple[str, object, object, object]],
    ) -> None:
        if not isinstance(response, dict) or set(response) - {"items", "families", "expectedEarnedOrder"}:
            fail(f"{response_name} response has unexpected fields")
        items = response.get("items")
        if not isinstance(items, list) or len(items) != len(BADGE_IDS):
            fail(f"{response_name} must contain the complete 36-item catalogue")
        if [item.get("id") for item in items if isinstance(item, dict)] != list(BADGE_IDS):
            fail(f"{response_name} item order must remain the server catalogue order")
        for item in items:
            if not isinstance(item, dict) or set(item) != item_fields:
                fail(f"{response_name} contains an incomplete API item")
            badge_id = str(item["id"])
            canonical = catalogue_by_id[badge_id]
            for field in ("family", "title", "description", "threshold"):
                if item[field] != canonical[field]:
                    fail(f"{response_name} changed canonical field {field} for {badge_id}")
            earned_at = item["earnedAt"]
            if earned_at is not None and not re.fullmatch(
                r"\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d+)?Z", str(earned_at)
            ):
                fail(f"{response_name} has a non-RFC3339 UTC earnedAt for {badge_id}")
            if (earned_at is not None) != (badge_id in expected_earned):
                fail(f"{response_name} earned set drifted for {badge_id}")
            seen_at = item["seenAt"]
            if seen_at is not None and not re.fullmatch(
                r"\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d+)?Z", str(seen_at)
            ):
                fail(f"{response_name} has a non-RFC3339 UTC seenAt for {badge_id}")
            if (seen_at is not None) != (badge_id in expected_seen):
                fail(f"{response_name} seen set drifted for {badge_id}")
        validate_families(response_name, response.get("families"), expected_families_progress)

    responses = fixture.get("responses")
    if not isinstance(responses, dict):
        fail("badge fixture is missing named response states")
    validate_response(
        "zeroEarned",
        responses.get("zeroEarned"),
        set(),
        set(),
        [
            ("first_events", 0, None, None),
            ("library_milestones", 0, 2, "library_books_2"),
            ("reading_milestones", 0, 2, "reading_books_2"),
            ("duration", None, None, None),
        ],
    )
    partial_earned = {"library_books_2", "first_book_added", "first_club_created", "reading_books_2"}
    validate_response(
        "partialEarned",
        responses.get("partialEarned"),
        partial_earned,
        set(),
        [
            ("first_events", 2, None, None),
            ("library_milestones", 2, 5, "library_books_5"),
            ("reading_milestones", 2, 5, "reading_books_5"),
            ("duration", None, None, None),
        ],
    )
    validate_response(
        "allEarned",
        responses.get("allEarned"),
        set(BADGE_IDS),
        set(),
        [
            ("first_events", 5, None, None),
            ("library_milestones", 1000, None, None),
            ("reading_milestones", 1000, None, None),
            ("duration", None, None, None),
        ],
    )
    empty = responses.get("empty")
    if empty != {"items": [], "families": []}:
        fail("empty badge response must stay an honest empty catalogue")

    partial = responses["partialEarned"]
    expected_partial_order = [
        item["id"]
        for item in sorted(
            (item for item in partial["items"] if item["earnedAt"] is not None),
            key=lambda item: item["earnedAt"],
            reverse=True,
        )
    ]
    if partial.get("expectedEarnedOrder") != expected_partial_order:
        fail("partial badge awards need a deterministic earnedAt-descending order")
    all_earned = responses["allEarned"]
    if all_earned.get("expectedEarnedOrder") != list(BADGE_IDS):
        fail("same-date badge awards must use catalogue order as their stable tie-break")

    edge_cases = fixture.get("edgeCases")
    if not isinstance(edge_cases, dict):
        fail("badge fixture is missing edge-case coverage")
    duplicates = edge_cases.get("duplicateUnknownMissing")
    if not isinstance(duplicates, dict):
        fail("badge fixture is missing duplicate/unknown/missing coverage")
    duplicate_items = duplicates.get("inputItems")
    if not isinstance(duplicate_items, list) or [item.get("id") for item in duplicate_items] != [
        "first_book_added", "first_book_added", "server_future"
    ]:
        fail("badge duplicate fixture must preserve the first duplicate and unknown input")
    if duplicates.get("expectedDeduplicatedIds") != ["first_book_added", "server_future"]:
        fail("badge duplicate fixture must define first-occurrence deduplication")
    if duplicates.get("missingKnownIds") != ["library_books_2"] or duplicates.get("unknownFamily") != "future_family":
        fail("badge duplicate fixture must identify missing known and unknown family cases")
    placeholder = edge_cases.get("missingArtPlaceholder")
    if not isinstance(placeholder, dict) or placeholder.get("item", {}).get("id") != "server_future":
        fail("badge fixture is missing safe missing-art placeholder coverage")
    if "placeholder" not in str(placeholder.get("expectedRendering", "")).lower():
        fail("missing-art fixture must require a placeholder")
    refresh = edge_cases.get("refreshPreservesSnapshot")
    if not isinstance(refresh, dict) or refresh.get("before") != "partialEarned" or refresh.get("expectedState") != "failed":
        fail("badge fixture is missing refresh-preservation semantics")
    if refresh.get("expectedItems") != "partialEarned.items" or refresh.get("expectedSelection") != "library_books_2":
        fail("badge refresh fixture must retain the previous items and selection")
    stale = edge_cases.get("staleSession")
    if not isinstance(stale, dict) or stale.get("currentSession") != "reader-b" or "ignore" not in str(stale.get("expected", "")):
        fail("badge fixture is missing stale-session fencing semantics")
    logout = edge_cases.get("logout")
    if not isinstance(logout, dict) or logout.get("expectedState") != "sessionLost" or logout.get("expectedItems") != [] or logout.get("expectedFamilies") != [] or logout.get("expectedSelection") is not None:
        fail("badge fixture is missing logout clearing semantics")

    layout = fixture.get("layoutMatrix")
    expected_layout = {
        "widths": [320, 360, 393, 430],
        "standardColumns": 4,
        "narrowBreakpointExclusive": 320,
        "narrowColumns": 3,
        "accessibilityColumns": 3,
        "pageInset": 20,
        "gridGap": 8,
        "artwork": 72,
        "expandedArtwork": 200,
        "homeArtwork": 96,
        "hitTargetIos": 44,
        "hitTargetAndroid": 48,
        "largeTextFontScaleAndroid": 1.5,
        "narrowBreakpointRule": "content width < 360 - 2 × pageInset",
        "homePreview": "one featured earned item in catalogue order; full-color decorative asset cycle when zero-earned or empty",
        "durationFamilyProgress": "all fields null",
    }
    if layout != expected_layout:
        fail("badge responsive fixture drifted from the approved layout trial")

    generator = (ROOT / "assets/scripts/build-app-assets.swift").read_text(encoding="utf-8")
    for marker in ("let badgeIDs = [", "iosOriginalImageSet(badgeID", "androidOriginalDrawable(", "directory: \"drawable-nodpi\""):
        if marker not in generator:
            fail(f"badge asset generator is missing its immutable output seam: {marker}")

    for badge_id in BADGE_IDS:
        master_path = ROOT / f"assets/illustration/badges/{badge_id}.png"
        ios_path = ROOT / f"app-ios/Bookclub/Resources/Assets.xcassets/{badge_id}.imageset/{badge_id}.png"
        android_path = ROOT / f"app-android/app/src/main/res/drawable-nodpi/{badge_id}.png"
        if not master_path.is_file() or not ios_path.is_file() or not android_path.is_file():
            fail(f"badge asset output is missing for {badge_id}")
        master = master_path.read_bytes()
        if master[:8] != b"\x89PNG\r\n\x1a\n" or len(master) < 26:
            fail(f"badge master is not a PNG for {badge_id}")
        width, height, bit_depth, color_type = struct.unpack(">IIBB", master[16:26])
        if (width, height, bit_depth, color_type) != (1254, 1254, 8, 6):
            fail(f"badge master must remain a 1254² 8-bit RGBA PNG for {badge_id}")
        expected_hash = hashlib.sha256(master).hexdigest()
        for output_path in (ios_path, android_path):
            output = output_path.read_bytes()
            if output != master:
                actual_hash = hashlib.sha256(output).hexdigest()
                fail(f"packaged badge {badge_id} drifted: expected {expected_hash}, got {actual_hash}")
        contents_path = ios_path.parent / "Contents.json"
        contents = load_json_strict(str(contents_path.relative_to(ROOT)))
        if contents.get("images") != [{"filename": f"{badge_id}.png", "idiom": "universal", "scale": "2x"}]:
            fail(f"iOS badge resource metadata drifted for {badge_id}")

    evidence = {
        "app-ios/Bookclub/Badges.swift": ("BadgeService", "BadgesStore", "getBadges"),
        "app-ios/Bookclub/BadgesView.swift": ("struct BadgesView", "narrowWidthThreshold", "AccessibilityFocusState", "badgeTurn"),
        "app-ios/Bookclub/AppShellView.swift": ("case .badges:", "BadgesView(store: badges)"),
        "app-android/app/src/main/java/com/bookclub/app/ui/BadgesScreen.kt": ("fun BadgesScreen", "BadgesLoadState", "contentDescription", "badgeTurnMillis"),
        "app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt": ("loadBadges", "distinctBy { it.id }", "sessionGeneration"),
    }
    for relative, markers in evidence.items():
        source = (ROOT / relative).read_text(encoding="utf-8")
        for marker in markers:
            if marker not in source:
                fail(f"Badges implementation evidence is missing {marker} in {relative}")


def check_behavior_and_screens() -> None:
    behavior = load_json("fixtures/product/behavior-scenarios.json")
    scenarios = behavior["scenarios"]
    identifiers = [scenario["id"] for scenario in scenarios]
    if len(identifiers) != len(set(identifiers)) or not identifiers:
        fail("behavior scenario IDs must be non-empty and unique")
    ios_source = "\n".join(
        path.read_text(encoding="utf-8", errors="ignore")
        for directory in (ROOT / "app-ios/Bookclub", ROOT / "app-ios/BookclubTests")
        for path in directory.glob("*.swift")
    )
    android_source = "\n".join(
        path.read_text(encoding="utf-8", errors="ignore")
        for directory in (ROOT / "app-android/app/src/main", ROOT / "app-android/app/src/test")
        for path in directory.rglob("*.kt")
    )
    for scenario in scenarios:
        if not scenario.get("given") or not scenario.get("expect") or not scenario.get("iosEvidence"):
            fail(f"behavior scenario {scenario['id']} is incomplete")
        for evidence in scenario["iosEvidence"]:
            candidate_path = evidence.split(maxsplit=1)[0]
            if (ROOT / candidate_path).is_file():
                continue
            symbol = re.split(r"[.:\s]", evidence, maxsplit=1)[0]
            if symbol not in ios_source:
                fail(f"iOS evidence '{evidence}' for {scenario['id']} no longer resolves")
        if scenario.get("area") == "badges":
            android_evidence = scenario.get("androidEvidence")
            if not android_evidence:
                fail(f"badge behavior scenario {scenario['id']} is missing Android evidence")
            for evidence in android_evidence:
                candidate_path = evidence.split(maxsplit=1)[0]
                if (ROOT / candidate_path).is_file():
                    continue
                symbol = re.split(r"[.:\s]", evidence, maxsplit=1)[0]
                if symbol not in android_source:
                    fail(f"Android evidence '{evidence}' for {scenario['id']} no longer resolves")

    matrix = (ROOT / "docs/product/screen-matrix.md").read_text(encoding="utf-8")
    for required in (
        "`auth.landing`",
        "`auth.sign-in`",
        "`tab.home`",
        "`tab.library`",
        "`tab.clubs`",
        "`tab.search`",
        "`tab.account`",
        "`book.personal`",
        "`club.detail`",
        "`club.vault`",
    ):
        if required not in matrix:
            fail(f"screen matrix lost required iOS surface: {required}")


def check_push(spec: dict[str, object]) -> None:
    push = load_json("fixtures/product/push-events.json")
    if push["registration"]["active"] is not True:
        fail("push registration must be active for the approved opt-in flow")
    if push["notificationPermission"]["runtimePromptActive"] is not True:
        fail("notification permission must be active for the approved opt-in flow")
    operation_names = {operation[0].lower() for operation in contract_operations(spec)}
    expected_registration = {
        operation.lower() for operation in push["registration"]["availableOperationIds"]
    }
    if not expected_registration <= operation_names:
        fail("versioned push-installation operations are missing from OpenAPI")
    kotlin = (
        ROOT / "app-android/app/src/main/java/com/bookclub/app/core/push/PushPayload.kt"
    ).read_text(encoding="utf-8")
    for route in push["routes"]:
        if f'"{route["type"]}"' not in kotlin:
            fail(f"Android push parser is missing route type {route['type']}")
    for event in push["inngest"]["serverEvents"]:
        if f'"{event["name"]}"' not in kotlin:
            fail(f"Android push parser is missing backend envelope {event['name']}")
    if push["inngest"]["mobileSDK"] or push["inngest"]["eventKeyInMobile"]:
        fail("Inngest must remain server-only")


def check_visuals() -> None:
    expected_ios = {
        "auth-landing-en-light.png",
        "auth-create-legal-pt-light.png",
        "legal-links-pt-large-text.png",
        "auth-sign-in-pt-dark.png",
        "library-all-en-light.png",
        "library-all-pt-large-text.png",
        "clubs-populated-en-dark.png",
        "club-book-deck-en-light.png",
        "club-past-reads-collection-en-light.png",
        "club-past-read-picker-pt-large-text.png",
        "home-closed-owner-en-light.png",
        "home-open-no-book-en-light.png",
        "home-long-name-accessibility-en-light.png",
        "home-multi-card-en-light.png",
        "home-multi-card-pt-large-text-dark.png",
        "club-vault-reactions-en-light.png",
        "reactions-card-candidate.png",
        "reactions-yours-en-light.png",
        "reactions-club-en-light.png",
        "reactions-yours-narrow-en-light.png",
        "reactions-club-narrow-en-light.png",
        "reactions-yours-accessibility-en-light.png",
        "reactions-club-accessibility-en-light.png",
        "reactions-club-typed-en-light.png",
        "reactions-club-typed-expanded-en-light.png",
        "reactions-composer-candidate-audience.png",
        "reactions-composer-candidate-audience-personalized.png",
        "reactions-composer-candidate-personalized-picker.png",
        "reactions-composer-candidate-personalized-empty.png",
        "reactions-composer-candidate-pages.png",
        "reactions-composer-candidate-compose-empty.png",
        "reactions-composer-candidate-compose-media.png",
        "reactions-composer-candidate-compose-narrow.png",
        "reactions-composer-candidate-compose-large-text.png",
        "reactions-composer-candidate-review.png",
        "reactions-composer-candidate-review-media.png",
        "personal-book-club-tape-en-light.png",
        "personal-book-club-tape-pt-large-text.png",
        "account-pt-dark.png",
        "account-long-name-accessibility-en-light.png",
        "app-icon-picker-en-light.png",
        "component-contracts-en-light.png",
        "badges-zero-earned-pt-light.png",
        "badges-partial-earned-en-dark.png",
        "home-badge-featured-en-light.png",
        "home-badge-no-earned-pt-light.png",
        "badges-detail-pt-light.png",
        "badges-detail-large-text-dark.png",
        "badges-award-en-light.png",
        "badges-award-burst-en-light.png",
        "badges-award-pt-large-text-dark.png",
        "club-create-pt-light.png",
        "club-create-rules-pt-light.png",
        "club-create-rules-pt-large-text-dark.png",
        "club-rules-info-pt-light.png",
        "personal-book-finished-pt-light.png",
        "reading-feedback-en-light.png",
        "reading-feedback-pt-large-text.png",
        "club-shared-manager-en-light.png",
        "club-shared-poll-en-dark.png",
        "club-shared-selected-en-light.png",
        "club-shared-selected-en-dark.png",
        "club-shared-selected-pt-large-text.png",
        "club-shared-waiting-en-light.png",
        "club-shared-manual-en-light.png",
        "club-shared-duration-en-light.png",
        "club-shared-duration-pt-large-text.png",
        "club-shared-draw-en-light.png",
        "club-shared-poll-setup-en-light.png",
        "home-loading-en-light.png",
        "library-loading-grid-en-light.png",
        "library-loading-list-en-dark.png",
        "clubs-loading-en-light.png",
        "club-detail-loading-en-light.png",
        "club-shared-loading-en-light.png",
        "search-loading-pt-large-text.png",
        "club-book-picker-loading-en-light.png",
        "club-vault-loading-en-light.png",
        "club-vault-pending-en-light.png",
        "club-vault-unowned-en-light.png",
        "club-vault-owned-pt-large-text.png",
        "club-invitations-loading-en-light.png",
        "shared-reading-loading-en-light.png",
        "personal-book-loading-en-light.png",
        "club-restricted-en-light.png",
        "club-restricted-pt-dark.png",
        "club-restricted-pt-large-text.png",
        "safety-report-en-light.png",
        "safety-report-error-en-light.png",
        "safety-report-sent-pt-large-text.png",
        "safety-report-submitting-pt-dark.png",
    }
    baseline_dir = ROOT / "docs/product/visual-baselines/ios"
    actual = {path.name for path in baseline_dir.glob("*.png")}
    if expected_ios != actual:
        fail(
            f"iOS visual baseline set drifted: expected {sorted(expected_ios)}, got {sorted(actual)}"
        )
    for path in baseline_dir.glob("*.png"):
        if path.read_bytes()[:8] != b"\x89PNG\r\n\x1a\n":
            fail(f"visual baseline is not a PNG: {path}")
    previews = (
        ROOT / "app-android/app/src/screenshotTest/kotlin/com/bookclub/app/ParityScreenshotPreviews.kt"
    ).read_text(encoding="utf-8")
    if previews.count("@PreviewTest") != 79:
        fail("Android screenshot coverage must retain the parity preview groups and the safety/restriction state groups")

    expected_android = {
        "ClubDetailSpacingPreview_club-detail-spacing-en-light_2fe3ae5b_0.png",
        "ClubDetailSpacingPreview_club-detail-spacing-pt-large_9c7e0700_0.png",
        "AccountLongNameAccessibilityEnglishLightPreview_account-long-name-accessibility-en-light_29ce76ea_0.png",
        "AccountPortugueseDarkPreview_account-pt-dark_882eb063_0.png",
        "AppIconPickerEnglishLightPreview_app-icon-picker-en-light_e74fe04a_0.png",
        "AuthLandingEnglishLightPreview_auth-landing-en-light_b1900401_0.png",
        "AuthSignInPortugueseDarkPreview_auth-sign-in-pt-dark_28d41f32_0.png",
        "BadgesDetailPortugueseLargeTextDarkPreview_badges-detail-large-text-dark_54c596d1_0.png",
        "BadgesDetailPortugueseLightPreview_badges-detail-pt-light_fd734e52_0.png",
        "BadgesAwardEnglishLightPreview_badges-award-en-light_2239cba6_0.png",
        "BadgesAwardPortugueseLargeTextDarkPreview_badges-award-pt-large-text-dark_6006296a_0.png",
        "BadgesAwardCarouselPortugueseLargeTextDarkPreview_badges-award-carousel-pt-large-text-dark_0482a372_0.png",
        "BadgesPartialEarnedEnglishDarkPreview_badges-partial-earned-en-dark_2cdc9504_0.png",
        "BadgesZeroEarnedPortugueseLightPreview_badges-zero-earned-pt-light_9d6b2f99_0.png",
        "SafetyReportPreview_safety-report-en-light_c013e903_0.png",
        "SafetyReportPreview_safety-report-pt-dark_830d3c97_0.png",
        "SafetyReportPreview_safety-report-pt-large-text_e6e4d1a9_0.png",
        "SafetyReportErrorPreview_safety-report-error-en-light_06c89bf6_0.png",
        "SafetyReportSubmittingPreview_safety-report-submitting-pt-dark_b0c9196e_0.png",
        "SafetyReportSentPreview_safety-report-sent-pt-large-text_94787da1_0.png",
        "RestrictedClubDetailPreview_club-restricted-en-light_7465c5be_0.png",
        "RestrictedClubDetailPreview_club-restricted-pt-dark_4fac3ebe_0.png",
        "RestrictedClubDetailPreview_club-restricted-pt-large-text_05496063_0.png",
        "ClubBookDeckEnglishLightPreview_club-book-deck-en-light_8c970076_0.png",
        "ClubPastReadsCollectionEnglishLightPreview_club-past-reads-collection-en-light_49a02557_0.png",
        "ClubPastReadPickerPortugueseLargeTextPreview_club-past-read-picker-pt-large-text_e68a2442_0.png",
        "ClubsPopulatedEnglishDarkPreview_clubs-populated-en-dark_0ada61c0_0.png",
        "ComponentContractsEnglishLightPreview_component-contracts-en-light_4dec3377_0.png",
        "ClubCreatePortugueseLightPreview_club-create-pt-light_9e52f67f_0.png",
        "ClubCreateRulesPortugueseLightPreview_club-create-rules-pt-light_1f3eb700_0.png",
        "ClubCreateRulesPortugueseLargeTextDarkPreview_club-create-rules-pt-large-text-dark_1ca0fdb4_0.png",
        "ClubRulesInfoPortugueseLightPreview_club-rules-info-pt-light_c974e8e2_0.png",
        "PersonalBookFinishedPortugueseLightPreview_personal-book-finished-pt-light_a4685113_0.png",
        "ReadingFeedbackEnglishLightPreview_reading-feedback-en-light_f1ce652f_0.png",
        "ReadingFeedbackPortugueseLargeTextPreview_reading-feedback-pt-large-text_6ae504ff_0.png",
        "HomeClosedOwnerEnglishLightPreview_home-closed-owner-en-light_2cd0e1c8_0.png",
        "HomeBadgeFeaturedEnglishLightPreview_home-badge-featured-en-light_48f6f698_0.png",
        "HomeBadgeNoEarnedPortugueseLightPreview_home-badge-no-earned-pt-light_71b24ee6_0.png",
        "HomeLongNameAccessibilityEnglishLightPreview_home-long-name-accessibility-en-light_0b152f5e_0.png",
        "HomeOpenNoBookEnglishLightPreview_home-open-no-book-en-light_eea22871_0.png",
        "HomeMultiCardEnglishLightPreview_home-multi-card-en-light_4c9bcf4d_0.png",
        "HomeMultiCardPortugueseLargeTextDarkPreview_home-multi-card-pt-large-text-dark_61e69d53_0.png",
        "LibraryAllEnglishLightPreview_library-all-en-light_66ed6c3f_0.png",
        "LibraryAllPortugueseLargeTextPreview_library-all-pt-large-text_9841cd82_0.png",
        "ClubVaultReactionsEnglishLightPreview_club-vault-reactions-en-light_69b92c7f_0.png",
        "ReactionsYoursEnglishLightPreview_reactions-yours-en-light_7c6115b4_0.png",
        "ReactionsClubEnglishLightPreview_reactions-club-en-light_3ef5de55_0.png",
        "ReactionsClubTypedExpandedEnglishLightPreview_reactions-club-typed-expanded-en-light_7145f2a3_0.png",
        "ReactionsYoursNarrowEnglishLightPreview_reactions-yours-narrow-en-light_1c59342f_0.png",
        "ReactionsClubNarrowEnglishLightPreview_reactions-club-narrow-en-light_4f877a7a_0.png",
        "ReactionsYoursAccessibilityEnglishLightPreview_reactions-yours-accessibility-en-light_5430173c_0.png",
        "ReactionsClubAccessibilityEnglishLightPreview_reactions-club-accessibility-en-light_adfe5af8_0.png",
        "ReactionsYoursEnglishDarkPreview_reactions-yours-dark_3332bc75_0.png",
        "ReactionsComposerEnglishLightPreview_reactions-composer-en-light_e2358ba1_0.png",
        "ReactionsComposerAudienceEnglishLightPreview_reactions-composer-audience-en-light_a6365c33_0.png",
        "ReactionsComposerEnglishLightPreview_reactions-composer-narrow-en-light_87d1ea09_0.png",
        "ReactionsComposerEnglishLightPreview_reactions-composer-large-text-en-light_0cbb4514_0.png",
        "ReactionsComposerPagesEnglishLightPreview_reactions-composer-pages-en-light_17e46b4e_0.png",
        "ReactionsComposerMediaReviewEnglishLightPreview_reactions-composer-media-review-en-light_bf7cf420_0.png",
        "PersonalBookClubTapeEnglishLightPreview_personal-book-club-tape-en-light_b203a021_0.png",
        "ClubSharedManagerEnglishLightPreview_club-shared-manager-en-light_5d4525e4_0.png",
        "ClubSharedPollEnglishDarkPreview_club-shared-poll-en-dark_7e14af57_0.png",
        "ClubSharedSelectedEnglishLightPreview_club-shared-selected-en-light_a38f9823_0.png",
        "ClubSharedSelectedEnglishDarkPreview_club-shared-selected-en-dark_35100417_0.png",
        "ClubSharedSelectedPortugueseLargeTextPreview_club-shared-selected-pt-large-text_b13bedb5_0.png",
        "ClubSharedWaitingEnglishLightPreview_club-shared-waiting-en-light_5de19afa_0.png",
        "ClubSharedManualEnglishLightPreview_club-shared-manual-en-light_21bd47ef_0.png",
        "ClubSharedDurationEnglishLightPreview_club-shared-duration-en-light_514361fb_0.png",
        "ClubSharedDurationPortugueseLargeTextPreview_club-shared-duration-pt-large-text_76f2e683_0.png",
        "ClubSharedDrawEnglishLightPreview_club-shared-draw-en-light_f037c73f_0.png",
        "ClubSharedPollSetupEnglishLightPreview_club-shared-poll-setup-en-light_b61b61d4_0.png",
        "ClubBookPickerLoadingPreview_club-book-picker-loading-en-light_1cc1ee75_0.png",
        "ClubDetailLoadingPreview_club-detail-loading-en-light_05227bb6_0.png",
        "ClubInvitationsLoadingPreview_club-invitations-loading-en-light_c37160c3_0.png",
        "ClubSharedLoadingPreview_club-shared-loading-en-light_85d1f171_0.png",
        "ClubVaultLoadingPreview_club-vault-loading-en-light_ed27b6d7_0.png",
        "ClubVaultPendingEnglishLightPreview_club-vault-pending-en-light_43093688_0.png",
        "ClubVaultUnownedEnglishLightPreview_club-vault-unowned-en-light_cacb92f9_0.png",
        "ClubVaultOwnedPortugueseLargeTextPreview_club-vault-owned-pt-large-text_8d80994a_0.png",
        "ClubsLoadingPreview_clubs-loading-en-light_860a3c9f_0.png",
        "HomeLoadingPreview_home-loading-en-light_f074e542_0.png",
        "LibraryLoadingGridPreview_library-loading-grid-en-light_db52fce8_0.png",
        "LibraryLoadingListPreview_library-loading-list-en-dark_29894273_0.png",
        "PersonalBookLoadingPreview_personal-book-loading-en-light_cac56da6_0.png",
        "SearchLoadingPreview_search-loading-pt-large-text_fbf4f620_0.png",
        "SharedReadingLoadingPreview_shared-reading-loading-en-light_84389ba1_0.png",
    }
    android_baseline_dir = (
        ROOT
        / "app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt"
    )
    actual_android = {path.name for path in android_baseline_dir.glob("*.png")}
    if expected_android != actual_android:
        fail(
            "Android visual baseline set drifted: "
            f"expected {sorted(expected_android)}, got {sorted(actual_android)}"
        )
    for path in android_baseline_dir.glob("*.png"):
        if path.read_bytes()[:8] != b"\x89PNG\r\n\x1a\n":
            fail(f"Android visual baseline is not a PNG: {path}")


def main() -> int:
    spec = load_json("contracts/bookclub-api-v1.openapi.json")
    expected_operations = contract_operations(spec)
    actual_operations = android_operations()
    if expected_operations != actual_operations:
        fail(
            "Android operation registry drifted from OpenAPI\n"
            f"missing={sorted(expected_operations - actual_operations)}\n"
            f"extra={sorted(actual_operations - expected_operations)}"
        )
    expected_codes = contract_error_codes(spec)
    actual_codes = android_error_codes()
    if expected_codes != actual_codes:
        fail(
            "Android error-code registry drifted from OpenAPI\n"
            f"missing={sorted(expected_codes - actual_codes)}\n"
            f"extra={sorted(actual_codes - expected_codes)}"
        )

    check_copy_catalog()
    check_badges()
    check_behavior_and_screens()
    check_design_tokens()
    check_reactions()
    check_theme()
    check_push(spec)
    check_visuals()
    print("Product parity fixtures, iOS evidence, Android mirrors, and OpenAPI registry agree.")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except AssertionError as error:
        print(f"parity check failed: {error}", file=sys.stderr)
        raise SystemExit(1)
