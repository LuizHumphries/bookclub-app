#!/usr/bin/env python3
"""Fail fast when an iOS-derived product contract drifts from its Android mirror."""

from __future__ import annotations

import json
import re
import sys
from collections import Counter
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]


def fail(message: str) -> None:
    raise AssertionError(message)


def load_json(relative: str) -> object:
    with (ROOT / relative).open(encoding="utf-8") as handle:
        return json.load(handle)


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
    if push["registration"]["active"] is not False:
        fail("push registration activation is outside this product change")
    if push["notificationPermission"]["runtimePromptActive"] is not False:
        fail("notification permission cannot be requested while client registration is deferred")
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
    if push["inngest"]["mobileSDK"] or push["inngest"]["eventKeyInMobile"]:
        fail("Inngest must remain server-only")


def check_visuals() -> None:
    expected_ios = {
        "auth-landing-en-light.png",
        "auth-sign-in-pt-dark.png",
        "library-all-en-light.png",
        "library-all-pt-large-text.png",
        "clubs-populated-en-dark.png",
        "club-book-deck-en-light.png",
        "home-closed-owner-en-light.png",
        "home-open-no-book-en-light.png",
        "personal-book-club-tape-en-light.png",
        "account-pt-dark.png",
        "component-contracts-en-light.png",
        "club-create-pt-light.png",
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
        "club-invitations-loading-en-light.png",
        "shared-reading-loading-en-light.png",
        "personal-book-loading-en-light.png",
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
    if previews.count("@PreviewTest") < 38:
        fail("Android screenshot coverage must retain all thirty-eight deterministic iOS parity previews")

    expected_android = {
        "AccountPortugueseDarkPreview_account-pt-dark_882eb063_0.png",
        "AuthLandingEnglishLightPreview_auth-landing-en-light_b1900401_0.png",
        "AuthSignInPortugueseDarkPreview_auth-sign-in-pt-dark_28d41f32_0.png",
        "ClubBookDeckEnglishLightPreview_club-book-deck-en-light_8c970076_0.png",
        "ClubsPopulatedEnglishDarkPreview_clubs-populated-en-dark_0ada61c0_0.png",
        "ComponentContractsEnglishLightPreview_component-contracts-en-light_4dec3377_0.png",
        "ClubCreatePortugueseLightPreview_club-create-pt-light_9e52f67f_0.png",
        "PersonalBookFinishedPortugueseLightPreview_personal-book-finished-pt-light_a4685113_0.png",
        "ReadingFeedbackEnglishLightPreview_reading-feedback-en-light_f1ce652f_0.png",
        "ReadingFeedbackPortugueseLargeTextPreview_reading-feedback-pt-large-text_6ae504ff_0.png",
        "HomeClosedOwnerEnglishLightPreview_home-closed-owner-en-light_2cd0e1c8_0.png",
        "HomeOpenNoBookEnglishLightPreview_home-open-no-book-en-light_eea22871_0.png",
        "LibraryAllEnglishLightPreview_library-all-en-light_66ed6c3f_0.png",
        "LibraryAllPortugueseLargeTextPreview_library-all-pt-large-text_9841cd82_0.png",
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
    check_behavior_and_screens()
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
