#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
DEVICE="${ANDROID_DEVICE_ID:-emulator-5554}"
TARGET_DIR="/sdcard/Download/BookclubFixtures"
TARGET_FILE="${TARGET_DIR}/goodreads.csv"

adb -s "$DEVICE" wait-for-device
adb -s "$DEVICE" shell mkdir -p "$TARGET_DIR"
adb -s "$DEVICE" push "$ROOT/scripts/maestro/fixtures/goodreads.csv" "$TARGET_FILE"
adb -s "$DEVICE" shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "file://${TARGET_FILE}"
adb -s "$DEVICE" shell sha256sum "$TARGET_FILE"
